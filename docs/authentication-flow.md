# NexDrive Authentication Flow

## 1. Email/password registration

1. The frontend sends email and password to Auth-Service `POST /api/auth/register`.
2. Auth-Service starts registration and sends a verification code through its email-delivery integration.
3. The user submits the code to `POST /api/auth/register/verify`.
4. Successful verification returns an `AuthResponse`; the frontend stores the access token in React state and the refresh token in session storage.

The registration endpoint intentionally returns a generic message rather than confirming whether an address is already registered.

## 2. Email/password login

1. The frontend sends credentials to `POST /api/auth/login`.
2. Auth-Service authenticates the user.
3. Auth-Service issues an access token and refresh token.
4. The frontend keeps the access token in memory and stores the refresh token under `nexdrive_refresh_token` in `sessionStorage`.

## 3. Access-token validation

- Auth-Service signs JWTs using its configured RSA private key.
- Drive-Service validates tokens using the corresponding RSA public key.
- Drive-Service validates the configured issuer (`nexdrive`) and audience (`nexdrive-drive`).
- The frontend attaches the access token as a Bearer token to Drive-Service requests.

The configured access-token lifetime is 900 seconds (15 minutes).

## 4. Refresh and logout

- Refresh requests send the refresh token to `POST /api/auth/refresh`.
- The frontend coordinates concurrent refresh attempts through one shared in-flight promise because refresh-token rotation is single-use.
- A successful refresh replaces the session tokens.
- Logout sends the refresh token to `POST /api/auth/logout`; the frontend clears its local session in a `finally` block.
- Configured refresh-token idle lifetime is 7 days and absolute session lifetime is 30 days.

## 5. Google OAuth sign-in

1. The browser is redirected to Auth-Service `/oauth2/authorization/google`.
2. Spring Security handles the Google OAuth authorization callback.
3. The OAuth success handler creates a short-lived application authorization code and redirects to the configured frontend URL.
4. The frontend callback page exchanges that code at `POST /api/auth/oauth/exchange`.
5. Auth-Service returns the application's access and refresh tokens.

The application authorization code is distinct from the Google provider's authorization code and from the application's JWT access token.

## 6. Password reset

1. Frontend requests a reset using `POST /api/auth/password/forgot`.
2. Auth-Service sends a reset code when the account is eligible.
3. Frontend submits email, OTP and new password to `POST /api/auth/password/reset`.

The forgot-password endpoint uses a generic response to avoid disclosing whether an email address has an account.

## 7. Service-to-service security

Storage-Service does not use the user's browser JWT for its internal object endpoints. Drive-Service sends a separate `X-Internal-Token` header, which Storage-Service checks using a constant-time comparison. Keep this secret server-side and configure the same value on both services.

## 8. Key source files

- Auth: `AuthController`, `AuthService`, `JwtService`, `RefreshTokenService`, `OAuthLoginSuccessHandler`
- Drive: `JwtConfig`, `SecurityConfig`
- Storage: `InternalAuthFilter`
- Frontend: `auth/AuthContext.jsx`, `services/authApi.js`, `api/client.js`
