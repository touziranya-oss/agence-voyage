package tn.agence.paiement.ws;

import jakarta.xml.ws.WebFault;

@WebFault(name = "CarteInvalideFault", targetNamespace = "http://agence.tn/paiement")
public class CarteInvalideFault extends Exception {
    public CarteInvalideFault(String message) {
        super(message);
    }
}
