package tn.agence.notification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** E-mail "envoyé" (simulé). */
@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String reference;
    private String destinataire;
    private String sujet;
    @Column(length = 1000)
    private String contenu;
    private String dateEnvoi;

    public Notification() { }

    public Notification(String reference, String destinataire, String sujet, String contenu, String dateEnvoi) {
        this.reference = reference;
        this.destinataire = destinataire;
        this.sujet = sujet;
        this.contenu = contenu;
        this.dateEnvoi = dateEnvoi;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public String getDestinataire() { return destinataire; }
    public String getSujet() { return sujet; }
    public String getContenu() { return contenu; }
    public String getDateEnvoi() { return dateEnvoi; }
}
