package tn.agence.client.model;

/** Corps JSON reçu à l'inscription, à la connexion et à la modification. */
public record Identifiants(String nom, String email, String motDePasse) {
}
