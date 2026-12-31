package tn.agence.voiture.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "voitures")
public class Voiture {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String modele;
    private String ville;
    private BigDecimal prixJour;
    private Integer vehiculesDisponibles;
    /** Démonstration : si vrai, la confirmation d'une réservation échoue. */
    private boolean panneConfirmation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getModele() { return modele; }
    public void setModele(String modele) { this.modele = modele; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public BigDecimal getPrixJour() { return prixJour; }
    public void setPrixJour(BigDecimal prixJour) { this.prixJour = prixJour; }
    public Integer getVehiculesDisponibles() { return vehiculesDisponibles; }
    public void setVehiculesDisponibles(Integer n) { this.vehiculesDisponibles = n; }
    public boolean isPanneConfirmation() { return panneConfirmation; }
    public void setPanneConfirmation(boolean panne) { this.panneConfirmation = panne; }
}
