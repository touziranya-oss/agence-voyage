package tn.agence.notification.resource;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.Map;
import tn.agence.commun.Securise;
import tn.agence.notification.model.MessageContact;
import tn.agence.notification.service.MessageService;
import tn.agence.notification.service.NotificationService;

/** Formulaire de contact : envoi public, lecture et suivi réservés à l'administrateur. */
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContactRestRouter {
    private final MessageService service = new MessageService(NotificationService.getInstance().jpa());

    @POST
    @Path("contact")
    public Response envoyer(MessageContact message) {
        MessageContact cree = service.enregistrer(message);
        return Response.created(URI.create("/messages/" + cree.getId())).entity(cree).build();
    }

    @GET
    @Path("messages")
    @Securise(admin = true)
    public List<MessageContact> lister() {
        return service.lister();
    }

    @PUT
    @Path("messages/{id}")
    @Securise(admin = true)
    public MessageContact marquerTraite(@PathParam("id") long id) {
        return service.marquerTraite(id);
    }

    @DELETE
    @Path("messages/{id}")
    @Securise(admin = true)
    public Map<String, String> supprimer(@PathParam("id") long id) {
        service.supprimer(id);
        return Map.of("message", "Message supprimé");
    }
}
