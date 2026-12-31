package tn.agence.client.resource;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.net.URI;
import java.util.List;
import java.util.Map;
import tn.agence.client.model.Client;
import tn.agence.client.model.Identifiants;
import tn.agence.client.service.ClientService;
import tn.agence.commun.ApiException;
import tn.agence.commun.Securise;
import tn.agence.commun.Utilisateur;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ClientRestRouter {
    private final ClientService service = ClientService.getInstance();

    @POST
    @Path("clients")
    public Response inscrire(Identifiants demande) {
        Client client = service.inscrire(demande);
        return Response.created(URI.create("/clients/" + client.getId())).entity(client).build();
    }

    @POST
    @Path("auth/login")
    public Map<String, String> connecter(Identifiants demande) {
        return Map.of("token", service.connecter(demande), "type", "Bearer");
    }

    @GET
    @Path("clients")
    @Securise(admin = true)
    public List<Client> lister() {
        return service.lister();
    }

    @GET
    @Path("clients/{id}")
    @Securise
    public Client trouver(@PathParam("id") long id, @Context SecurityContext contexte) {
        verifierAcces(id, contexte);
        return service.trouver(id);
    }

    @PUT
    @Path("clients/{id}")
    @Securise
    public Client modifier(@PathParam("id") long id, Identifiants demande, @Context SecurityContext contexte) {
        verifierAcces(id, contexte);
        return service.modifier(id, demande);
    }

    @DELETE
    @Path("clients/{id}")
    @Securise
    public Response supprimer(@PathParam("id") long id, @Context SecurityContext contexte) {
        verifierAcces(id, contexte);
        service.supprimer(id);
        return Response.ok(Map.of("message", "Client supprimé")).build();
    }

    /** Un client n'accède qu'à son propre compte ; l'administrateur accède à tous. */
    private void verifierAcces(long id, SecurityContext contexte) {
        Utilisateur u = (Utilisateur) contexte.getUserPrincipal();
        if (u.id() != id && !u.estAdmin()) {
            throw new ApiException(403, "Accès interdit à ce compte");
        }
    }
}
