package tn.agence.paiement.service;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import tn.agence.commun.Attente;
import tn.agence.commun.Env;
import tn.agence.commun.Jpa;
import tn.agence.paiement.model.Paiement;

/**
 * Banque simulée. Le comportement dépend du numéro de carte (voir README) :
 * les cartes "de test" provoquent les différentes pannes.
 */
public class PaiementService {
    public static final String CARTE_OK = "4111111111111111";
    public static final String CARTE_FONDS_INSUFFISANTS = "4000000000000002";
    public static final String CARTE_REPONSE_PERDUE = "4000000000000119";
    public static final String CARTE_BANQUE_MUETTE = "4000000000000127";
    public static final String CARTE_PREMIER_ESSAI_PERDU = "4000000000000135";
    public static final String CARTE_ANNULATION_IMPOSSIBLE = "4000000000000143";

    private final Jpa jpa = new Jpa("paiement");
    private final long dureeBlocage = Env.getInt("BLOCAGE_MS", 8000);
    private final Map<String, AtomicInteger> essais = new ConcurrentHashMap<>();

    public Paiement autoriser(String reference, String numeroCarte, BigDecimal montant)
            throws CarteInvalideException, FondsInsuffisantException {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("La référence est obligatoire");
        }
        if (numeroCarte == null || !numeroCarte.matches("\\d{16}") || !luhnOuCarteDeTest(numeroCarte)) {
            throw new CarteInvalideException("Numéro de carte invalide");
        }
        if (montant == null || montant.signum() <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        Paiement existant = consulter(reference);
        if (!"INCONNU".equals(existant.getStatut())) {
            return existant; // idempotence : jamais deux débits pour la même référence
        }
        if (CARTE_FONDS_INSUFFISANTS.equals(numeroCarte)) {
            enregistrer(reference, numeroCarte, montant, "REFUSE");
            throw new FondsInsuffisantException("Fonds insuffisants");
        }
        if (CARTE_BANQUE_MUETTE.equals(numeroCarte)) {
            bloquerSansTraiter();
        }
        int essai = essais.computeIfAbsent(reference, r -> new AtomicInteger()).incrementAndGet();
        if (CARTE_PREMIER_ESSAI_PERDU.equals(numeroCarte) && essai == 1) {
            bloquerSansTraiter();
        }
        Paiement paiement = enregistrer(reference, numeroCarte, montant, "AUTORISE");
        if (CARTE_REPONSE_PERDUE.equals(numeroCarte)) {
            Attente.millisecondes(dureeBlocage); // le débit est fait mais la réponse arrive trop tard
        }
        return paiement;
    }

    /** Idempotent. Annuler un paiement inconnu empêche aussi toute autorisation tardive. */
    public Paiement annuler(String reference) {
        return jpa.transaction(em -> {
            Paiement p = chercher(em, reference);
            if (p == null) {
                p = new Paiement(reference, null, null, BigDecimal.ZERO, "ANNULE");
                em.persist(p);
            } else if (annulationEnPanne(p)) {
                throw new IllegalStateException("Panne simulée : annulation impossible pour le moment");
            } else if ("AUTORISE".equals(p.getStatut())) {
                p.setStatut("ANNULE");
            }
            return p;
        });
    }

    /** Pour la carte ...0143, les 3 premières annulations échouent (la reprise manuelle réussit ensuite). */
    private boolean annulationEnPanne(Paiement p) {
        return p.getCarteFin() != null && CARTE_ANNULATION_IMPOSSIBLE.endsWith(p.getCarteFin())
                && essais.computeIfAbsent("annulation:" + p.getReference(), r -> new AtomicInteger())
                        .incrementAndGet() <= 3;
    }

    public Paiement consulter(String reference) {
        return jpa.transaction(em -> {
            Paiement p = chercher(em, reference);
            return p != null ? p : new Paiement(reference, null, null, BigDecimal.ZERO, "INCONNU");
        });
    }

    private void bloquerSansTraiter() {
        Attente.millisecondes(dureeBlocage);
        throw new IllegalStateException("Panne simulée : la banque n'a pas traité la demande");
    }

    private Paiement enregistrer(String reference, String carte, BigDecimal montant, String statut) {
        return jpa.transaction(em -> {
            Paiement p = new Paiement(reference, "TX-" + UUID.randomUUID().toString().substring(0, 8),
                    carte.substring(12), montant, statut);
            em.persist(p);
            return p;
        });
    }

    private Paiement chercher(EntityManager em, String reference) {
        return em.createQuery("from Paiement p where p.reference = :ref", Paiement.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }

    /** Algorithme de Luhn ; les cartes de test du README sont acceptées telles quelles. */
    private boolean luhnOuCarteDeTest(String numero) {
        if (numero.startsWith("400000000000")) {
            return !"4000000000000069".equals(numero);
        }
        int somme = 0;
        for (int i = 0; i < numero.length(); i++) {
            int chiffre = numero.charAt(numero.length() - 1 - i) - '0';
            if (i % 2 == 1) {
                chiffre = chiffre * 2 > 9 ? chiffre * 2 - 9 : chiffre * 2;
            }
            somme += chiffre;
        }
        return somme % 10 == 0;
    }
}
