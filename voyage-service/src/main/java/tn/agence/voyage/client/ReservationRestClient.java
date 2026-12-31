package tn.agence.voyage.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Client REST de hotel-service et voiture-service (mêmes routes /reservations). */
public class ReservationRestClient {
    private static final ObjectMapper JSON = new ObjectMapper();
    // HTTP/1.1 explicite : Grizzly perd le corps de la requête lors d'une tentative de passage en HTTP/2
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(3)).build();
    private final String base;

    public ReservationRestClient(String base) {
        this.base = base;
    }

    /** Renvoie le montant de la réservation. */
    public BigDecimal reserver(Map<String, Object> demande) throws EchecParticipant {
        try {
            JsonNode reponse = envoyer(requete("/reservations")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(demande))));
            return reponse.get("montant").decimalValue();
        } catch (IOException e) {
            throw new EchecParticipant(e.getMessage(), true);
        }
    }

    public void confirmer(String reference) throws EchecParticipant {
        envoyer(requete("/reservations/" + reference + "/confirmation")
                .PUT(HttpRequest.BodyPublishers.noBody()));
    }

    public void annuler(String reference) throws EchecParticipant {
        envoyer(requete("/reservations/" + reference).DELETE());
    }

    private HttpRequest.Builder requete(String chemin) {
        return HttpRequest.newBuilder(URI.create(base + chemin)).timeout(Duration.ofSeconds(10));
    }

    private JsonNode envoyer(HttpRequest.Builder requete) throws EchecParticipant {
        try {
            HttpResponse<String> reponse = http.send(requete.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode corps = JSON.readTree(reponse.body());
            if (reponse.statusCode() >= 300) {
                String message = corps.path("erreur").asText("HTTP " + reponse.statusCode());
                throw new EchecParticipant(message, reponse.statusCode() >= 500);
            }
            return corps;
        } catch (IOException e) {
            throw new EchecParticipant("Service injoignable (" + base + ")", true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EchecParticipant("Appel interrompu", true);
        }
    }
}
