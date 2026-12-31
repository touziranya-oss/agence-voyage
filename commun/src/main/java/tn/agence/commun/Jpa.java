package tn.agence.commun;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;

/** Petit utilitaire JPA : une fabrique par service et des transactions explicites. */
public class Jpa {
    private final EntityManagerFactory fabrique;

    public Jpa(String uniteDePersistance) {
        Map<String, Object> proprietes = new HashMap<>();
        String url = System.getenv("DB_URL");
        if (url != null && !url.isBlank()) {
            proprietes.put("jakarta.persistence.jdbc.url", url);
        }
        fabrique = Persistence.createEntityManagerFactory(uniteDePersistance, proprietes);
    }

    /** Travail à exécuter dans une transaction ; E permet de lever des fautes SOAP. */
    public interface Travail<T, E extends Exception> {
        T executer(EntityManager em) throws E;
    }

    /** Valide la transaction si tout va bien, l'annule (rollback) sinon. */
    public <T, E extends Exception> T transaction(Travail<T, E> travail) throws E {
        EntityManager em = fabrique.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T resultat = travail.executer(em);
            tx.commit();
            return resultat;
        } finally {
            if (tx.isActive()) {
                tx.rollback();
            }
            em.close();
        }
    }
}
