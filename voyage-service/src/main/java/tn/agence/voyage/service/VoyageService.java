package tn.agence.voyage.service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.slf4j.LoggerFactory;
import tn.agence.commun.ApiException;
import tn.agence.commun.Jpa;
import tn.agence.commun.Utilisateur;
import tn.agence.voyage.client.EchecParticipant;
import tn.agence.voyage.client.FacturationClient;
import tn.agence.voyage.model.DemandeVoyage;
import tn.agence.voyage.model.StatutVoyage;
import tn.agence.voyage.model.Voyage;
import tn.agence.voyage.model.VoyageConfirme;
import tn.agence.voyage.soap.facturation.Facture;

public class VoyageService {
    private static final VoyageService INSTANCE = new VoyageService();
    private final Jpa jpa = new Jpa("voyage");
    private final PublicateurEvenements publicateur = new PublicateurEvenements();
    private final SagaVoyage saga = new SagaVoyage(this::sauvegarder);
    private final FacturationClient facturation = new FacturationClient();
    /** Voyages en cours de traitement : empêche deux sagas simultanées sur le même voyage. */
    private final Set<Long> occupes = ConcurrentHashMap.newKeySet();

    public static VoyageService getInstance() {
        return INSTANCE;
    }

    /** "cree" est faux quand la même Idempotency-Key a déjà été reçue. */
    public record Resultat(Voyage voyage, boolean cree) {
    }

    public Resultat creer(Utilisateur client, DemandeVoyage d, String cleIdempotence) {
        valider(d);
        Resultat resultat = enregistrer(client, d, cleIdempotence);
        if (resultat.cree()) {
            Voyage v = resultat.voyage();
            executerSeul(v, () -> saga.executer(v, d.numeroCarte()));
        }
        return resultat;
    }

    /** synchronized : deux requêtes identiques simultanées ne créent qu'un seul voyage. */
    private synchronized Resultat enregistrer(Utilisateur client, DemandeVoyage d, String cle) {
        String empreinte = d.volId() + "|" + d.hotelId() + "|" + d.voitureId() + "|" + d.nombreNuits()
                + "|" + d.passagers() + "|" + d.numeroCarte().substring(Math.max(0, d.numeroCarte().length() - 4));
        return jpa.transaction(em -> {
            if (cle != null) {
                Voyage existant = em.createQuery(
                                "from Voyage v where v.clientId = :client and v.cleIdempotence = :cle", Voyage.class)
                        .setParameter("client", client.id())
                        .setParameter("cle", cle)
                        .getResultStream().findFirst().orElse(null);
                if (existant != null) {
                    if (!existant.getEmpreinteDemande().equals(empreinte)) {
                        throw ApiException.conflit("Idempotency-Key déjà utilisée pour une autre demande");
                    }
                    return new Resultat(existant, false);
                }
            }
            Voyage v = new Voyage(client.id(), client.email(), d, cle, empreinte);
            v.noter("Voyage créé (EN_ATTENTE)");
            em.persist(v);
            return new Resultat(v, true);
        });
    }

    public List<Voyage> lister(Utilisateur u) {
        return jpa.transaction(em -> em.createQuery(
                        "from Voyage v where :admin = true or v.clientId = :client order by v.id", Voyage.class)
                .setParameter("admin", u.estAdmin())
                .setParameter("client", u.id())
                .getResultList());
    }

    public Voyage trouver(long id, Utilisateur u) {
        Voyage v = jpa.transaction(em -> em.find(Voyage.class, id));
        if (v == null) {
            throw ApiException.introuvable("Voyage " + id + " introuvable");
        }
        if (v.getClientId() != u.id() && !u.estAdmin()) {
            throw new ApiException(403, "Ce voyage appartient à un autre client");
        }
        return v;
    }

    /** DELETE : annulation demandée par le client (mêmes compensations que la saga). */
    public Voyage annuler(long id, Utilisateur u) {
        Voyage v = trouver(id, u);
        if (v.getStatut() == StatutVoyage.ANNULE) {
            return v;
        }
        if (v.getStatut() == StatutVoyage.EN_ATTENTE) {
            throw ApiException.conflit("Voyage en cours de traitement");
        }
        executerSeul(v, () -> saga.annuler(v, "Annulé à la demande du client"));
        return v;
    }

