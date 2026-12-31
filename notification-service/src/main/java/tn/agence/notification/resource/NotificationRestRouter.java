package tn.agence.notification.resource;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import tn.agence.notification.model.Notification;
import tn.agence.notification.service.NotificationService;

/** Lecture seule, pour vérifier les e-mails simulés. */
@Path("/notifications")
@Produces(MediaType.APPLICATION_JSON)
public class NotificationRestRouter {

    @GET
    public List<Notification> lister(@QueryParam("reference") String reference) {
        return NotificationService.getInstance().lister(reference);
    }
}
