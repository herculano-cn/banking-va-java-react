# Backend Google OIDC token validation

## Endpoint contract

`POST /api/v1/auth/google` receives the temporary Google OpenID Connect **ID token** (not an access token or authorization code) from the frontend over HTTPS:

```json
{"idToken":"<Google signed ID token>"}
```

On a bad/missing token, the endpoint returns `401` with the generic body `{"error":"Authentication failed"}`. It does not issue a cookie or expose decoder/identity-provider details. For a valid Google token, the endpoint currently returns `503` without a body or cookie: this repository contains neither a banking-session/JWT issuer nor a trusted mapping from Google `sub` to an existing bank account. It deliberately does not treat Google authentication alone as authorization for a bank account and does not mint a parallel session. The endpoint must be integrated with the approved banking-session issuer and account-linking policy before it can return a successful login or meet the session-cookie acceptance criteria.

The frontend story sends the temporary credential to Spring Boot for session issuance. Its token-or-code description is ambiguous; this endpoint contract currently supports an ID token only. An authorization code requires a separate backend code-exchange/callback design with state/CSRF protections and is not accepted here.

## Configuration and validation

Set `GOOGLE_OAUTH_CLIENT_ID` in the backend deployment environment to the expected Google OAuth client ID. `bancoair.auth.google.client-id` can also be supplied through external Spring configuration. If neither is set, decoder configuration fails closed at startup. No client secret is needed to verify an ID token and none is read, logged, or committed.

The Spring Security Nimbus decoder accepts RS256 only, fetches Google's public signing keys from `https://www.googleapis.com/oauth2/v3/certs`, verifies the signature, applies standard timestamp validation including `exp`, and enforces the configured audience and Google issuer (`https://accounts.google.com` or the documented legacy `accounts.google.com`). Nimbus caches JWKS keys and refreshes them as required for key rotation; verification does not make a network call for each token. The JWKS URI is a fixed Google endpoint, not caller-controlled. Operational environments must allow its initial key retrieval and refresh.

Authentication failures are intentionally indistinguishable. Do not enable request-body logging, HTTP wire logging, or tracing that captures the `idToken`. TLS is required in deployment; `Secure` cookies cannot be relied on over plaintext HTTP.

## Session integration and cookie policy (pending)

No session cookie is emitted at this stage. Once the existing banking session issuer and Google-identity/account authorization mapping are provided, the successful response should set that issuer's session in an `HttpOnly; Secure; SameSite=Strict` cookie with an explicit path and expiry, and return no session token in JSON. If a real cross-site authorization-code callback later requires `SameSite=None`, the backend flow must use OAuth `state` plus callback CSRF protections. Do not loosen cookie policy or create a new session-signing secret as a workaround.

## Verification / latency

Run `./mvnw -f backend/pom.xml test` (or `mvn -f backend/pom.xml test` where Maven is installed). `GoogleAuthControllerTest` includes an offline local benchmark: generated RSA-2048 signing key, in-memory public-key verifier, 100 warmups and 2,000 validations, no Google network/JWKS fetch or DB. The printed time represents local cryptographic decode and claim validation only; it does not measure network, initial key fetch/rotation, endpoint infrastructure, session issuance or production SLA. Record the measured value from the test run rather than treating it as a guarantee.
