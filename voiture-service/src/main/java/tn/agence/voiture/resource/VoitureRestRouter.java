package tn.agence.voiture.resource;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.Map;
import tn.agence.commun.Securise;
import tn.agence.voiture.model.DemandeReservation;
import tn.agence.voiture.model.Voiture;
import tn.agence.voiture.model.ReservationVoiture;
import tn.agence.voiture.service.VoitureService;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VoitureRestRouter {
    private final VoitureService service = VoitureService.getInstance();

    @GET
    @Path("voitures")
    public List<Voiture> lister(@QueryParam("ville") String ville) {
        return service.lister(ville);
    }

    @GET
    @Path("voitures/{id}")
    public Voiture trouver(@PathParam("id") long id) {
        return service.trouver(id);
    }

    @POST
    @Path("voitures")
    @Securise(admin = true)
    public Response creer(Voiture voiture) {
        Voiture cree = service.creer(voiture);
        return Response.created(URI.create("/voitures/" + cree.getId())).entity(cree).build();
    }

    @PUT
    @Path("voitures/{id}")
    @Securise(admin = true)
    public Voiture modifier(@PathParam("id") long id, Voiture voiture) {
        return service.modifier(id, voiture);
    }

    @DELETE
    @Path("voitures/{id}")
    @Securise(admin = true)
    public Map<String, String> supprimer(@PathParam("id") long id) {
        service.supprimer(id);
        return Map.of("message", "Voiture supprimée");
    }

    /** 201 si la réservation est créée, 200 si elle existait déjà (idempotence). */
    @POST
    @Path("reservations")
    public Response reserver(DemandeReservation demande) {
        VoitureService.Resultat resultat = service.reserver(demande);
        URI adresse = URI.create("/reservations/" + demande.reference());
        return resultat.creee()
                ? Response.created(adresse).entity(resultat.reservation()).build()
                : Response.ok(resultat.reservation()).build();
    }

    @GET
    @Path("reservations/{reference}")
    public ReservationVoiture consulter(@PathParam("reference") String reference) {
        return service.consulter(reference);
    }

    @PUT
    @Path("reservations/{reference}/confirmation")
    public ReservationVoiture confirmer(@PathParam("reference") String reference) {
        return service.confirmer(reference);
    }

    @DELETE
    @Path("reservations/{reference}")
    public ReservationVoiture annuler(@PathParam("reference") String reference) {
        return service.annuler(reference);
    }
}
