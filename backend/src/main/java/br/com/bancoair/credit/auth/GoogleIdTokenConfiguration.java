package br.com.bancoair.credit.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GoogleIdTokenConfiguration.GoogleAuthProperties.class)
public class GoogleIdTokenConfiguration {

    private static final String GOOGLE_JWKS_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final String GOOGLE_ISSUER = "https://accounts.google.com";
    private static final String GOOGLE_LEGACY_ISSUER = "accounts.google.com";

    @Bean
    JwtDecoder googleJwtDecoder(GoogleAuthProperties properties) {
        String clientId = properties.clientId();
        if (!StringUtils.hasText(clientId)) {
            throw new IllegalStateException("bancoair.auth.google.client-id must be configured");
        }

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_JWKS_URI)
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(validator(clientId));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> validator(String clientId) {
        OAuth2TokenValidator<Jwt> issuerAudienceAndExpiry = jwt -> {
            String issuer = jwt.getIssuer() == null ? null : jwt.getIssuer().toString();
            boolean recognizedIssuer = GOOGLE_ISSUER.equals(issuer) || GOOGLE_LEGACY_ISSUER.equals(issuer);
            boolean correctAudience = jwt.getAudience() != null && jwt.getAudience().contains(clientId);
            boolean hasExpiry = jwt.getExpiresAt() != null;
            String authorizedParty = jwt.getClaimAsString("azp");
            boolean authorizedPartyMatches = (authorizedParty == null || clientId.equals(authorizedParty))
                    && (jwt.getAudience() == null || jwt.getAudience().size() <= 1 || authorizedParty != null);
            if (recognizedIssuer && correctAudience && hasExpiry && authorizedPartyMatches) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid ID token", null));
        };
        OAuth2TokenValidator<Jwt> defaults = JwtValidators.createDefault();
        return jwt -> {
            OAuth2TokenValidatorResult defaultResult = defaults.validate(jwt);
            OAuth2TokenValidatorResult googleResult = issuerAudienceAndExpiry.validate(jwt);
            if (defaultResult.hasErrors() || googleResult.hasErrors()) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid ID token", null));
            }
            return OAuth2TokenValidatorResult.success();
        };
    }

    @ConfigurationProperties(prefix = "bancoair.auth.google")
    public record GoogleAuthProperties(String clientId) {}
}
