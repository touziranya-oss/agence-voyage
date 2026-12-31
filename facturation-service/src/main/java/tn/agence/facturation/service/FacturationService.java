package tn.agence.facturation.service;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import tn.agence.commun.Jpa;
import tn.agence.facturation.model.Facture;

public class FacturationService {
    private final Jpa jpa = new Jpa("facturation");
    private final Map<String, AtomicInteger> essais = new ConcurrentHashMap<>();

    /** Idempotent : une seule facture par référence de voyage. */
    public Facture generer(String reference, String clientEmail, String libelle, BigDecimal montant)
            throws FacturationException {
        if (reference == null || reference.isBlank() || clientEmail == null || montant == null
                || montant.signum() <= 0) {
            throw new FacturationException("reference, clientEmail et un montant positif sont obligatoires");
        }
        simulerPanne(reference, clientEmail);
        return jpa.transaction(em -> {
            Facture facture = chercher(em, reference);
            if (facture == null) {
                facture = new Facture(reference, clientEmail, libelle, montant, LocalDate.now().toString());
                em.persist(facture);
                facture.setNumero(String.format("FAC-%d-%05d", LocalDate.now().getYear(), facture.getId()));
            }
            return facture;
        });
    }

    public Facture consulter(String reference) throws FacturationException {
        Facture facture = jpa.transaction(em -> chercher(em, reference));
        if (facture == null) {
            throw new FacturationException("Aucune facture pour la référence " + reference);
        }
        return facture;
    }

    /**
     * Pannes de démonstration : "facture.retry@" échoue 1 fois (la nouvelle tentative réussit),
     * "facture.panne@" échoue 2 fois (TRAITEMENT_MANUEL, puis la reprise réussit).
     */
    private void simulerPanne(String reference, String email) throws FacturationException {
        int pannes = email.startsWith("facture.panne") ? 2 : email.startsWith("facture.retry") ? 1 : 0;
        if (pannes > 0 && essais.computeIfAbsent(reference, r -> new AtomicInteger()).incrementAndGet() <= pannes) {
            throw new FacturationException("Panne simulée du service de facturation");
        }
    }

    private Facture chercher(EntityManager em, String reference) {
        return em.createQuery("from Facture f where f.reference = :ref", Facture.class)
                .setParameter("ref", reference)
                .getResultStream().findFirst().orElse(null);
    }
}
