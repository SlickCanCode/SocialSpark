# SocialSpark

Next.js (App Router) application built with TypeScript and Tailwind CSS: landing page, log in, sign up, brand onboarding, dashboard, and voice-first journal.

```bash
npm install
npm run dev       # http://localhost:3000
npm run lint      # ESLint check
npm run typecheck # TypeScript strict check
npm run build     # Production build
```

## Routes

- `/` — Marketing landing page (`app/(marketing)/page.tsx`)
- `/login` — Log in (`app/(auth)/login/page.tsx`)
- `/signup` — Sign up and brand onboarding (`app/(auth)/signup/page.tsx`)
- `/dashboard` — Mobile-first dashboard (`app/(app)/dashboard/page.tsx`)
- `/journal` — Voice-first journal (`app/(app)/journal/page.tsx`)

## Structure

- `app/layout.tsx` & `app/globals.css` — Single root layout (`next/font/google` Newsreader & Instrument Sans), Tailwind CSS theme tokens, dark mode variables, and keyframes
- `components/ui/` — Shared UI primitives (`Button`, `Chip`, `Card`, `Sheet`, `Icon`, `Avatar`, `Toast`)
- `components/shell/` — Responsive navigation shell (`Shell`)
- `components/marketing/` — Landing page and desktop/mobile platform diagrams
- `components/auth/` — Auth flow, typed onboarding reducer, and per-question components
- `components/dashboard/` — Dashboard screen
- `components/journal/` — Journal screen, reader sheet, and live voice composer
- `hooks/` — Typed custom hooks (`useCountUp`, `useTypewriter`, `useTimeZone`, `useVoiceRecorder`, `useReducedMotion`)
- `lib/api.ts` & `types/index.ts` — Typed data models and backend API stubs
