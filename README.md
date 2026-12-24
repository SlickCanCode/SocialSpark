# SocialSpark

SocialSpark is a content assistant for creators who want to share what they are building, learning, and doing. The Journal captures everyday experiences as text or voice so they can become useful context for future content. Its 3D avatar represents the builder's creative assistant and guides creators through the workspace.

Email authentication, onboarding, the dashboard, and Journal are wired to the backend. Journal records audio, transcribes it through Groq Whisper Large v3, and lets the creator edit the transcript before saving. Ideas generates and saves platform-independent angles from recent journals, stored brainstorm conversations, and brand setup. Brainstorm’s conversation UI is a preview. Content creation is marked **Coming soon**.

## Project layout

| Directory | Stack |
| --- | --- |
| `socialspark-frontend/` | Next.js App Router, React, TypeScript, and Tailwind CSS |
| `social-spark/` | Spring Boot, Java 21, Flyway, and Spring Data JPA. H2 for local development and PostgreSQL for production. |

## Run locally

Install **Node.js 24** and **npm**. Install **JDK 21** for full-stack development. From the cloned repository, install the frontend dependencies:

```sh
cd socialspark-frontend
npm ci
```

| Command | Use it for |
| --- | --- |
| `npm run dev:ui` | Home, Journal, and [Ideas](http://localhost:3000/ideas) with test data. Starts Next.js only and needs no Java, database, or provider keys. Saved test data resets when the server stops. |
| `npm run dev:full` | Real sign-in, journals, transcription, and idea generation. It starts Next.js and Spring Boot together in one terminal. Configure the backend environment variables below and press Ctrl+C to stop both. |

Both modes use port 3000. Full-stack mode also uses port 8080. Stop an existing local instance before switching modes.

### Backend environment

Set credentials in the environment of your backend terminal or IDE run configuration. Spring Boot reads the launch process environment. Use your own provider settings and keep them out of the repository.

| Variable | Purpose |
| --- | --- |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Optional Google OAuth client configuration. Set both values to enable Google sign-in. For local sign-in, register `http://localhost:8080/login/oauth2/code/google` as the redirect URI in your OAuth client. |
| `GROQ_API_KEY` | Server-side credential for Journal voice transcription and the default Groq Ideas route. |

Run `npm run dev:full` from `socialspark-frontend` once those settings are available. To start the backend separately, use one of the commands below.

On Windows PowerShell:

```powershell
cd social-spark
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

On macOS or Linux:

```sh
cd social-spark
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

The dev profile uses an in-memory H2 database and applies the Flyway migrations at startup. Local records disappear when the backend stops. The API listens on `http://localhost:8080` by default and allows the frontend at `http://localhost:3000`.

Typed Journal and saved Ideas are available without a provider key.

### Ideas model routing

Ideas defaults to GPT-OSS 120B on Groq. To change the model, set `IDEAS_MODEL_ID`. To switch to another OpenAI-compatible chat provider or gateway, also set `IDEAS_MODEL_BASE_URL` and `IDEAS_MODEL_API_KEY`. Use the API base URL without `/chat/completions`. Set these variables in the backend environment and restart Spring Boot after changing them.

| Variable | Default |
| --- | --- |
| `IDEAS_MODEL_PROVIDER` | `openai-compatible`. A provider with a different API can implement `ChatModelProvider` and register its own adapter ID. |
| `IDEAS_MODEL_BASE_URL` | `https://api.groq.com/openai/v1` |
| `IDEAS_MODEL_ID` | `openai/gpt-oss-120b` |
| `IDEAS_MODEL_API_KEY` | Uses `GROQ_API_KEY` only at the default Groq endpoint. Set a separate key for other endpoints. |
| `IDEAS_MODEL_JSON_MODE` | `true`. Set to `false` for models that return prompt-directed JSON without JSON Object Mode. |

The backend sends bounded context from the signed-in brand to the configured provider. One idea uses up to four journals and two stored brainstorm conversations. A batch of three uses up to eight journals and four conversations. Brand setup supplies a starter when neither source exists. Conversations made in the Brainstorm preview stay in the preview.

### Start the frontend separately

In a separate terminal:

```sh
cd socialspark-frontend
npm ci
npm run dev
```

Open [http://localhost:3000](http://localhost:3000). The frontend uses the local API by default in development. If your API runs elsewhere, set `NEXT_PUBLIC_API_URL` to its origin, without an API path. This variable is public by design and is required at production build time. Keep provider and database credentials in the backend environment.

## Verify changes

From `social-spark/`, run `./mvnw test` on macOS or Linux, or `.\mvnw.cmd test` on Windows. From `socialspark-frontend/`, run:

```sh
npm run check:design
npm run lint
npm run typecheck
```

To build for a local production-mode smoke test, set `NEXT_PUBLIC_API_URL` to `http://localhost:8080` and run `npm run build`. For deployment, use the real HTTPS API origin and set `SPRING_PROFILES_ACTIVE=prod` on the backend. Follow the [launch verification guide](social-spark/docs/launch-verification.md) for production configuration.

See the [product and design brief](PRODUCT-DESIGN.md) for UI rules, and the [backend API guide](social-spark/docs/application-api.md) for endpoints. Keep local environment files, private keys, and exported credentials out of commits.
