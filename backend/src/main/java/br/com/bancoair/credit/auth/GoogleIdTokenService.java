package br.com.bancoair.credit.auth;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

@Service
public class GoogleIdTokenService {

    private final JwtDecoder jwtDecoder;

    public GoogleIdTokenService(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    public Jwt validate(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new InvalidGoogleTokenException();
        }
        try {
            return jwtDecoder.decode(idToken);
        } catch (JwtException exception) {
            throw new InvalidGoogleTokenException();
        }
    }

    public static class InvalidGoogleTokenException extends RuntimeException {
        public InvalidGoogleTokenException() {
            super("Invalid Google ID token");
        }
    }
}
