package tn.agence.commun;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.Map;

/** Routes techniques : santé du service et démonstration de l'erreur 500. */
@Path("/diagnostic")
@Produces(MediaType.APPLICATION_JSON)
public class DiagnosticRouter {

    @GET
    @Path("/sante")
    public Map<String, String> sante() {
        return Map.of("statut", "UP");
    }

    @GET
    @Path("/erreur")
    public Map<String, String> erreur() {
        throw new IllegalStateException("Panne simulée pour tester le code 500");
    }
}
