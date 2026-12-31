package tn.agence.client.service;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;
import tn.agence.client.model.Client;
import tn.agence.client.model.Identifiants;
import tn.agence.commun.ApiException;
import tn.agence.commun.Jpa;
import tn.agence.commun.Jwt;

public class ClientService {
    private static final ClientService INSTANCE = new ClientService();
    private final Jpa jpa = new Jpa("client");

    public static ClientService getInstance() {
        return INSTANCE;
    }

    public Client inscrire(Identifiants demande) {
        ApiException.exiger(demande != null, "Corps JSON obligatoire");
        verifierNom(demande.nom());
        verifierEmail(demande.email());
        verifierMotDePasse(demande.motDePasse());
        return jpa.transaction(em -> {
            if (chercherParEmail(em, demande.email()) != null) {
                throw ApiException.conflit("Un compte existe déjà avec cet e-mail");
            }
            return creer(em, demande.nom(), demande.email(), demande.motDePasse(), "CLIENT");
        });
    }

    /** Vérifie le mot de passe et renvoie un JWT. */
    public String connecter(Identifiants demande) {
        ApiException.exiger(demande != null && demande.email() != null && demande.motDePasse() != null,
                "email et motDePasse sont obligatoires");
        Client client = jpa.transaction(em -> chercherParEmail(em, demande.email()));
        if (client == null || !BCrypt.checkpw(demande.motDePasse(), client.getMotDePasseHache())) {
            throw new ApiException(401, "E-mail ou mot de passe incorrect");
        }
        return Jwt.creer(client.getId(), client.getEmail(), client.getRole());
    }

    public List<Client> lister() {
        return jpa.transaction(em ->
                em.createQuery("from Client c order by c.id", Client.class).getResultList());
    }

    public Client trouver(long id) {
        return jpa.transaction(em -> exiger(em, id));
    }

    public Client modifier(long id, Identifiants demande) {
        ApiException.exiger(demande != null, "Corps JSON obligatoire");
        ApiException.exiger(demande.nom() != null || demande.motDePasse() != null,
                "nom ou motDePasse à modifier");
        if (demande.nom() != null) {
            verifierNom(demande.nom());
        }
        if (demande.motDePasse() != null) {
            verifierMotDePasse(demande.motDePasse());
        }
        return jpa.transaction(em -> {
            Client client = exiger(em, id);
            if (demande.nom() != null) {
                client.setNom(demande.nom());
            }
            if (demande.motDePasse() != null) {
                client.setMotDePasseHache(BCrypt.hashpw(demande.motDePasse(), BCrypt.gensalt()));
            }
            return client;
        });
    }

    public void supprimer(long id) {
        jpa.transaction(em -> {
            em.remove(exiger(em, id));
            return null;
        });
    }

    /** Comptes de démonstration créés au premier démarrage. */
    public void initialiserDonnees() {
        jpa.transaction(em -> {
            if (chercherParEmail(em, "admin@agence.tn") == null) {
                creer(em, "Administrateur", "admin@agence.tn", "admin123", "ADMIN");
                creer(em, "Sami Demo", "sami@demo.tn", "secret123", "CLIENT");
                // Ces deux adresses provoquent des pannes de facturation (voir README)
                creer(em, "Panne Facture", "facture.panne@demo.tn", "secret123", "CLIENT");
                creer(em, "Retry Facture", "facture.retry@demo.tn", "secret123", "CLIENT");
            }
            return null;
        });
    }

    private Client creer(EntityManager em, String nom, String email, String motDePasse, String role) {
        Client client = new Client();
        client.setNom(nom);
        client.setEmail(email.toLowerCase());
        client.setMotDePasseHache(BCrypt.hashpw(motDePasse, BCrypt.gensalt()));
        client.setRole(role);
        em.persist(client);
        return client;
    }

    private Client chercherParEmail(EntityManager em, String email) {
        return em.createQuery("from Client c where c.email = :email", Client.class)
                .setParameter("email", email.toLowerCase())
                .getResultStream().findFirst().orElse(null);
    }

    private Client exiger(EntityManager em, long id) {
        Client client = em.find(Client.class, id);
        if (client == null) {
            throw ApiException.introuvable("Client " + id + " introuvable");
        }
        return client;
    }

    private void verifierNom(String nom) {
        ApiException.exiger(nom != null && !nom.isBlank(), "Le nom est obligatoire");
    }

    private void verifierEmail(String email) {
        ApiException.exiger(email != null && email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"),
                "E-mail invalide");
    }

    private void verifierMotDePasse(String motDePasse) {
        ApiException.exiger(motDePasse != null && motDePasse.length() >= 6,
                "Le mot de passe doit contenir au moins 6 caractères");
    }
}
