package tn.agence.facturation;

import jakarta.xml.ws.Endpoint;
import java.util.concurrent.Executors;
import tn.agence.commun.Env;
import tn.agence.facturation.ws.FacturationWebService;

public class FacturationApplication {
    public static void main(String[] args) {
        Endpoint endpoint = Endpoint.create(new FacturationWebService());
        endpoint.setExecutor(Executors.newFixedThreadPool(10));
        int port = Env.getInt("PORT", 8086);
        endpoint.publish("http://0.0.0.0:" + port + "/facturation");
        System.out.println("Service SOAP facturation prêt : http://localhost:" + port + "/facturation?wsdl");
    }
}
