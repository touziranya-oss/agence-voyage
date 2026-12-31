package tn.agence.vol.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

@Entity
@Table(name = "reservations_vol")
@XmlAccessorType(XmlAccessType.FIELD)
public class ReservationVol {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Référence du voyage : clé d'idempotence. */
    @Column(unique = true, nullable = false)
    private String reference;
    private Long volId;
    private int places;
    private BigDecimal montant;
    /** RESERVEE, CONFIRMEE ou ANNULEE */
    private String statut;

    public ReservationVol() { }

    public ReservationVol(String reference, Long volId, int places, BigDecimal montant, String statut) {
        this.reference = reference;
        this.volId = volId;
        this.places = places;
        this.montant = montant;
        this.statut = statut;
    }

    public Long getVolId() { return volId; }
    public int getPlaces() { return places; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
