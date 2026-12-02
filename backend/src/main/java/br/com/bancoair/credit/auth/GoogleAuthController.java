package br.com.bancoair.credit.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Accepts a Google OIDC ID token for validation before banking-session integration. */
@RestController
@RequestMapping("/api/v1/auth/google")
@Tag(name = "Authentication", description = "Google OIDC token validation")
public class GoogleAuthController {

    private final GoogleIdTokenService tokenService;

    public GoogleAuthController(GoogleIdTokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping
    @Operation(summary = "Validate a Google OIDC ID token")
    public ResponseEntity<Void> authenticate(@RequestBody(required = false) GoogleIdTokenRequest request) {
        String idToken = request == null ? null : request.idToken();
        tokenService.validate(idToken);

        // No banking JWT/session issuer or Google-identity-to-account mapping exists in this repository.
        // Fail closed instead of claiming login success or minting a parallel, untrusted session.
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    public record GoogleIdTokenRequest(String idToken) {}
}
