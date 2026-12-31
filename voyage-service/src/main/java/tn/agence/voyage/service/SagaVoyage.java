package tn.agence.voyage.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Consumer;
import tn.agence.commun.Attente;
import tn.agence.commun.Env;
import tn.agence.voyage.client.EchecParticipant;
import tn.agence.voyage.client.FacturationClient;
import tn.agence.voyage.client.PaiementClient;
import tn.agence.voyage.client.ReservationRestClient;
import tn.agence.voyage.client.VolClient;
import tn.agence.voyage.model.StatutVoyage;
import tn.agence.voyage.model.Voyage;

/**
 * Orchestrateur de la saga :
 * réserver vol, hôtel, voiture → autoriser le paiement → confirmer → facturer → notifier.
 * Chaque échec déclenche les compensations des étapes déjà faites.
 */
public class SagaVoyage {
    private final VolClient vol = new VolClient();
    private final ReservationRestClient hotel =
            new ReservationRestClient(Env.get("HOTEL_URL", "http://localhost:8083"));
    private final ReservationRestClient voiture =
            new ReservationRestClient(Env.get("VOITURE_URL", "http://localhost:8084"));
    private final PaiementClient paiement = new PaiementClient();
    private final FacturationClient facturation = new FacturationClient();

    /** Sauvegarde l'état du voyage après chaque étape. */
    private final Consumer<Voyage> sauvegarder;

    public SagaVoyage(Consumer<Voyage> sauvegarder) {
        this.sauvegarder = sauvegarder;
    }

    public void executer(Voyage v, String numeroCarte) {
        if (reserverTout(v) && payer(v, numeroCarte)) {
            confirmerEtFacturer(v);
        }
    }

    // ---------- Étapes 2 à 4 : réservations ----------

    private interface Reservation {
        BigDecimal faire() throws EchecParticipant;
    }

    private boolean reserverTout(Voyage v) {
        String ref = v.getReference();
        return reserver(v, "vol", v::setVolReserve,
                        () -> vol.reserver(ref, v.getVolId(), v.getPassagers()))
                && reserver(v, "hôtel", v::setHotelReserve,
                        () -> hotel.reserver(Map.of("reference", ref, "hotelId", v.getHotelId(),
                                "nuits", v.getNombreNuits())))
                && reserver(v, "voiture", v::setVoitureReserve,
                        () -> voiture.reserver(Map.of("reference", ref, "voitureId", v.getVoitureId(),
                                "jours", v.getNombreNuits())));
    }

    private boolean reserver(Voyage v, String nom, Consumer<Boolean> marquer, Reservation reservation) {
        // Noté AVANT l'appel : si le service s'arrête pendant l'appel, la reprise saura quoi annuler
        marquer.accept(true);
        noter(v, "Réservation " + nom + " : demande envoyée");
        try {
            v.ajouterMontant(reservation.faire());
            noter(v, "Réservation " + nom + " : OK");
            return true;
        } catch (EchecParticipant e) {
            // Refus certain : rien à annuler. Sans réponse fiable : on annulera par prudence.
            marquer.accept(e.isIncertain());
            noter(v, "Réservation " + nom + " : ÉCHEC (" + e.getMessage() + ")");
            annuler(v, "Échec de la réservation " + nom + " : " + e.getMessage());
            return false;
        }
    }

    // ---------- Étape 5 : paiement ----------

    /** Deux essais ; après un délai dépassé, on demande à la banque ce qui s'est passé. */
    private boolean payer(Voyage v, String numeroCarte) {
        v.setPaiementEngage(true);
        for (int essai = 1; essai <= 2; essai++) {
            noter(v, "Autorisation du paiement, essai " + essai);
            try {
                paiement.autoriser(v.getReference(), numeroCarte, v.getMontantTotal());
                return paiementAccepte(v, "Paiement : autorisé");
            } catch (EchecParticipant e) {
                if (!e.isIncertain()) {
                    v.setPaiementEngage(false);
                    noter(v, "Paiement : REFUSÉ (" + e.getMessage() + ")");
                    annuler(v, "Paiement refusé : " + e.getMessage());
                    return false;
                }
                noter(v, "Paiement : " + e.getMessage() + ", vérification avec consulterStatut");
            }
            try {
                String statut = paiement.consulterStatut(v.getReference());
                noter(v, "consulterStatut : " + statut);
                if ("AUTORISE".equals(statut)) {
                    return paiementAccepte(v, "Paiement : autorisé (confirmé par consulterStatut)");
                }
                if (!"INCONNU".equals(statut)) {
                    annuler(v, "Paiement non autorisé (statut " + statut + ")");
                    return false;
                }
            } catch (EchecParticipant e) {
                noter(v, e.getMessage());
            }
        }
        traitementManuel(v, "Statut du paiement inconnu après 2 essais");
        return false;
    }

