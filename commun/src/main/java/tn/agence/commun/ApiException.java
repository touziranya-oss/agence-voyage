package tn.agence.commun;

/** Erreur métier portant le code HTTP à renvoyer. */
public class ApiException extends RuntimeException {
    private final int statut;

    public ApiException(int statut, String message) {
        super(message);
        this.statut = statut;
    }

    public int getStatut() {
        return statut;
    }

    public static ApiException requeteInvalide(String message) {
        return new ApiException(400, message);
    }

    public static ApiException introuvable(String message) {
        return new ApiException(404, message);
    }

    public static ApiException conflit(String message) {
        return new ApiException(409, message);
    }

    /** Lève une erreur 400 si la condition est fausse. */
    public static void exiger(boolean condition, String message) {
        if (!condition) {
            throw requeteInvalide(message);
        }
    }
}
