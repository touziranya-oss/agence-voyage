package tn.agence.notification.service;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import tn.agence.commun.ApiException;
import tn.agence.commun.Jpa;
import tn.agence.notification.model.MessageContact;

public class MessageService {
    private final Jpa jpa;

    public MessageService(Jpa jpa) {
        this.jpa = jpa;
    }

    public MessageContact enregistrer(MessageContact m) {
        ApiException.exiger(m != null, "Corps JSON obligatoire");
        ApiException.exiger(m.getNom() != null && !m.getNom().isBlank() && m.getNom().length() <= 100,
                "nom est obligatoire (100 caractères au plus)");
        ApiException.exiger(m.getEmail() != null && m.getEmail().length() <= 200
                && m.getEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"), "E-mail invalide");
        ApiException.exiger(m.getSujet() == null || m.getSujet().length() <= 150, "sujet trop long");
        ApiException.exiger(m.getMessage() != null && !m.getMessage().isBlank() && m.getMessage().length() <= 500,
                "message est obligatoire (500 caractères au plus)");
        m.setId(null);
        m.setTraite(false);
        m.setDateEnvoi(Instant.now().toString());
        return jpa.transaction(em -> {
            em.persist(m);
            return m;
        });
    }

    public List<MessageContact> lister() {
        return jpa.transaction(em ->
                em.createQuery("from MessageContact m order by m.id desc", MessageContact.class).getResultList());
    }

    public MessageContact marquerTraite(long id) {
        return jpa.transaction(em -> {
            MessageContact m = exiger(em, id);
            m.setTraite(true);
            return m;
        });
    }

    public void supprimer(long id) {
        jpa.transaction(em -> {
            em.remove(exiger(em, id));
            return null;
        });
    }

    private MessageContact exiger(EntityManager em, long id) {
        MessageContact m = em.find(MessageContact.class, id);
        if (m == null) {
            throw ApiException.introuvable("Message " + id + " introuvable");
        }
        return m;
    }
}
