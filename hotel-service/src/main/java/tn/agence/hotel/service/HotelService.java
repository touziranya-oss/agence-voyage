package tn.agence.hotel.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import tn.agence.commun.ApiException;
import tn.agence.commun.Jpa;
import tn.agence.hotel.model.DemandeReservation;
import tn.agence.hotel.model.Hotel;
import tn.agence.hotel.model.ReservationHotel;

public class HotelService {
    private static final HotelService INSTANCE = new HotelService();
    private final Jpa jpa = new Jpa("hotel");

    public static HotelService getInstance() {
        return INSTANCE;
    }

    // ---------- Catalogue ----------

    public List<Hotel> lister(String ville) {
        return jpa.transaction(em -> em
                .createQuery("from Hotel h where :ville is null or lower(h.ville) = lower(:ville) order by h.id",
                        Hotel.class)
                .setParameter("ville", ville)
                .getResultList());
    }

    public Hotel trouver(long id) {
        return jpa.transaction(em -> exigerHotel(em, id, LockModeType.NONE));
    }

    public Hotel creer(Hotel hotel) {
        valider(hotel);
        hotel.setId(null);
        return jpa.transaction(em -> {
            em.persist(hotel);
            return hotel;
        });
    }

    public Hotel modifier(long id, Hotel donnees) {
        valider(donnees);
        return jpa.transaction(em -> {
            Hotel hotel = exigerHotel(em, id, LockModeType.PESSIMISTIC_WRITE);
            hotel.setNom(donnees.getNom());
            hotel.setVille(donnees.getVille());
            hotel.setPrixNuit(donnees.getPrixNuit());
            hotel.setChambresDisponibles(donnees.getChambresDisponibles());
            hotel.setPanneConfirmation(donnees.isPanneConfirmation());
            return hotel;
        });
    }

    public void supprimer(long id) {
        jpa.transaction(em -> {
            Hotel hotel = exigerHotel(em, id, LockModeType.PESSIMISTIC_WRITE);
            long actives = em.createQuery(
                    "select count(r) from ReservationHotel r where r.hotelId = :id and r.statut <> 'ANNULEE'",
                    Long.class).setParameter("id", id).getSingleResult();
            if (actives > 0) {
                throw ApiException.conflit("Cet hôtel a des réservations actives");
            }
            em.remove(hotel);
            return null;
        });
    }

    // ---------- Réservations (participant de la saga) ----------

    /** Résultat d'une réservation : "creee" est faux si la demande avait déjà été traitée. */
    public record Resultat(ReservationHotel reservation, boolean creee) {
    }

    public Resultat reserver(DemandeReservation demande) {
        ApiException.exiger(demande != null && demande.reference() != null && !demande.reference().isBlank(),
                "reference est obligatoire");
        ApiException.exiger(demande.hotelId() != null, "hotelId est obligatoire");
        ApiException.exiger(demande.nuits() != null && demande.nuits() > 0 && demande.nuits() <= 60,
                "nuits doit être entre 1 et 60");
        return jpa.transaction(em -> {
            // Le verrou sur l'hôtel évite que deux demandes prennent la dernière chambre
            Hotel hotel = exigerHotel(em, demande.hotelId(), LockModeType.PESSIMISTIC_WRITE);
            ReservationHotel existante = chercher(em, demande.reference());
            if (existante != null) {
                if ("ANNULEE".equals(existante.getStatut())) {
                    throw ApiException.conflit("La référence " + demande.reference() + " est déjà annulée");
                }
                return new Resultat(existante, false);
            }
            if (hotel.getChambresDisponibles() <= 0) {
                throw ApiException.conflit("Plus de chambre disponible à l'hôtel " + hotel.getNom());
            }
            hotel.setChambresDisponibles(hotel.getChambresDisponibles() - 1);
            ReservationHotel r = new ReservationHotel();
            r.setReference(demande.reference());
            r.setHotelId(hotel.getId());
            r.setNuits(demande.nuits());
            r.setMontant(hotel.getPrixNuit().multiply(BigDecimal.valueOf(demande.nuits())));
            r.setStatut("RESERVEE");
            em.persist(r);
            return new Resultat(r, true);
        });
    }

    public ReservationHotel consulter(String reference) {
        return jpa.transaction(em -> exigerReservation(em, reference));
    }

