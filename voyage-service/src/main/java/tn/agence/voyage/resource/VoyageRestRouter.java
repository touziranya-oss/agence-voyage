package tn.agence.voyage.resource;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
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
import tn.agence.commun.Securise;
import tn.agence.commun.Utilisateur;
import tn.agence.voyage.model.DemandeVoyage;
import tn.agence.voyage.model.Voyage;
import tn.agence.voyage.service.VoyageService;
import tn.agence.voyage.soap.facturation.Facture;

@Path("/voyages")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class VoyageRestRouter {
    private final VoyageService service = VoyageService.getInstance();

    /**
     * Lance la saga. 201 : voyage créé (le champ "statut" donne le résultat) ;
     * 200 : la même Idempotency-Key avait déjà été traitée.
     */
    @POST
    @Securise
    public Response creer(DemandeVoyage demande, @HeaderParam("Idempotency-Key") String cle,
                          @Context SecurityContext contexte) {
        VoyageService.Resultat r = service.creer(utilisateur(contexte), demande, cle);
        return r.cree()
                ? Response.created(URI.create("/voyages/" + r.voyage().getId())).entity(r.voyage()).build()
                : Response.ok(r.voyage()).build();
    }

    @GET
    @Securise
    public List<Voyage> lister(@Context SecurityContext contexte) {
        return service.lister(utilisateur(contexte));
    }

    @GET
    @Path("{id}")
    @Securise
    public Voyage trouver(@PathParam("id") long id, @Context SecurityContext contexte) {
        return service.trouver(id, utilisateur(contexte));
    }

    @GET
    @Path("{id}/facture")
    @Securise
    public Facture facture(@PathParam("id") long id, @Context SecurityContext contexte) {
        return service.facture(id, utilisateur(contexte));
    }

    @PUT
    @Path("{id}/reprise")
    @Securise(admin = true)
    public Voyage reprendre(@PathParam("id") long id, @Context SecurityContext contexte) {
        return service.reprendre(id, utilisateur(contexte));
    }

    @DELETE
    @Path("{id}")
    @Securise
    public Voyage annuler(@PathParam("id") long id, @Context SecurityContext contexte) {
        return service.annuler(id, utilisateur(contexte));
    }

    private Utilisateur utilisateur(SecurityContext contexte) {
        return (Utilisateur) contexte.getUserPrincipal();
    }
}
