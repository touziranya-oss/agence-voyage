package tn.agence.notification;

import tn.agence.commun.Env;
import tn.agence.commun.RestServer;
import tn.agence.notification.resource.ContactRestRouter;
import tn.agence.notification.resource.NotificationRestRouter;
import tn.agence.notification.service.ConsommateurVoyageConfirme;
import tn.agence.notification.service.NotificationService;

public class NotificationApplication {
    public static void main(String[] args) {
        NotificationService.getInstance(); // ouvre la base avant le premier événement
        RestServer.demarrer(Env.getInt("PORT", 8088), NotificationRestRouter.class, ContactRestRouter.class);
        new ConsommateurVoyageConfirme().demarrer();
        RestServer.attendre();
    }
}
