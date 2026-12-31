package tn.agence.paiement;

import jakarta.xml.ws.Endpoint;
import java.util.concurrent.Executors;
import tn.agence.commun.Env;
import tn.agence.paiement.ws.PaiementWebService;

public class PaiementApplication {
    public static void main(String[] args) {
        Endpoint endpoint = Endpoint.create(new PaiementWebService());
        // Indispensable : consulterStatut doit répondre pendant qu'une autorisation est bloquée
        endpoint.setExecutor(Executors.newFixedThreadPool(20));
        int port = Env.getInt("PORT", 8085);
        endpoint.publish("http://0.0.0.0:" + port + "/paiement");
        System.out.println("Service SOAP paiement prêt : http://localhost:" + port + "/paiement?wsdl");
    }
}
