# SocialSpark staging

Staging follows the GitHub `staging` branch. Configure Cloudflare and Render to deploy that branch so the test site has a stable address. Keep staging data in its own Neon project.

## Provider configuration

1. Create a free Neon PostgreSQL project for staging. In Render's secret environment settings, use a PostgreSQL JDBC URL in the form `jdbc:postgresql://HOST/DATABASE?sslmode=require`, with the Neon role and password entered separately. Flyway initializes the schema on startup.
2. Connect Render to the SocialSpark GitHub repository and apply the root `render.yaml` Blueprint. Choose the free plan shown in the Blueprint. Set `SOCIALSPARK_FRONTEND_URL` and `SOCIALSPARK_CORS_ALLOWED_ORIGINS` to the staging Worker HTTPS origin. Generate a unique JWT secret and a separate Base64-encoded 32-byte token encryption key. Add the Groq and Google credentials through Render's secret environment settings.
3. Connect Cloudflare Workers Builds to the same GitHub repository. Use Worker name `socialspark-staging`, production branch `staging`, and root directory `socialspark-frontend`. Set the build command to `npx opennextjs-cloudflare build` and the deploy command to `npx opennextjs-cloudflare deploy`. Set the public build variable `NEXT_PUBLIC_API_URL` to the Worker HTTPS origin. Set the Worker runtime variable `STAGING_API_ORIGIN` to the Render HTTPS origin with no trailing slash.
4. Register `https://WORKER-HOST/login/oauth2/code/google` in the staging Google OAuth client. On Render, set `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_REDIRECTURI` to that same callback.

Only the public Worker URL is embedded in the frontend build. The Worker forwards API and OAuth requests to Render and preserves redirects and cookies. Keep credentials out of the Git repository, build arguments, and all `NEXT_PUBLIC_*` settings.

## Verify the deployed site

Follow [launch verification](launch-verification.md) using the Worker origin. On a phone, record a test voice note, confirm transcription starts on stop, edit the transcript, and save it. Generate one idea, generate a batch, inspect citations, save an idea, and reload to check persistence. Use a separate staging account and synthetic entries. Test after a Render cold start, then redeploy and confirm the entries survive.

Brainstorm conversations entered in the current preview stay in the preview.
