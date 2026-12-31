package tn.agence.paiement.ws;

import jakarta.xml.ws.WebFault;

@WebFault(name = "FondsInsuffisantFault", targetNamespace = "http://agence.tn/paiement")
public class FondsInsuffisantFault extends Exception {
    public FondsInsuffisantFault(String message) {
        super(message);
    }
}
