package br.com.bancoair.credit.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GoogleAuthControllerTest {

    private static final String CLIENT_ID = "test-google-client-id";
    private static KeyPair keyPair;
    private static JwtEncoder encoder;
    private static MockMvc mockMvc;

    @BeforeAll
    static void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        RSAKey signingKey = new RSAKey.Builder((java.security.interfaces.RSAPublicKey) keyPair.getPublic())
                .privateKey((java.security.interfaces.RSAPrivateKey) keyPair.getPrivate())
                .keyID("test-key")
                .build();
        JWKSource<SecurityContext> source = new ImmutableJWKSet<>(new JWKSet(signingKey));
        encoder = new NimbusJwtEncoder(source);

        JwtDecoder decoder = NimbusJwtDecoder.withPublicKey(
                (java.security.interfaces.RSAPublicKey) keyPair.getPublic()).build();
        ((NimbusJwtDecoder) decoder).setJwtValidator(GoogleIdTokenConfiguration.validator(CLIENT_ID));
        mockMvc = MockMvcBuilders.standaloneSetup(new GoogleAuthController(new GoogleIdTokenService(decoder)))
                .setControllerAdvice(new AuthenticationExceptionHandler())
                .build();
    }

    @Test
    void validGoogleTokenIsCryptographicallyVerifiedButDoesNotClaimBankingSession() throws Exception {
        String signed = token(CLIENT_ID, "https://accounts.google.com", Instant.now().plusSeconds(300));
        mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + signed + "\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andExpect(content().string(""));
    }

    @Test
    void rejectsAlteredSignatureWithoutCookieOrDiagnosticDetails() throws Exception {
        String token = token(CLIENT_ID, "https://accounts.google.com", Instant.now().plusSeconds(300));
        String altered = token.substring(0, token.length() - 2) + "aa";
        assertUnauthorized(altered);
    }

    @Test
    void rejectsWrongAudienceIssuerExpiryAndUnknownProvider() throws Exception {
        assertUnauthorized(token("another-client", "https://accounts.google.com", Instant.now().plusSeconds(300)));
        assertUnauthorized(token(CLIENT_ID, "https://attacker.example", Instant.now().plusSeconds(300)));
        assertUnauthorized(token(CLIENT_ID, "https://accounts.google.com", Instant.now().minusSeconds(300)));
        assertUnauthorized(token(CLIENT_ID, "https://unknown-idp.example", Instant.now().plusSeconds(300)));
    }

    @Test
    void validatesAuthorizedPartyWheneverPresentAndRequiresItForMultipleAudiences() throws Exception {
        Instant expiresAt = Instant.now().plusSeconds(300);
        assertUnauthorized(token(List.of(CLIENT_ID), "https://accounts.google.com", expiresAt, "another-client"));
        assertUnauthorized(token(List.of(CLIENT_ID, "another-audience"), "https://accounts.google.com", expiresAt, null));
        new GoogleIdTokenService(localDecoder()).validate(
                token(List.of(CLIENT_ID, "another-audience"), "https://accounts.google.com", expiresAt, CLIENT_ID));
    }

    @Test
    void missingClientIdFailsConfigurationWithoutExposingConfigurationValue() {
        GoogleIdTokenConfiguration configuration = new GoogleIdTokenConfiguration();
        assertThatThrownBy(() -> configuration.googleJwtDecoder(new GoogleIdTokenConfiguration.GoogleAuthProperties(" ")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("bancoair.auth.google.client-id must be configured");
    }

    @Test
    void reportsLocalCryptographicValidationLatency() throws Exception {
        String signed = token(CLIENT_ID, "https://accounts.google.com", Instant.now().plusSeconds(300));
        GoogleIdTokenService service = new GoogleIdTokenService(localDecoder());
        for (int index = 0; index < 100; index++) service.validate(signed);
        long started = System.nanoTime();
        int iterations = 2_000;
        for (int index = 0; index < iterations; index++) service.validate(signed);
        double averageMillis = (System.nanoTime() - started) / 1_000_000.0 / iterations;
        System.out.printf("Local offline Google ID token validation: %.3f ms/op (%d iterations, RSA-2048, in-memory public key)%n",
                averageMillis, iterations);
        assertThat(averageMillis).isPositive();
    }

    private static JwtDecoder localDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(
                (java.security.interfaces.RSAPublicKey) keyPair.getPublic()).build();
        decoder.setJwtValidator(GoogleIdTokenConfiguration.validator(CLIENT_ID));
        return decoder;
    }

    private static void assertUnauthorized(String idToken) throws Exception {
        mockMvc.perform(post("/api/v1/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"" + idToken + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andExpect(jsonPath("$.error").value("Authentication failed"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("invalid_token"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("signature"))));
    }

    private static String token(String audience, String issuer, Instant expiresAt) throws Exception {
        return token(List.of(audience), issuer, expiresAt, null);
    }

    private static String token(List<String> audiences, String issuer, Instant expiresAt, String authorizedParty)
            throws Exception {
        var claims = org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("google-user-subject")
                .audience(audiences)
                .issuedAt(expiresAt.isBefore(Instant.now()) ? expiresAt.minusSeconds(30) : Instant.now().minusSeconds(1))
                .expiresAt(expiresAt)
                .claim("email", "test@example.invalid")
                .claims(claimSet -> {
                    if (authorizedParty != null) claimSet.put("azp", authorizedParty);
                }).build();
        return encoder.encode(JwtEncoderParameters.from(org.springframework.security.oauth2.jwt.JwsHeader
                .with(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256)
                .keyId("test-key").build(), claims)).getTokenValue();
    }
}
