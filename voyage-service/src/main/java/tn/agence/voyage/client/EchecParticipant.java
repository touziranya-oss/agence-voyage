package tn.agence.voyage.client;

/**
 * Échec d'un appel à un autre service. "incertain" = pas de réponse fiable
 * (délai dépassé, erreur technique) : l'opération a peut-être été faite.
 */
public class EchecParticipant extends Exception {
    private final boolean incertain;

    public EchecParticipant(String message, boolean incertain) {
        super(message);
        this.incertain = incertain;
    }

    public boolean isIncertain() {
        return incertain;
    }
}
