package tn.agence.hotel.resource;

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
import tn.agence.hotel.model.DemandeReservation;
import tn.agence.hotel.model.Hotel;
import tn.agence.hotel.model.ReservationHotel;
import tn.agence.hotel.service.HotelService;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class HotelRestRouter {
    private final HotelService service = HotelService.getInstance();

    @GET
    @Path("hotels")
    public List<Hotel> lister(@QueryParam("ville") String ville) {
        return service.lister(ville);
    }

    @GET
    @Path("hotels/{id}")
    public Hotel trouver(@PathParam("id") long id) {
        return service.trouver(id);
    }

    @POST
    @Path("hotels")
    @Securise(admin = true)
    public Response creer(Hotel hotel) {
        Hotel cree = service.creer(hotel);
        return Response.created(URI.create("/hotels/" + cree.getId())).entity(cree).build();
    }

    @PUT
    @Path("hotels/{id}")
    @Securise(admin = true)
    public Hotel modifier(@PathParam("id") long id, Hotel hotel) {
        return service.modifier(id, hotel);
    }

    @DELETE
    @Path("hotels/{id}")
    @Securise(admin = true)
    public Map<String, String> supprimer(@PathParam("id") long id) {
        service.supprimer(id);
        return Map.of("message", "Hôtel supprimé");
    }

    /** 201 si la réservation est créée, 200 si elle existait déjà (idempotence). */
    @POST
    @Path("reservations")
    public Response reserver(DemandeReservation demande) {
        HotelService.Resultat resultat = service.reserver(demande);
        URI adresse = URI.create("/reservations/" + demande.reference());
        return resultat.creee()
                ? Response.created(adresse).entity(resultat.reservation()).build()
                : Response.ok(resultat.reservation()).build();
    }

    @GET
    @Path("reservations/{reference}")
    public ReservationHotel consulter(@PathParam("reference") String reference) {
        return service.consulter(reference);
    }

    @PUT
    @Path("reservations/{reference}/confirmation")
    public ReservationHotel confirmer(@PathParam("reference") String reference) {
        return service.confirmer(reference);
    }

    @DELETE
    @Path("reservations/{reference}")
    public ReservationHotel annuler(@PathParam("reference") String reference) {
        return service.annuler(reference);
    }
}