    public Voyage reprendre(long id, Utilisateur u) {
        Voyage v = trouver(id, u);
        if (v.getStatut() != StatutVoyage.TRAITEMENT_MANUEL) {
            throw ApiException.conflit("Seul un voyage en TRAITEMENT_MANUEL peut être repris");
        }
        executerSeul(v, () -> saga.reprendre(v));
        return v;
    }

    public Facture facture(long id, Utilisateur u) {
        Voyage v = trouver(id, u);
        try {
            return facturation.consulter(v.getReference());
        } catch (EchecParticipant e) {
            throw new ApiException(e.isIncertain() ? 503 : 404, e.getMessage());
        }
    }

    private void executerSeul(Voyage v, Runnable traitement) {
        if (!occupes.add(v.getId())) {
            throw ApiException.conflit("Ce voyage est déjà en cours de traitement");
        }
        try {
            traitement.run();
        } catch (RuntimeException e) {
            LoggerFactory.getLogger(getClass()).error("Saga interrompue", e);
            v.setStatut(StatutVoyage.TRAITEMENT_MANUEL);
            v.setMotif("Erreur inattendue pendant la saga");
            sauvegarder(v);
        } finally {
            occupes.remove(v.getId());
        }
        publierSiConfirme(v);
    }

    private void sauvegarder(Voyage v) {
        jpa.transaction(em -> em.merge(v));
    }

    private synchronized void publierSiConfirme(Voyage v) {
        if (v.getStatut() == StatutVoyage.CONFIRME && !v.isEvenementPublie()) {
            boolean publie = publicateur.publier(new VoyageConfirme(v.getReference(), v.getClientEmail(),
                    v.getMontantTotal(), v.getFactureNumero()));
            if (publie) {
                v.setEvenementPublie(true);
                v.noter("Événement VoyageConfirme publié");
                sauvegarder(v);
            }
        }
    }

    public void demarrer() {
        // Les sagas interrompues par un arrêt du service sont signalées
        jpa.transaction(em -> {
            em.createQuery("from Voyage v where v.statut = 'EN_ATTENTE'", Voyage.class).getResultList()
                    .forEach(v -> {
                        v.setStatut(StatutVoyage.TRAITEMENT_MANUEL);
                        v.setMotif("Service arrêté pendant la saga");
                        v.noter("TRAITEMENT_MANUEL : service redémarré pendant la saga");
                    });
            return null;
        });
        // Republie les événements qui n'ont pas pu partir (RabbitMQ arrêté)
        Executors.newSingleThreadScheduledExecutor().scheduleWithFixedDelay(() -> {
            try {
                jpa.transaction(em -> em.createQuery(
                                "from Voyage v where v.statut = 'CONFIRME' and v.evenementPublie = false",
                                Voyage.class).getResultList())
                        .stream().filter(v -> !occupes.contains(v.getId()))
                        .forEach(this::publierSiConfirme);
            } catch (RuntimeException e) {
                LoggerFactory.getLogger(getClass()).warn("Republication impossible", e);
            }
        }, 10, 10, TimeUnit.SECONDS);
    }

    private void valider(DemandeVoyage d) {
        ApiException.exiger(d != null, "Corps JSON obligatoire");
        ApiException.exiger(d.volId() != null && d.hotelId() != null && d.voitureId() != null,
                "volId, hotelId et voitureId sont obligatoires");
        ApiException.exiger(d.nombreNuits() != null && d.nombreNuits() >= 1 && d.nombreNuits() <= 30,
                "nombreNuits doit être entre 1 et 30");
        ApiException.exiger(d.passagers() != null && d.passagers() >= 1 && d.passagers() <= 9,
                "passagers doit être entre 1 et 9");
        ApiException.exiger(d.numeroCarte() != null && !d.numeroCarte().isBlank(), "numeroCarte est obligatoire");
    }
}
