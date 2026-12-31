package tn.agence.commun;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.LoggerFactory;

/** Transforme toutes les exceptions en réponses JSON {"code":..., "erreur":...}. */
public final class Erreurs {
    private Erreurs() { }

    public static Response reponse(int statut, String message) {
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("code", statut);
        corps.put("erreur", message);
        return Response.status(statut).entity(corps).type(MediaType.APPLICATION_JSON).build();
    }

    public static class Metier implements ExceptionMapper<ApiException> {
        @Override
        public Response toResponse(ApiException e) {
            return reponse(e.getStatut(), e.getMessage());
        }
    }

    /** JSON mal formé ou champ du mauvais type : 400. */
    public static class Json implements ExceptionMapper<JsonProcessingException> {
        @Override
        public Response toResponse(JsonProcessingException e) {
            return reponse(400, "JSON invalide : " + e.getOriginalMessage());
        }
    }

    /** Erreurs HTTP levées par Jersey (route inconnue 404, méthode 405, type 415...). */
    public static class Http implements ExceptionMapper<WebApplicationException> {
        @Override
        public Response toResponse(WebApplicationException e) {
            return reponse(e.getResponse().getStatus(), e.getMessage());
        }
    }

    /** Tout le reste : 500, sans divulguer les détails au client. */
    public static class Interne implements ExceptionMapper<Throwable> {
        @Override
        public Response toResponse(Throwable e) {
            LoggerFactory.getLogger(Erreurs.class).error("Erreur interne", e);
            return reponse(500, "Erreur interne du serveur");
        }
    }
}