    private boolean paiementAccepte(Voyage v, String message) {
        v.setPaiementConfirme(true);
        noter(v, message);
        return true;
    }

    // ---------- Étapes 6 à 8 : confirmation, facture ----------

    private void confirmerEtFacturer(Voyage v) {
        try {
            vol.confirmer(v.getReference());
            noter(v, "Confirmation vol : OK");
            hotel.confirmer(v.getReference());
            noter(v, "Confirmation hôtel : OK");
            voiture.confirmer(v.getReference());
            noter(v, "Confirmation voiture : OK");
        } catch (EchecParticipant e) {
            noter(v, "Confirmation : ÉCHEC (" + e.getMessage() + ")");
            annuler(v, "Échec de la confirmation : " + e.getMessage());
            return;
        }
        for (int essai = 1; essai <= 2; essai++) {
            try {
                String libelle = "Voyage " + v.getReference() + " (vol + hôtel + voiture)";
                v.setFactureNumero(facturation.generer(v.getReference(), v.getClientEmail(), libelle,
                        v.getMontantTotal()).getNumero());
                v.setStatut(StatutVoyage.CONFIRME);
                v.setMotif(null);
                noter(v, "Facture " + v.getFactureNumero() + " générée, voyage CONFIRME");
                return;
            } catch (EchecParticipant e) {
                noter(v, "Facturation, essai " + essai + " : ÉCHEC (" + e.getMessage() + ")");
                Attente.millisecondes(500);
            }
        }
        // Le client a payé et ses réservations sont confirmées : on ne les annule pas
        traitementManuel(v, "Facture non générée ; paiement et réservations conservés");
    }

    // ---------- Compensations ----------

    private interface Compensation {
        void faire() throws EchecParticipant;
    }

    /** Annule dans l'ordre inverse ; ANNULE si tout réussit, sinon TRAITEMENT_MANUEL. */
    public void annuler(Voyage v, String motif) {
        v.setAnnulationDemandee(true);
        v.setMotif(motif);
        String ref = v.getReference();
        boolean toutAnnule = true;
        if (v.isPaiementEngage()) {
            boolean ok = compenser(v, "annulerPaiement", () -> paiement.annuler(ref));
            v.setPaiementEngage(!ok);
            toutAnnule &= ok;
        }
        if (v.isVoitureReserve()) {
            boolean ok = compenser(v, "annulation voiture", () -> voiture.annuler(ref));
            v.setVoitureReserve(!ok);
            toutAnnule &= ok;
        }
        if (v.isHotelReserve()) {
            boolean ok = compenser(v, "annulation hôtel", () -> hotel.annuler(ref));
            v.setHotelReserve(!ok);
            toutAnnule &= ok;
        }
        if (v.isVolReserve()) {
            boolean ok = compenser(v, "annulation vol", () -> vol.annuler(ref));
            v.setVolReserve(!ok);
            toutAnnule &= ok;
        }
        if (toutAnnule) {
            v.setStatut(StatutVoyage.ANNULE);
            noter(v, "Voyage ANNULE");
        } else {
            traitementManuel(v, motif + " ; une compensation a échoué");
        }
    }

    /** Trois essais : les annulations sont idempotentes, on peut les répéter sans risque. */
    private boolean compenser(Voyage v, String nom, Compensation compensation) {
        for (int essai = 1; essai <= 3; essai++) {
            try {
                compensation.faire();
                noter(v, "Compensation " + nom + " : OK");
                return true;
            } catch (EchecParticipant e) {
                noter(v, "Compensation " + nom + ", essai " + essai + " : ÉCHEC");
                Attente.millisecondes(500);
            }
        }
        return false;
    }

    // ---------- Reprise d'un voyage en TRAITEMENT_MANUEL ----------

    public void reprendre(Voyage v) {
        noter(v, "Reprise manuelle");
        if (v.isAnnulationDemandee()) {
            annuler(v, v.getMotif());
            return;
        }
        if (!v.isPaiementConfirme()) {
            try {
                String statut = paiement.consulterStatut(v.getReference());
                noter(v, "consulterStatut : " + statut);
                if (!"AUTORISE".equals(statut)) {
                    annuler(v, "Paiement jamais autorisé (statut " + statut + ")");
                    return;
                }
                v.setPaiementConfirme(true);
            } catch (EchecParticipant e) {
                traitementManuel(v, e.getMessage());
                return;
            }
        }
        confirmerEtFacturer(v);
    }

    private void traitementManuel(Voyage v, String motif) {
        v.setStatut(StatutVoyage.TRAITEMENT_MANUEL);
        v.setMotif(motif);
        noter(v, "TRAITEMENT_MANUEL : " + motif);
    }

    private void noter(Voyage v, String etape) {
        v.noter(etape);
        sauvegarder.accept(v);
    }
}
