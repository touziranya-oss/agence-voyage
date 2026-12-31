package tn.agence.voiture.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import tn.agence.commun.ApiException;
import tn.agence.commun.Jpa;
import tn.agence.voiture.model.DemandeReservation;
import tn.agence.voiture.model.Voiture;
import tn.agence.voiture.model.ReservationVoiture;

public class VoitureService {
    private static final VoitureService INSTANCE = new VoitureService();
    private final Jpa jpa = new Jpa("voiture");

    public static VoitureService getInstance() {
        return INSTANCE;
    }

    // ---------- Catalogue ----------

    public List<Voiture> lister(String ville) {
        return jpa.transaction(em -> em
                .createQuery("from Voiture h where :ville is null or lower(h.ville) = lower(:ville) order by h.id",
                        Voiture.class)
                .setParameter("ville", ville)
                .getResultList());
    }

    public Voiture trouver(long id) {
        return jpa.transaction(em -> exigerVoiture(em, id, LockModeType.NONE));
    }

    public Voiture creer(Voiture voiture) {
        valider(voiture);
        voiture.setId(null);
        return jpa.transaction(em -> {
            em.persist(voiture);
            return voiture;
        });
    }

    public Voiture modifier(long id, Voiture donnees) {
        valider(donnees);
        return jpa.transaction(em -> {
            Voiture voiture = exigerVoiture(em, id, LockModeType.PESSIMISTIC_WRITE);
            voiture.setModele(donnees.getModele());
            voiture.setVille(donnees.getVille());
            voiture.setPrixJour(donnees.getPrixJour());
            voiture.setVehiculesDisponibles(donnees.getVehiculesDisponibles());
            voiture.setPanneConfirmation(donnees.isPanneConfirmation());
            return voiture;
        });
    }

    public void supprimer(long id) {
        jpa.transaction(em -> {
            Voiture voiture = exigerVoiture(em, id, LockModeType.PESSIMISTIC_WRITE);
            long actives = em.createQuery(
                    "select count(r) from ReservationVoiture r where r.voitureId = :id and r.statut <> 'ANNULEE'",
                    Long.class).setParameter("id", id).getSingleResult();
            if (actives > 0) {
                throw ApiException.conflit("Cette voiture a des réservations actives");
            }
            em.remove(voiture);
            return null;
        });
    }

    // ---------- Réservations (participant de la saga) ----------

    /** Résultat d'une réservation : "creee" est faux si la demande avait déjà été traitée. */
    public record Resultat(ReservationVoiture reservation, boolean creee) {
    }

    public Resultat reserver(DemandeReservation demande) {
        ApiException.exiger(demande != null && demande.reference() != null && !demande.reference().isBlank(),
                "reference est obligatoire");
        ApiException.exiger(demande.voitureId() != null, "voitureId est obligatoire");
        ApiException.exiger(demande.jours() != null && demande.jours() > 0 && demande.jours() <= 60,
                "jours doit être entre 1 et 60");
        return jpa.transaction(em -> {
            // Le verrou sur la voiture évite que deux demandes prennent le dernier véhicule
            Voiture voiture = exigerVoiture(em, demande.voitureId(), LockModeType.PESSIMISTIC_WRITE);
            ReservationVoiture existante = chercher(em, demande.reference());
            if (existante != null) {
                if ("ANNULEE".equals(existante.getStatut())) {
                    throw ApiException.conflit("La référence " + demande.reference() + " est déjà annulée");
                }
                return new Resultat(existante, false);
            }
            if (voiture.getVehiculesDisponibles() <= 0) {
                throw ApiException.conflit("Plus de véhicule disponible pour le modèle " + voiture.getModele());
            }
            voiture.setVehiculesDisponibles(voiture.getVehiculesDisponibles() - 1);
            ReservationVoiture r = new ReservationVoiture();
            r.setReference(demande.reference());
            r.setVoitureId(voiture.getId());
            r.setJours(demande.jours());
            r.setMontant(voiture.getPrixJour().multiply(BigDecimal.valueOf(demande.jours())));
            r.setStatut("RESERVEE");
            em.persist(r);
            return new Resultat(r, true);
        });
    }

    public ReservationVoiture consulter(String reference) {
        return jpa.transaction(em -> exigerReservation(em, reference));
    }

