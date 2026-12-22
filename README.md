# SocialSpark

SocialSpark is a content assistant for creators who want to share what they are building, learning, and doing. The Journal captures everyday experiences as text or voice so they can become useful context for future content. Its 3D avatar represents the builder's creative assistant and guides creators through the workspace.

Email authentication, onboarding, the dashboard, and Journal are wired to the backend. Journal records audio, transcribes it through Groq Whisper Large v3, and lets the creator edit the transcript before saving. Brainstorm is a preview. Idea generation and creation are marked **Coming soon**.

## Project layout

| Directory | Stack |
| --- | --- |
| `socialspark-frontend/` | Next.js App Router, React, TypeScript, and Tailwind CSS |
| `social-spark/` | Spring Boot, Java 21, Flyway, and Spring Data JPA. H2 for local development and PostgreSQL for production. |

## Run locally

Install **JDK 21**, **Node.js 24**, and **npm**. The backend includes a Maven wrapper. Run the backend and frontend in separate terminals from the cloned repository.

### 1. Start the backend

Set credentials in the environment of your backend terminal or IDE run configuration. Spring Boot reads the launch process environment. Use your own provider settings and keep them out of the repository.

| Variable | Purpose |
| --- | --- |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth client configuration. For local sign-in, register `http://localhost:8080/login/oauth2/code/google` as the redirect URI in your OAuth client. |
| `GROQ_API_KEY` | Server-side credential for Journal voice transcription. |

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

If you are working on typed Journal only and do not have a Groq key, explicitly set the backend property to empty for that run. For example, in PowerShell:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev" "-Dspring-boot.run.arguments=--socialspark.groq.api-key="
```

### 2. Start the frontend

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
