# Application API and deployment configuration

All application endpoints are under `/api/v1`. JSON errors share this shape:

```json
{"timestamp":"2026-10-13T12:00:00Z","status":400,"code":"VALIDATION_FAILED","message":"Check the highlighted fields and try again.","traceId":"...","fieldErrors":{"email":"must be a well-formed email address"}}
```

The trace ID is returned in `X-Trace-Id`, included in error responses, and attached to server error logs. Unexpected failures return a generic user-facing message; internal details stay in logs.

## Authentication

- `POST /api/v1/auth/register` accepts `{ "name", "email", "password" }`. `name` is the brand's full display name, including spaces. Passwords must be at least 12 characters and are stored as PBKDF2 hashes. It returns `201` with non-secret account metadata (`brandId`, `email`, `accessExpiresAt`) and sets HttpOnly `SS_JWT` and rotating `SS_REFRESH` cookies. Neither token is included in JSON.
- `POST /api/v1/auth/login` accepts `{ "email", "password" }` and returns the same non-secret metadata while setting both HttpOnly cookies. Browser clients authenticate using cookies with `credentials: include`; the access token is not exposed to JavaScript.
- `POST /api/v1/auth/refresh` uses the `SS_REFRESH` cookie and returns non-secret account metadata while rotating both cookies. Refresh tokens last 30 days, with a 90-day absolute session-family limit by default. Reuse of an already-consumed token revokes the entire family. This endpoint does not require an access JWT, but remains CSRF-protected.
- `POST /api/v1/auth/logout` revokes the refresh-token family from its cookie, then expires both auth cookies.
- `POST /api/v1/auth/sessions/revoke` requires an access JWT, revokes all refresh sessions for that brand, and clears the current browser cookies.
- `GET /api/v1/auth/me` returns the current brand profile.
- `GET /api/v1/auth/csrf` initializes and returns the CSRF token. Browser clients should make this request with credentials, read the `XSRF-TOKEN` cookie, and send its value as `X-XSRF-TOKEN` on POST, PUT, PATCH, and DELETE requests. This also protects OAuth-cookie authenticated browser requests.
- Start Google sign-in by navigating to `/oauth2/authorization/google`. Google returns to `/login/oauth2/code/google`; after verifying Google's email, the backend sets a short-lived HttpOnly `SS_JWT` cookie and a rotating HttpOnly `SS_REFRESH` cookie, then redirects to `<SOCIALSPARK_FRONTEND_URL>/auth/callback`. The client then calls `/api/v1/auth/me` with credentials. An existing account with the same verified Google email is linked to that Google subject.
- Because the frontend and API are cross-site, auth and CSRF cookies use `SameSite=None; Secure`; the application refuses to start with cookie settings that would break this requirement. Browser requests must include credentials, and the frontend must use the CSRF token from `GET /api/v1/auth/csrf` in `X-XSRF-TOKEN` for POST requests, including refresh and logout. CORS must list the exact frontend origin and allow credentials.

## Brand profile and workspace

`GET /api/v1/brand` and `PATCH /api/v1/brand` manage the profile (`name`, `description`, `goals`, `website`, `targetAudience`, `niches`, `challenges`). All PATCH fields are optional, so onboarding can save each step independently. Omitted fields are unchanged; send an empty string to clear a text field and an empty `goals`, `niches`, or `challenges` array to clear that list. Goals are an optional ordered list of up to 50 strings (each up to 500 characters); niches are an optional ordered list of up to 50 labels (each up to 120 characters); challenges are an optional ordered list of up to 50 strings (each up to 500 characters). Duplicate labels are trimmed and removed. Website values must be complete `http` or `https` URLs. Workspace collections are scoped to the authenticated brand; IDs from another brand are treated as not found.

