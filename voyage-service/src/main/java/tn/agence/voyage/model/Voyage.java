package tn.agence.voyage.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Un voyage et l'état d'avancement de sa saga. */
@Entity
@Table(name = "voyages", uniqueConstraints = @UniqueConstraint(columnNames = {"clientId", "cleIdempotence"}))
public class Voyage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String reference;
    private long clientId;
    private String clientEmail;
    private long volId;
    private long hotelId;
    private long voitureId;
    private int nombreNuits;
    private int passagers;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING)
    private StatutVoyage statut = StatutVoyage.EN_ATTENTE;
    @Column(length = 1000)
    private String motif;
    private String factureNumero;

    // Ce qu'il faudra peut-être compenser
    private boolean volReserve;
    private boolean hotelReserve;
    private boolean voitureReserve;
    private boolean paiementEngage;
    private boolean paiementConfirme;
    private boolean annulationDemandee;

    @JsonIgnore
    private String cleIdempotence;
    @JsonIgnore
    private String empreinteDemande;
    private boolean evenementPublie;
    private String dateCreation = Instant.now().toString();

    /** Historique lisible des étapes de la saga. */
    @Convert(converter = JournalConverter.class)
    @Column(length = 20000)
    private List<String> journal = new ArrayList<>();

    protected Voyage() { }

    public Voyage(long clientId, String clientEmail, DemandeVoyage d, String cleIdempotence, String empreinte) {
        this.reference = "VOY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.clientId = clientId;
        this.clientEmail = clientEmail;
        this.volId = d.volId();
        this.hotelId = d.hotelId();
        this.voitureId = d.voitureId();
        this.nombreNuits = d.nombreNuits();
        this.passagers = d.passagers();
        this.cleIdempotence = cleIdempotence;
        this.empreinteDemande = empreinte;
    }

    public void noter(String etape) {
        String ligne = etape.replace('\n', ' ');
        journal.add(ligne.length() > 300 ? ligne.substring(0, 300) : ligne);
    }

    public void ajouterMontant(BigDecimal montant) {
        montantTotal = montantTotal.add(montant);
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public long getClientId() { return clientId; }
    public String getClientEmail() { return clientEmail; }
    public long getVolId() { return volId; }
    public long getHotelId() { return hotelId; }
    public long getVoitureId() { return voitureId; }
    public int getNombreNuits() { return nombreNuits; }
    public int getPassagers() { return passagers; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public StatutVoyage getStatut() { return statut; }
    public void setStatut(StatutVoyage statut) { this.statut = statut; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) {
        this.motif = motif != null && motif.length() > 900 ? motif.substring(0, 900) : motif;
    }
    public String getFactureNumero() { return factureNumero; }
    public void setFactureNumero(String numero) { this.factureNumero = numero; }
    public boolean isVolReserve() { return volReserve; }
    public void setVolReserve(boolean v) { this.volReserve = v; }
    public boolean isHotelReserve() { return hotelReserve; }
    public void setHotelReserve(boolean v) { this.hotelReserve = v; }
    public boolean isVoitureReserve() { return voitureReserve; }
    public void setVoitureReserve(boolean v) { this.voitureReserve = v; }
    public boolean isPaiementEngage() { return paiementEngage; }
    public void setPaiementEngage(boolean v) { this.paiementEngage = v; }
    public boolean isPaiementConfirme() { return paiementConfirme; }
    public void setPaiementConfirme(boolean v) { this.paiementConfirme = v; }
    public boolean isAnnulationDemandee() { return annulationDemandee; }
    public void setAnnulationDemandee(boolean v) { this.annulationDemandee = v; }
    public String getEmpreinteDemande() { return empreinteDemande; }
    public boolean isEvenementPublie() { return evenementPublie; }
    public void setEvenementPublie(boolean v) { this.evenementPublie = v; }
    public String getDateCreation() { return dateCreation; }
    public List<String> getJournal() { return journal; }
}
