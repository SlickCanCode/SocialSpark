# SocialSpark staging

Staging follows the GitHub `staging` branch. Configure Cloudflare and Render to deploy that branch so the test site has a stable address. Keep staging data in its own Neon project.

## Cloudflare, Render, and Neon

1. Create a free Neon PostgreSQL project for staging. In Render's secret environment settings, use a PostgreSQL JDBC URL in the form `jdbc:postgresql://HOST/DATABASE?sslmode=require`, with the Neon role and password entered separately. Flyway initializes the schema on startup.
2. Connect Render to the SocialSpark GitHub repository and apply the root `render.yaml` Blueprint. Choose the free plan shown in the Blueprint. Set `SOCIALSPARK_FRONTEND_URL` and `SOCIALSPARK_CORS_ALLOWED_ORIGINS` to the staging Worker HTTPS origin. Generate a unique JWT secret and a separate Base64-encoded 32-byte token encryption key. Add the Groq credentials through Render's secret environment settings.
3. Connect Cloudflare Workers Builds to the same GitHub repository. Use Worker name `socialspark-staging`, production branch `staging`, and root directory `socialspark-frontend`. Set the build command to `npx opennextjs-cloudflare build` and the deploy command to `npx opennextjs-cloudflare deploy`. Set the public build variable `NEXT_PUBLIC_API_URL` to the Worker HTTPS origin. Set the Worker runtime variable `STAGING_API_ORIGIN` to the Render HTTPS origin with no trailing slash.
4. To enable optional Google sign-in, set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` on Render. Register `https://WORKER-HOST/login/oauth2/code/google` in the staging Google OAuth client. On Render, set `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_REDIRECTURI` to that same callback.

Only the public Worker URL is embedded in the frontend build. The Worker forwards API and OAuth requests to Render and preserves redirects and cookies. Keep credentials out of the Git repository, build arguments, and all `NEXT_PUBLIC_*` settings.

## Railway

Create one project with three services. Deploy Next.js from `/socialspark-frontend` and Spring Boot from `/social-spark`, both from the GitHub `staging` branch. Railway detects the backend Dockerfile. Expose only the frontend and keep the API and PostgreSQL on the private network.

| Service | Variable | Value |
| --- | --- | --- |
| Next.js | `NEXT_PUBLIC_API_URL` | The frontend’s generated HTTPS origin |
| Next.js | `RAILWAY_API_ORIGIN` | `http://${{api.RAILWAY_PRIVATE_DOMAIN}}:8080` when the backend service is named `api` |
| Spring Boot | `SPRING_PROFILES_ACTIVE` | `prod` |
| Spring Boot | `SERVER_PORT` | `8080` |
| Spring Boot | `DATABASE_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
| Spring Boot | `DATABASE_USERNAME` | `${{Postgres.PGUSER}}` |
| Spring Boot | `DATABASE_PASSWORD` | `${{Postgres.PGPASSWORD}}` |
| Spring Boot | `SOCIALSPARK_FRONTEND_URL` and `SOCIALSPARK_CORS_ALLOWED_ORIGINS` | The frontend’s generated HTTPS origin |
| Spring Boot | `SOCIALSPARK_COOKIE_SAME_SITE` | `Lax` |

Set `SOCIALSPARK_JWT_SECRET`, `SOCIALSPARK_TOKEN_ENCRYPTION_KEY`, and `GROQ_API_KEY` in the backend service variables. Keep the default secure cookies. Substitute your actual Railway service names in variable references.

For email-only staging, leave the Google client ID, client secret, and callback override unset. To enable Google later, set both Google credentials, register `https://FRONTEND-HOST/login/oauth2/code/google` in Google Cloud, and set `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_REDIRECTURI` to that callback.

## Verify the deployed site

Follow [launch verification](launch-verification.md) using the public frontend origin. On a phone, record a test voice note, confirm transcription starts on stop, edit the transcript, and save it. Generate one idea, generate a batch, inspect citations, save an idea, and reload to check persistence. Use a separate staging account and synthetic entries. Test after a Render cold start, then redeploy and confirm the entries survive.

Brainstorm conversations entered in the current preview stay in the preview.