| Resource | Routes | Main fields |
|---|---|---|
| Pillars | `/api/v1/brand/pillars` (GET/POST), `/{id}` (PUT/DELETE) | `name`, `description`; responses include nullable `contentTypeId` |
| Content types | `/api/v1/brand/content-types` (GET/POST), `/{id}` (PUT/DELETE) | `name`, `description`, `pillarIds`; each pillar can belong to one content type only |
| Social channels | `/api/v1/brand/channels` (GET/POST), `/{id}` (PUT/DELETE) | `platform`, optional `handle` |
| Channel templates | `/api/v1/brand/channels/{channelId}/templates` (GET/POST), `/{id}` (PUT/DELETE) | `name`, `description`, `structure` |
| Ideas | `/api/v1/brand/ideas` (GET/POST), `/{id}` (PUT/DELETE) | `title`, `body`, optional `status` |
| Journal entries | `/api/v1/brand/journal-entries` (GET/POST), `/{id}` (PUT/DELETE) | `occurredAt`, `title`, `body` |
| Drafts | `/api/v1/brand/drafts` (GET/POST), `/{id}` (PUT/DELETE) | required `channelId`, `format`, `status`, `content`; optional `pillarIds` and `contentTypeIds` lists, title, schedule |

Conversation persistence is modeled for the next AI-chat endpoints: brand-owned conversations and separately paged messages. The message repository returns a `Slice` ordered by sequence, avoiding a total-count query and avoiding loading an entire history when opening a conversation.

## Dashboard

`GET /api/v1/dashboard?timeZone=Africa%2FLagos` returns the authenticated brand's dashboard in one payload. The `timeZone` query parameter is an optional IANA zone used only for the activity streak and source labels; it defaults to `UTC`. The JWT subject scopes every query to its brand.

The response includes the brand's full name exactly as stored (including spaces), recent activity streak, new ideas since the last dashboard request, days since the most recent journal entry, the knowledge score and its previous-week snapshot, lifetime and rolling seven-day counts, up to three non-archived ideas, and up to three most recently approved drafts for Instagram, TikTok, X, LinkedIn, YouTube, or Facebook. The dashboard does not split or otherwise transform the name. Idea provenance is nullable for legacy ideas saved before source tracking. The approved `when` value is an ISO-8601 approval timestamp so the frontend can format it for the user's locale.

The activity streak counts successful sign-ins, journal entries or edits, brainstorm ideas or edits, user messages, and draft creation or edits on consecutive local calendar days. The knowledge score is a product heuristic, not an AI confidence measure: six onboarding dimensions contribute 10 points each (brand foundation, niches, audience, at least one goal, at least one pillar or content type, and at least one social channel); lifetime ideas, drafts, and journals contribute up to 10 points each; at least 10 ideas, drafts, and journal entries in the last seven days fills the final 10 points. The previous score is the latest saved daily snapshot on or before seven days ago; until a historical snapshot exists, it equals the current score. A dashboard request records its visit time and refreshes that day's score snapshot. No audience metrics are synthesized.

Social account connection routes support Meta Facebook Pages and Instagram professional accounts. `SocialChannel` continues to represent planned platform strategy; `SocialAccount` represents an actually connected provider identity. Post/insight sync jobs and audit generation are separate future flows.

- `GET /api/v1/brand/social-accounts` lists connected accounts for the authenticated brand.
- `POST /api/v1/brand/social-accounts/oauth/facebook` and `/instagram` return an `authorizationUrl`; open it in a popup so the main app keeps its in-memory JWT session.
- Meta redirects to `/oauth2/meta/callback`. On success, the backend redirects the popup to `<SOCIALSPARK_FRONTEND_URL>/settings/social-accounts/connect?flow=<id>` and sets a short-lived, HttpOnly, flow-scoped `SS_META_FLOW` cookie. The frontend uses this cookie only for the pending selection requests; provider credentials and Social Spark JWTs are not put in URLs.
- `GET /api/v1/brand/social-accounts/oauth/pending/{flowId}` returns selectable account identities. For Facebook authorization this lists managed Pages and linked Instagram professional accounts. Selecting an Instagram identity also connects its supporting Page. Selecting a Page includes its linked Instagram account when available.
- `POST /api/v1/brand/social-accounts/oauth/pending/{flowId}/complete` accepts `{ "accountIds": ["provider-id"] }` and saves the selected account records. Send the normal `X-XSRF-TOKEN` header after initializing `/api/v1/auth/csrf`. The endpoint returns just the newly connected records and clears the flow cookie. The frontend can notify the opener to refresh its account list and close the popup.
- Flow IDs are not credentials: each request also requires the HttpOnly capability cookie. OAuth state is one-time, completion is serialized, and selection expires after the configured short TTL.