    public ReservationVoiture confirmer(String reference) {
        return jpa.transaction(em -> {
            ReservationVoiture r = exigerReservation(em, reference);
            if ("CONFIRMEE".equals(r.getStatut())) {
                return r;
            }
            if ("ANNULEE".equals(r.getStatut())) {
                throw ApiException.conflit("Réservation annulée, confirmation impossible");
            }
            Voiture voiture = exigerVoiture(em, r.getVoitureId(), LockModeType.NONE);
            if (voiture.isPanneConfirmation()) {
                throw new ApiException(500, "Panne simulée à la confirmation de la voiture");
            }
            r.setStatut("CONFIRMEE");
            return r;
        });
    }

    /**
     * Compensation, idempotente. Une référence inconnue est mémorisée comme annulée :
     * si la demande de réservation arrive en retard, elle sera refusée.
     */
    public ReservationVoiture annuler(String reference) {
        return jpa.transaction(em -> {
            ReservationVoiture r = chercher(em, reference);
            if (r == null) {
                r = new ReservationVoiture();
                r.setReference(reference);
                r.setStatut("ANNULEE");
                em.persist(r);
            } else if (!"ANNULEE".equals(r.getStatut())) {
                Voiture voiture = em.find(Voiture.class, r.getVoitureId(), LockModeType.PESSIMISTIC_WRITE);
                em.refresh(r);
                if (voiture != null && !"ANNULEE".equals(r.getStatut())) {
                    voiture.setVehiculesDisponibles(voiture.getVehiculesDisponibles() + 1);
                }
                r.setStatut("ANNULEE");
            }
            return r;
        });
    }

    public void initialiserDonnees() {
        jpa.transaction(em -> {
            if (em.createQuery("select count(h) from Voiture h", Long.class).getSingleResult() == 0) {
                em.persist(voiture("Renault Clio", "Paris", "40", 500, false));
                em.persist(voiture("Fiat Egea", "Istanbul", "35", 500, false));
                em.persist(voiture("Peugeot Complet", "Paris", "30", 0, false));
                em.persist(voiture("Citroen Panne", "Paris", "45", 500, true));
                em.persist(voiture("Fiat 500", "Rome", "38", 500, false));
                em.persist(voiture("Seat Ibiza", "Madrid", "36", 500, false));
                em.persist(voiture("Toyota Yaris", "Dubai", "55", 500, false));
                em.persist(voiture("Seat Leon", "Barcelone", "42", 500, false));
                em.persist(voiture("Toyota Corolla", "Istanbul", "50", 500, false));
            }
            return null;
        });
    }

    private Voiture voiture(String modele, String ville, String prix, int vehicules, boolean panne) {
        Voiture h = new Voiture();
        h.setModele(modele);
        h.setVille(ville);
        h.setPrixJour(new BigDecimal(prix));
        h.setVehiculesDisponibles(vehicules);
        h.setPanneConfirmation(panne);
        return h;
    }

    private void valider(Voiture h) {
        ApiException.exiger(h != null, "Corps JSON obligatoire");
        ApiException.exiger(h.getModele() != null && !h.getModele().isBlank(), "modele est obligatoire");
        ApiException.exiger(h.getVille() != null && !h.getVille().isBlank(), "ville est obligatoire");
        ApiException.exiger(h.getPrixJour() != null && h.getPrixJour().signum() > 0, "prixJour doit être positif");
        ApiException.exiger(h.getVehiculesDisponibles() != null && h.getVehiculesDisponibles() >= 0,
                "vehiculesDisponibles doit être positif ou nul");
    }

    private Voiture exigerVoiture(EntityManager em, long id, LockModeType verrou) {
        Voiture voiture = em.find(Voiture.class, id, verrou);
        if (voiture == null) {
            throw ApiException.introuvable("Voiture " + id + " introuvable");
        }
        return voiture;
    }

    private ReservationVoiture chercher(EntityManager em, String reference) {
        return em.createQuery("from ReservationVoiture r where r.reference = :ref", ReservationVoiture.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }

    private ReservationVoiture exigerReservation(EntityManager em, String reference) {
        ReservationVoiture r = chercher(em, reference);
        if (r == null) {
            throw ApiException.introuvable("Aucune réservation pour la référence " + reference);
        }
        return r;
    }
}
