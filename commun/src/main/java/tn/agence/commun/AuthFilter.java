package tn.agence.commun;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.SecurityContext;
import java.security.Principal;

/** Vérifie l'en-tête "Authorization: Bearer <jeton>" des routes @Securise. */
@Securise
public class AuthFilter implements ContainerRequestFilter {

    @Context
    private ResourceInfo route;

    @Override
    public void filter(ContainerRequestContext requete) {
        String entete = requete.getHeaderString("Authorization");
        if (entete == null || !entete.startsWith("Bearer ")) {
            requete.abortWith(Erreurs.reponse(401, "Jeton manquant"));
            return;
        }
        Utilisateur utilisateur;
        try {
            DecodedJWT jwt = Jwt.verifier(entete.substring(7));
            utilisateur = new Utilisateur(Long.parseLong(jwt.getSubject()),
                    jwt.getClaim("email").asString(), jwt.getClaim("role").asString());
        } catch (JWTVerificationException e) {
            requete.abortWith(Erreurs.reponse(401, "Jeton invalide ou expiré"));
            return;
        }
        Securise annotation = route.getResourceMethod().getAnnotation(Securise.class);
        if (annotation != null && annotation.admin() && !utilisateur.estAdmin()) {
            requete.abortWith(Erreurs.reponse(403, "Réservé à l'administrateur"));
            return;
        }
        requete.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return utilisateur;
            }

            @Override
            public boolean isUserInRole(String role) {
                return role.equals(utilisateur.role());
            }

            @Override
            public boolean isSecure() {
                return false;
            }

            @Override
            public String getAuthenticationScheme() {
                return "Bearer";
            }
        });
    }
}
