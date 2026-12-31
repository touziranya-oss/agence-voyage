package tn.agence.notification.service;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tn.agence.commun.Jpa;
import tn.agence.notification.model.Notification;
import tn.agence.notification.model.VoyageConfirme;

public class NotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);
    private static final NotificationService INSTANCE = new NotificationService();
    private final Jpa jpa = new Jpa("notification");

    public static NotificationService getInstance() {
        return INSTANCE;
    }

    /** Base du service, partagée avec les messages de contact. */
    public Jpa jpa() {
        return jpa;
    }

    /** Idempotent : un événement reçu deux fois n'envoie qu'un e-mail. */
    public void traiter(VoyageConfirme evenement) {
        jpa.transaction(em -> {
            boolean dejaTraite = !em.createQuery("from Notification n where n.reference = :ref", Notification.class)
                    .setParameter("ref", evenement.reference()).getResultList().isEmpty();
            if (!dejaTraite) {
                String contenu = "Votre voyage " + evenement.reference() + " est confirmé. Montant : "
                        + evenement.montant() + " TND. Facture : " + evenement.factureNumero();
                em.persist(new Notification(evenement.reference(), evenement.clientEmail(),
                        "Confirmation de votre voyage", contenu, Instant.now().toString()));
                LOG.info("E-mail simulé à {} : {}", evenement.clientEmail(), contenu);
            }
            return null;
        });
    }

    public List<Notification> lister(String reference) {
        return jpa.transaction(em -> em.createQuery(
                        "from Notification n where :ref is null or n.reference = :ref order by n.id", Notification.class)
                .setParameter("ref", reference)
                .getResultList());
    }
}
