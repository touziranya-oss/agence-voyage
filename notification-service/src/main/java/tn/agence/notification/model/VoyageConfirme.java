package tn.agence.notification.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

/** Événement publié par voyage-service. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record VoyageConfirme(String reference, String clientEmail, BigDecimal montant, String factureNumero) {
}
