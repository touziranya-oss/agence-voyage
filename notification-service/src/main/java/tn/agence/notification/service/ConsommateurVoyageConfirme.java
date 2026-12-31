package tn.agence.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tn.agence.commun.Attente;
import tn.agence.commun.Env;
import tn.agence.notification.model.VoyageConfirme;

/** Consommateur RabbitMQ de l'événement VoyageConfirme. */
public class ConsommateurVoyageConfirme {
    private static final Logger LOG = LoggerFactory.getLogger(ConsommateurVoyageConfirme.class);
    private static final String ECHANGE = "agence.evenements";
    private static final String FILE = "notification.voyage-confirme";
    private static final String CLE = "voyage.confirme";

    public void demarrer() {
        ConnectionFactory fabrique = new ConnectionFactory();
        fabrique.setHost(Env.get("RABBITMQ_HOST", "localhost"));
        fabrique.setAutomaticRecoveryEnabled(true);
        while (true) {
            try {
                Connection connexion = fabrique.newConnection();
                Channel canal = connexion.createChannel();
                canal.exchangeDeclare(ECHANGE, "topic", true);
                canal.queueDeclare(FILE, true, false, false, null);
                canal.queueBind(FILE, ECHANGE, CLE);
                canal.basicConsume(FILE, false, (tag, message) -> {
                    long numero = message.getEnvelope().getDeliveryTag();
                    try {
                        VoyageConfirme evenement =
                                new ObjectMapper().readValue(message.getBody(), VoyageConfirme.class);
                        NotificationService.getInstance().traiter(evenement);
                        canal.basicAck(numero, false); // acquitté seulement après traitement
                    } catch (Exception e) {
                        LOG.error("Événement illisible, abandonné", e);
                        canal.basicReject(numero, false);
                    }
                }, tag -> { });
                LOG.info("En attente des événements VoyageConfirme");
                return;
            } catch (Exception e) {
                LOG.warn("RabbitMQ indisponible, nouvelle tentative dans 3 s ({})", e.getMessage());
                Attente.millisecondes(3000);
            }
        }
    }
}
