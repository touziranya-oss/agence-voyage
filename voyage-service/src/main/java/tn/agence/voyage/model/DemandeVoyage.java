package tn.agence.voyage.model;

/** Corps JSON de POST /voyages. */
public record DemandeVoyage(Long volId, Long hotelId, Long voitureId, Integer nombreNuits,
                            Integer passagers, String numeroCarte) {
}
