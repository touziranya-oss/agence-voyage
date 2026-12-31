package tn.agence.vol.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import java.math.BigDecimal;

@Entity
@Table(name = "vols")
@XmlAccessorType(XmlAccessType.FIELD)
public class Vol {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String numero;
    private String depart;
    private String destination;
    private String dateDepart;
    private BigDecimal prix;
    private int placesDisponibles;
    /** Démonstration : si vrai, la confirmation d'une réservation échoue. */
    private boolean panneConfirmation;

    public Vol() { }

    public Vol(String numero, String depart, String destination, String dateDepart,
               String prix, int places, boolean panne) {
        this.numero = numero;
        this.depart = depart;
        this.destination = destination;
        this.dateDepart = dateDepart;
        this.prix = new BigDecimal(prix);
        this.placesDisponibles = places;
        this.panneConfirmation = panne;
    }

    public Long getId() { return id; }
    public String getNumero() { return numero; }
    public BigDecimal getPrix() { return prix; }
    public int getPlacesDisponibles() { return placesDisponibles; }
    public void setPlacesDisponibles(int places) { this.placesDisponibles = places; }
    public boolean isPanneConfirmation() { return panneConfirmation; }
}
