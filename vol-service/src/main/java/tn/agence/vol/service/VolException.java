package tn.agence.vol.service;

/** Erreur métier du service des vols, traduite en faute SOAP. */
public class VolException extends Exception {
    public VolException(String message) {
        super(message);
    }
}
