package tn.agence.facturation.ws;

import jakarta.xml.ws.WebFault;

@WebFault(name = "FactureFault", targetNamespace = "http://agence.tn/facturation")
public class FactureFault extends Exception {
    public FactureFault(String message) {
        super(message);
    }
}
