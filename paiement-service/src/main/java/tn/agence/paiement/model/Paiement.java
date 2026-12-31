package tn.agence.paiement.model;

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
@Table(name = "paiements")
@XmlAccessorType(XmlAccessType.FIELD)
public class Paiement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String reference;
    private String transactionId;
    /** Seuls les 4 derniers chiffres de la carte sont conservés. */
    private String carteFin;
    private BigDecimal montant;
    /** AUTORISE, REFUSE, ANNULE ou INCONNU */
    private String statut;

    public Paiement() { }

    public Paiement(String reference, String transactionId, String carteFin, BigDecimal montant, String statut) {
        this.reference = reference;
        this.transactionId = transactionId;
        this.carteFin = carteFin;
        this.montant = montant;
        this.statut = statut;
    }

    public String getReference() { return reference; }
    public String getCarteFin() { return carteFin; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
