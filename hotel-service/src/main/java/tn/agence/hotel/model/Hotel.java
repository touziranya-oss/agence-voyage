package tn.agence.hotel.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "hotels")
public class Hotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String ville;
    private BigDecimal prixNuit;
    private Integer chambresDisponibles;
    /** Démonstration : si vrai, la confirmation d'une réservation échoue. */
    private boolean panneConfirmation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public BigDecimal getPrixNuit() { return prixNuit; }
    public void setPrixNuit(BigDecimal prixNuit) { this.prixNuit = prixNuit; }
    public Integer getChambresDisponibles() { return chambresDisponibles; }
    public void setChambresDisponibles(Integer n) { this.chambresDisponibles = n; }
    public boolean isPanneConfirmation() { return panneConfirmation; }
    public void setPanneConfirmation(boolean panne) { this.panneConfirmation = panne; }
}