No social post or insight data is fetched in this connection flow. Meta app credentials and callback URLs must be configured in the environment table below. The connected Meta scopes are limited to account discovery; additional scopes for later publishing or analytics should be requested when those features are introduced.

## Environment variables

Application properties and defaults are centralized in `src/main/resources/application.properties`.

| Variable | Purpose | Production guidance |
|---|---|---|
| `DATABASE_URL`, `DATABASE_DRIVER`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | Database connection. Defaults to in-memory H2 for development. | Use a managed PostgreSQL database and its JDBC driver (`org.postgresql.Driver`). |
| `SOCIALSPARK_JWT_SECRET` | HS256 signing and verification key. | Supply a randomly generated secret of at least 32 UTF-8 bytes through a secret manager. Never commit it. |
| `SOCIALSPARK_JWT_ISSUER` | JWT issuer claim. | Keep stable across API instances. |
| `SOCIALSPARK_ACCESS_TOKEN_TTL` | JWT access-token lifetime, ISO-8601 duration. | Keep short; default is 15 minutes. |
| `SOCIALSPARK_REFRESH_TOKEN_TTL` | Sliding refresh-token lifetime, ISO-8601 duration. | Defaults to 30 days; each rotation is capped by the session-family lifetime. |
| `SOCIALSPARK_REFRESH_FAMILY_TTL` | Absolute maximum lifetime for a refresh-token family, ISO-8601 duration. | Defaults to 90 days; require a new sign-in after the family expires. |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth client credentials. | Register `https://<api-host>/login/oauth2/code/google` as an authorized redirect URI in Google Cloud. |
| `SOCIALSPARK_FRONTEND_URL` | Frontend callback base URL. | Set to the exact deployed frontend origin. |
| `SOCIALSPARK_CORS_ALLOWED_ORIGINS` | Comma-separated allowed browser origins. | Use explicit origins; do not use `*` with credentials. |
| `SOCIALSPARK_COOKIE_SECURE` | Marks auth and CSRF cookies Secure. | Required as `true` for the cross-site cookie flow. |
| `SOCIALSPARK_COOKIE_SAME_SITE` | SameSite policy for auth and CSRF cookies. | Required as `None` for this cross-site deployment, with Secure enabled. |
| `SOCIALSPARK_OAUTH_COOKIE_TTL` | Google sign-in JWT cookie lifetime. | Keep at or below access-token TTL. |
| `H2_CONSOLE_ENABLED` | Enables the development H2 console. | Keep `false` in production. |
| `META_APP_ID`, `META_APP_SECRET` | Meta app credentials used only by the backend. | Store as secrets; configure the two callback URIs in the Meta app. |
| `META_GRAPH_API_VERSION` | Version segment for Meta Graph API requests. | Set to a currently supported version and upgrade deliberately. |
| `META_FACEBOOK_REDIRECT_URI`, `META_INSTAGRAM_REDIRECT_URI` | OAuth callback URIs; both may target `/oauth2/meta/callback`. | Must exactly match the redirect URIs registered with Meta. |
| `META_FACEBOOK_SCOPES`, `META_INSTAGRAM_SCOPES` | Least-privilege account discovery scopes (`pages_show_list,pages_read_engagement,instagram_basic` and `instagram_business_basic` by default). | Request only the scopes needed for each approved feature; Meta review/advanced access may be required for users outside app roles. |
| `META_OAUTH_FLOW_TTL` | Lifetime of a pending account selection. | Keep short; default is 10 minutes. |
| `SOCIALSPARK_TOKEN_ENCRYPTION_KEY` | Base64-encoded 32-byte AES-GCM key for provider credentials. | Required operational secret: set a unique random key in production and retain it for decryption/rotation. The checked-in default is development-only. |

## Implementation notes

MVC controllers validate requests and call services; services enforce brand ownership and coordinate repositories. JWT subjects hold the brand UUID. Google sign-in requires a verified email before creating an account or linking an existing email. Google OAuth uses Spring Security's temporary server session; Meta social authorization uses a short-lived, single-use database state record. API authorization uses JWTs. Schema changes remain Flyway-managed and Hibernate validates them at startup.
