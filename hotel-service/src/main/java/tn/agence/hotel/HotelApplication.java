package tn.agence.hotel;

import tn.agence.commun.Env;
import tn.agence.commun.RestServer;
import tn.agence.hotel.resource.HotelRestRouter;
import tn.agence.hotel.service.HotelService;

public class HotelApplication {
    public static void main(String[] args) {
        HotelService.getInstance().initialiserDonnees();
        RestServer.demarrer(Env.getInt("PORT", 8083), HotelRestRouter.class);
        RestServer.attendre();
    }
}
