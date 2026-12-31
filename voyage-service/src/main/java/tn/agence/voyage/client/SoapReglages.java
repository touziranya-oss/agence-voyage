package tn.agence.voyage.client;

import jakarta.xml.ws.BindingProvider;

/** Adresse et délais d'attente d'un port SOAP. */
final class SoapReglages {
    private SoapReglages() { }

    static <T> T configurer(T port, String adresse, int delaiMs) {
        var contexte = ((BindingProvider) port).getRequestContext();
        contexte.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, adresse);
        contexte.put("com.sun.xml.ws.connect.timeout", delaiMs);
        contexte.put("com.sun.xml.ws.request.timeout", delaiMs);
        return port;
    }
}
