package tn.agence.vol.ws;

import jakarta.xml.ws.WebFault;

@WebFault(name = "VolFault", targetNamespace = "http://agence.tn/vol")
public class VolFault extends Exception {
    public VolFault(String message) {
        super(message);
    }
}
