package tn.agence.commun;

/** Lecture des variables d'environnement avec valeur par défaut. */
public final class Env {
    private Env() { }

    public static String get(String nom, String defaut) {
        String valeur = System.getenv(nom);
        return (valeur == null || valeur.isBlank()) ? defaut : valeur;
    }

    public static int getInt(String nom, int defaut) {
        return Integer.parseInt(get(nom, String.valueOf(defaut)));
    }
}
