package tn.agence.vol;

import jakarta.xml.ws.Endpoint;
import java.util.concurrent.Executors;
import tn.agence.commun.Env;
import tn.agence.vol.service.VolService;
import tn.agence.vol.ws.VolWebService;

public class VolApplication {
    public static void main(String[] args) {
        VolService.getInstance().initialiserDonnees();
        Endpoint endpoint = Endpoint.create(new VolWebService());
        // Sans executor, les requêtes SOAP seraient traitées une par une
        endpoint.setExecutor(Executors.newFixedThreadPool(10));
        int port = Env.getInt("PORT", 8082);
        endpoint.publish("http://0.0.0.0:" + port + "/vol");
        System.out.println("Service SOAP vol prêt : http://localhost:" + port + "/vol?wsdl");
    }
}
