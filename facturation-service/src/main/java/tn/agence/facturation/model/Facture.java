package tn.agence.facturation.model;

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
@Table(name = "factures")
@XmlAccessorType(XmlAccessType.FIELD)
public class Facture {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String numero;
    @Column(unique = true, nullable = false)
    private String reference;
    private String clientEmail;
    private String libelle;
    private BigDecimal montant;
    private String dateEmission;

    public Facture() { }

    public Facture(String reference, String clientEmail, String libelle, BigDecimal montant, String dateEmission) {
        this.reference = reference;
        this.clientEmail = clientEmail;
        this.libelle = libelle;
        this.montant = montant;
        this.dateEmission = dateEmission;
    }

    public Long getId() { return id; }
    public void setNumero(String numero) { this.numero = numero; }
}
