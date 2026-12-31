package tn.agence.paiement.service;

public class FondsInsuffisantException extends Exception {
    public FondsInsuffisantException(String message) {
        super(message);
    }
}