    public ReservationHotel confirmer(String reference) {
        return jpa.transaction(em -> {
            ReservationHotel r = exigerReservation(em, reference);
            if ("CONFIRMEE".equals(r.getStatut())) {
                return r;
            }
            if ("ANNULEE".equals(r.getStatut())) {
                throw ApiException.conflit("Réservation annulée, confirmation impossible");
            }
            Hotel hotel = exigerHotel(em, r.getHotelId(), LockModeType.NONE);
            if (hotel.isPanneConfirmation()) {
                throw new ApiException(500, "Panne simulée à la confirmation de l'hôtel");
            }
            r.setStatut("CONFIRMEE");
            return r;
        });
    }

    /**
     * Compensation, idempotente. Une référence inconnue est mémorisée comme annulée :
     * si la demande de réservation arrive en retard, elle sera refusée.
     */
    public ReservationHotel annuler(String reference) {
        return jpa.transaction(em -> {
            ReservationHotel r = chercher(em, reference);
            if (r == null) {
                r = new ReservationHotel();
                r.setReference(reference);
                r.setStatut("ANNULEE");
                em.persist(r);
            } else if (!"ANNULEE".equals(r.getStatut())) {
                Hotel hotel = em.find(Hotel.class, r.getHotelId(), LockModeType.PESSIMISTIC_WRITE);
                em.refresh(r);
                if (hotel != null && !"ANNULEE".equals(r.getStatut())) {
                    hotel.setChambresDisponibles(hotel.getChambresDisponibles() + 1);
                }
                r.setStatut("ANNULEE");
            }
            return r;
        });
    }

    public void initialiserDonnees() {
        jpa.transaction(em -> {
            if (em.createQuery("select count(h) from Hotel h", Long.class).getSingleResult() == 0) {
                em.persist(hotel("Hotel Lumiere", "Paris", "120", 500, false));
                em.persist(hotel("Bosphore Palace", "Istanbul", "90", 500, false));
                em.persist(hotel("Hotel Complet", "Paris", "80", 0, false));
                em.persist(hotel("Hotel Panne", "Paris", "100", 500, true));
                em.persist(hotel("Colosseo Inn", "Rome", "110", 500, false));
                em.persist(hotel("Casa del Sol", "Madrid", "95", 500, false));
                em.persist(hotel("Marina View", "Dubai", "210", 500, false));
                em.persist(hotel("Hotel Gaudi", "Barcelone", "100", 500, false));
                em.persist(hotel("Galata Suites", "Istanbul", "140", 500, false));
            }
            return null;
        });
    }

    private Hotel hotel(String nom, String ville, String prix, int chambres, boolean panne) {
        Hotel h = new Hotel();
        h.setNom(nom);
        h.setVille(ville);
        h.setPrixNuit(new BigDecimal(prix));
        h.setChambresDisponibles(chambres);
        h.setPanneConfirmation(panne);
        return h;
    }

    private void valider(Hotel h) {
        ApiException.exiger(h != null, "Corps JSON obligatoire");
        ApiException.exiger(h.getNom() != null && !h.getNom().isBlank(), "nom est obligatoire");
        ApiException.exiger(h.getVille() != null && !h.getVille().isBlank(), "ville est obligatoire");
        ApiException.exiger(h.getPrixNuit() != null && h.getPrixNuit().signum() > 0, "prixNuit doit être positif");
        ApiException.exiger(h.getChambresDisponibles() != null && h.getChambresDisponibles() >= 0,
                "chambresDisponibles doit être positif ou nul");
    }

    private Hotel exigerHotel(EntityManager em, long id, LockModeType verrou) {
        Hotel hotel = em.find(Hotel.class, id, verrou);
        if (hotel == null) {
            throw ApiException.introuvable("Hôtel " + id + " introuvable");
        }
        return hotel;
    }

    private ReservationHotel chercher(EntityManager em, String reference) {
        return em.createQuery("from ReservationHotel r where r.reference = :ref", ReservationHotel.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }

    private ReservationHotel exigerReservation(EntityManager em, String reference) {
        ReservationHotel r = chercher(em, reference);
        if (r == null) {
            throw ApiException.introuvable("Aucune réservation pour la référence " + reference);
        }
        return r;
    }
}
