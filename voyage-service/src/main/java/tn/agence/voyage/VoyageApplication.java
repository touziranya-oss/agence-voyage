package tn.agence.voyage;

import tn.agence.commun.Env;
import tn.agence.commun.RestServer;
import tn.agence.voyage.resource.OffreRestRouter;
import tn.agence.voyage.resource.VoyageRestRouter;
import tn.agence.voyage.service.VoyageService;

public class VoyageApplication {
    public static void main(String[] args) {
        VoyageService.getInstance().demarrer();
        RestServer.demarrer(Env.getInt("PORT", 8087), VoyageRestRouter.class, OffreRestRouter.class);
        RestServer.attendre();
    }
}
