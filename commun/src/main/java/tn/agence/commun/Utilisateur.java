package tn.agence.commun;

import java.security.Principal;

/** Utilisateur connecté, extrait du JWT. */
public record Utilisateur(long id, String email, String role) implements Principal {
    @Override
    public String getName() {
        return email;
    }

    public boolean estAdmin() {
        return "ADMIN".equals(role);
    }
}
