package tn.agence.voyage.model;

import java.math.BigDecimal;

/** Événement publié sur RabbitMQ. */
public record VoyageConfirme(String reference, String clientEmail, BigDecimal montant, String factureNumero) {
}
