package tn.agence.client;

import tn.agence.client.resource.ClientRestRouter;
import tn.agence.client.service.ClientService;
import tn.agence.commun.Env;
import tn.agence.commun.RestServer;

public class ClientApplication {
    public static void main(String[] args) {
        ClientService.getInstance().initialiserDonnees();
        RestServer.demarrer(Env.getInt("PORT", 8081), ClientRestRouter.class);
        RestServer.attendre();
    }
}
