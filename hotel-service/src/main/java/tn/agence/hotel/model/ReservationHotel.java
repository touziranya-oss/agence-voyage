package tn.agence.hotel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "reservations_hotel")
public class ReservationHotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Référence du voyage : clé d'idempotence (une seule réservation par référence). */
    @Column(unique = true, nullable = false)
    private String reference;
    private Long hotelId;
    private Integer nuits;
    private BigDecimal montant;
    /** RESERVEE, CONFIRMEE ou ANNULEE */
    private String statut;

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public Long getHotelId() { return hotelId; }
    public void setHotelId(Long hotelId) { this.hotelId = hotelId; }
    public Integer getNuits() { return nuits; }
    public void setNuits(Integer nuits) { this.nuits = nuits; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
