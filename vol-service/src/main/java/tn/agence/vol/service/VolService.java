package tn.agence.vol.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import tn.agence.commun.Jpa;
import tn.agence.vol.model.ReservationVol;
import tn.agence.vol.model.Vol;

public class VolService {
    private static final VolService INSTANCE = new VolService();
    private final Jpa jpa = new Jpa("vol");

    public static VolService getInstance() {
        return INSTANCE;
    }

    /** Critères vides ou absents : tous les vols. */
    public List<Vol> rechercher(String depart, String destination) {
        return jpa.transaction(em -> em.createQuery(
                        "from Vol v where (:depart is null or lower(v.depart) = lower(:depart)) "
                                + "and (:destination is null or lower(v.destination) = lower(:destination)) "
                                + "order by v.id", Vol.class)
                .setParameter("depart", vide(depart) ? null : depart)
                .setParameter("destination", vide(destination) ? null : destination)
                .getResultList());
    }

    public ReservationVol reserver(String reference, long volId, int places) throws VolException {
        exiger(!vide(reference), "La référence est obligatoire");
        exiger(places > 0 && places <= 9, "Le nombre de places doit être entre 1 et 9");
        return jpa.transaction(em -> {
            Vol vol = em.find(Vol.class, volId, LockModeType.PESSIMISTIC_WRITE);
            exiger(vol != null, "Vol " + volId + " introuvable");
            ReservationVol existante = chercher(em, reference);
            if (existante != null) {
                exiger(!"ANNULEE".equals(existante.getStatut()), "La référence " + reference + " est déjà annulée");
                return existante; // idempotence : aucune place prise en plus
            }
            exiger(vol.getPlacesDisponibles() >= places, "Plus assez de places sur le vol " + vol.getNumero());
            vol.setPlacesDisponibles(vol.getPlacesDisponibles() - places);
            ReservationVol r = new ReservationVol(reference, volId, places,
                    vol.getPrix().multiply(BigDecimal.valueOf(places)), "RESERVEE");
            em.persist(r);
            return r;
        });
    }

    public ReservationVol confirmer(String reference) throws VolException {
        return jpa.transaction(em -> {
            ReservationVol r = chercher(em, reference);
            exiger(r != null, "Aucune réservation pour la référence " + reference);
            if ("CONFIRMEE".equals(r.getStatut())) {
                return r;
            }
            exiger(!"ANNULEE".equals(r.getStatut()), "Réservation annulée, confirmation impossible");
            Vol vol = em.find(Vol.class, r.getVolId());
            exiger(!vol.isPanneConfirmation(), "Panne simulée à la confirmation du vol " + vol.getNumero());
            r.setStatut("CONFIRMEE");
            return r;
        });
    }

    /** Compensation idempotente ; une référence inconnue est mémorisée comme annulée. */
    public ReservationVol annuler(String reference) throws VolException {
        exiger(!vide(reference), "La référence est obligatoire");
        return jpa.transaction(em -> {
            ReservationVol r = chercher(em, reference);
            if (r == null) {
                r = new ReservationVol(reference, null, 0, BigDecimal.ZERO, "ANNULEE");
                em.persist(r);
            } else if (!"ANNULEE".equals(r.getStatut())) {
                Vol vol = em.find(Vol.class, r.getVolId(), LockModeType.PESSIMISTIC_WRITE);
                em.refresh(r);
                if (vol != null && !"ANNULEE".equals(r.getStatut())) {
                    vol.setPlacesDisponibles(vol.getPlacesDisponibles() + r.getPlaces());
                }
                r.setStatut("ANNULEE");
            }
            return r;
        });
    }

    public void initialiserDonnees() {
        jpa.transaction(em -> {
            if (em.createQuery("select count(v) from Vol v", Long.class).getSingleResult() == 0) {
                em.persist(new Vol("TU712", "Tunis", "Paris", "2027-03-10", "450", 500, false));
                em.persist(new Vol("TU856", "Tunis", "Istanbul", "2027-03-12", "600", 500, false));
                em.persist(new Vol("TU000", "Tunis", "Rome", "2027-03-15", "300", 0, false));
                em.persist(new Vol("TU999", "Tunis", "Madrid", "2027-03-20", "400", 500, true));
                em.persist(new Vol("TU634", "Tunis", "Rome", "2027-04-02", "380", 500, false));
                em.persist(new Vol("TU772", "Tunis", "Madrid", "2027-04-09", "420", 500, false));
                em.persist(new Vol("TU520", "Tunis", "Dubai", "2027-04-18", "1100", 500, false));
                em.persist(new Vol("TU216", "Tunis", "Barcelone", "2027-05-05", "390", 500, false));
            }
            return null;
        });
    }

    private ReservationVol chercher(EntityManager em, String reference) {
        return em.createQuery("from ReservationVol r where r.reference = :ref", ReservationVol.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private static void exiger(boolean condition, String message) throws VolException {
        if (!condition) {
            throw new VolException(message);
        }
    }
}
