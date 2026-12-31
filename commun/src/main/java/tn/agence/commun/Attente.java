package tn.agence.commun;

/** Pause utilisée par les simulations de pannes et les nouvelles tentatives. */
public final class Attente {
    private Attente() { }

    public static void millisecondes(long duree) {
        try {
            Thread.sleep(duree);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
