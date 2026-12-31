package tn.agence.voyage.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.MessageProperties;
import org.slf4j.LoggerFactory;
import tn.agence.commun.Env;
import tn.agence.voyage.model.VoyageConfirme;

/** Publie l'événement VoyageConfirme sur RabbitMQ. */
public class PublicateurEvenements {
    private static final String ECHANGE = "agence.evenements";
    private static final String FILE = "notification.voyage-confirme";
    private static final String CLE = "voyage.confirme";

    /** Renvoie faux si RabbitMQ n'a pas accepté le message (il sera republié plus tard). */
    public boolean publier(VoyageConfirme evenement) {
        ConnectionFactory fabrique = new ConnectionFactory();
        fabrique.setHost(Env.get("RABBITMQ_HOST", "localhost"));
        fabrique.setConnectionTimeout(3000);
        try (Connection connexion = fabrique.newConnection(); Channel canal = connexion.createChannel()) {
            canal.exchangeDeclare(ECHANGE, "topic", true);
            // La file est déclarée ici aussi pour ne rien perdre si le consommateur démarre plus tard
            canal.queueDeclare(FILE, true, false, false, null);
            canal.queueBind(FILE, ECHANGE, CLE);
            canal.confirmSelect();
            canal.basicPublish(ECHANGE, CLE, MessageProperties.PERSISTENT_TEXT_PLAIN,
                    new ObjectMapper().writeValueAsBytes(evenement));
            canal.waitForConfirmsOrDie(3000);
            return true;
        } catch (Exception e) {
            LoggerFactory.getLogger(getClass()).warn("Événement non publié : {}", e.toString());
            return false;
        }
    }
}
