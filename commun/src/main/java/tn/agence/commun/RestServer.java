package tn.agence.commun;

import java.net.URI;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

/** Démarre un serveur HTTP embarqué (Grizzly) avec les routeurs JAX-RS donnés. */
public final class RestServer {
    private RestServer() { }

    public static void demarrer(int port, Class<?>... routeurs) {
        ResourceConfig config = new ResourceConfig(routeurs);
        config.register(JacksonFeature.withoutExceptionMappers());
        config.register(Erreurs.Metier.class);
        config.register(Erreurs.Json.class);
        config.register(Erreurs.Http.class);
        config.register(Erreurs.Interne.class);
        config.register(AuthFilter.class);
        config.register(DiagnosticRouter.class);
        GrizzlyHttpServerFactory.createHttpServer(URI.create("http://0.0.0.0:" + port + "/"), config);
        System.out.println("Service REST prêt sur le port " + port);
    }

    /** Empêche la fin du programme principal. */
    public static void attendre() {
        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
