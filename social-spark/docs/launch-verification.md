# SocialSpark launch verification

Use `SPRING_PROFILES_ACTIVE=prod` for deployment. The checkout defaults to the dev profile, which uses local H2 settings. See the [project README](../../README.md) for a local run.

## Release configuration

- Set `DATABASE_URL` to a PostgreSQL JDBC URL, with `DATABASE_USERNAME` and `DATABASE_PASSWORD`. Flyway applies the schema on startup.
- Set `SOCIALSPARK_JWT_SECRET` to a unique random secret of at least 32 UTF-8 bytes. Set `SOCIALSPARK_TOKEN_ENCRYPTION_KEY` to a separate Base64-encoded 32-byte key.
- Set `SOCIALSPARK_FRONTEND_URL` to the deployed HTTPS frontend origin. Include it in the comma-separated `SOCIALSPARK_CORS_ALLOWED_ORIGINS`.
- Set `GROQ_API_KEY` on the backend to enable Journal voice transcription. Typed entries work without it.
- Set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` for Google sign-in. Register the public API origin’s `/login/oauth2/code/google` callback with the Google OAuth client.
- Set `NEXT_PUBLIC_API_URL` to the deployed API origin before building the frontend. The value is included at build time.

## Automated checks

Run `./mvnw test` in the backend and `npm run lint`, `npm run build`, and `npm run typecheck` in the frontend. To exercise the backend suite on a disposable PostgreSQL database, set `DATABASE_DRIVER=org.postgresql.Driver` and the three database variables above before running the suite. Use a fresh database for this check.

## Deployed browser checks

1. In a fresh browser session on the real frontend origin, visit the dashboard while signed out. Verify the login redirect, then register, complete onboarding, and return to the dashboard after a reload.
2. Change onboarding selections using Back before submitting and verify saved channels and strategy reflect the final choices. Check the empty dashboard and verify logout returns protected pages to login.
3. Sign in as an existing Google user and register as a new Google user. Verify both callbacks and that only the new account enters onboarding. Cancel once and verify the error screen.
4. Repeat sign-in, a protected mutation, and logout in the supported browsers on the production origins. This exercises real cookie handling, CORS, and proxy configuration.
