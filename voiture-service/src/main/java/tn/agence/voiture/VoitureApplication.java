package tn.agence.voiture;

import tn.agence.commun.Env;
import tn.agence.commun.RestServer;
import tn.agence.voiture.resource.VoitureRestRouter;
import tn.agence.voiture.service.VoitureService;

public class VoitureApplication {
    public static void main(String[] args) {
        VoitureService.getInstance().initialiserDonnees();
        RestServer.demarrer(Env.getInt("PORT", 8084), VoitureRestRouter.class);
        RestServer.attendre();
    }
}
