package tn.agence.voyage.resource;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.xml.ws.WebServiceException;
import java.util.List;
import tn.agence.commun.ApiException;
import tn.agence.voyage.client.VolClient;
import tn.agence.voyage.soap.vol.Vol;

/** Façade REST (JSON) devant la recherche du service SOAP hérité des vols. */
@Path("/offres")
@Produces(MediaType.APPLICATION_JSON)
public class OffreRestRouter {
    private static final VolClient VOLS = new VolClient();

    @GET
    @Path("vols")
    public List<Vol> vols(@QueryParam("depart") String depart, @QueryParam("destination") String destination) {
        try {
            return VOLS.rechercher(depart, destination);
        } catch (WebServiceException e) {
            throw new ApiException(503, "Le service des vols est indisponible");
        }
    }
}
