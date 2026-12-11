# Project memory

## Product intent & audience

- Smrithi ("Your memory, intelligently managed") — an Android personal-memory app: reliable reminders, alarms, voice notes, calendar/tasks, notes, and an AI assistant that operates on the user's real Smrithi data (not a generic chatbot).
- Existing native Android Studio (Kotlin) project is the source of truth for Android functionality; web UI work is translated into the native implementation, not shipped as the product.
- Production-grade behavior demanded: working CRUD, persistence, background sync, notification/alarm reliability across reboots, offline support, error handling — no static screens, no fake data, no dead buttons (Android app always uses real data).
- Integrations: Gemini (AI parsing + assistant) and Supabase (backend), API keys held server-side via edge functions; existing backend functionality preserved.

## Brand personality & voice

- Premium, modern, intelligent, calm, trustworthy; every screen and interaction must have a purpose.

## Visual design & UX direction

- Existing identity retained (midnight-navy/charcoal surfaces, violet/electric-blue accents, token-based theming, light+dark); evolution over rebrand — focus on motion, home dashboard hierarchy, voice-capture experience.
- Aesthetic: subtle gradients, soft lighting, controlled glass, refined typography, consistent rounded components; avoid excessive gradients/glassmorphism, generic AI-dashboard looks, decorative clutter.
- Motion: lightweight micro-interactions, recording waveforms, animated task completion, bottom sheets, skeletons/shimmer, pull-to-refresh; no transitions that slow common tasks.
- Accessibility: 48dp+ touch targets, dynamic font scaling, sufficient contrast, screen-reader support, responsive across Android sizes, clear permission explanations.
- All colors via reusable design tokens; assistant UI (chat, loading dots, error banners, suggestion chips) follows the same tokens.

## Decisions, constraints & rationale

- "1 minute → 1 hour" parser bug fixed: deterministic server-side duration math in the deployed Supabase edge function (user timezone) + removal of silent fallback guesses in-app; ambiguous input routes to clarification UI.
- Quick Capture/power-button shortcut: background launch blocked on many OEMs; fallback posts a high-priority "Tap to capture" notification; full fix may require Smrithi as default assistant app.
- Android 13+ notification permission now requested on first launch.
- **Assistant built and deployed**: `assistant-query` edge function (holds Gemini key server-side, answers only from user's real reminders/notes, admits ignorance); Android Assistant screen wired into DI/navigation, opened from sparkle icon on home top bar; answers can include tappable follow-up suggestions. This closes the previously identified biggest structural gap.
- Bolt sidebar preview: native Android can't render there; added a lightweight Vite web preview (`prototype/index.html`) showing app screens in a phone frame — redesigned home dashboard + assistant. Preview's assistant calls the same live backend; its sample tasks/notes are placeholders for demo only, clearly flagged as such.
- Constraints: Android background-execution/alarm/full-screen-intent restrictions; no arbitrary power-button interception; no API keys client-side; keep modular architecture compatible.
- Sandbox has no Java toolchain — Android changes verified by inspection only; first Android Studio build is the real verification. Web preview builds successfully.

## Open questions & assumptions

- Unverified on device: "remind me in 1 minute" accuracy, power-button shortcut behavior, Android compile of permission/fallback code and new assistant files.
- Whether user will set Smrithi as default assistant app (most reliable power-button path) — pending user action.
- Redesign plan (motion + dashboard hierarchy + voice capture) proposed but not formally approved; preview may serve as approval aid.
- Power-button shortcut via manufacturer settings — to be investigated separately.