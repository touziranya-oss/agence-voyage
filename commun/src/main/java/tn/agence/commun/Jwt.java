package tn.agence.commun;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import java.time.Instant;

/** Création et vérification des jetons JWT (HS256, secret partagé JWT_SECRET). */
public final class Jwt {
    private static final Algorithm ALGO =
            Algorithm.HMAC256(Env.get("JWT_SECRET", "secret-de-demonstration-a-changer"));
    private static final String EMETTEUR = "client-service";

    private Jwt() { }

    public static String creer(long clientId, String email, String role) {
        return JWT.create()
                .withIssuer(EMETTEUR)
                .withSubject(String.valueOf(clientId))
                .withClaim("email", email)
                .withClaim("role", role)
                .withExpiresAt(Instant.now().plusSeconds(2 * 3600))
                .sign(ALGO);
    }

    public static DecodedJWT verifier(String jeton) {
        return JWT.require(ALGO).withIssuer(EMETTEUR).build().verify(jeton);
    }
}
