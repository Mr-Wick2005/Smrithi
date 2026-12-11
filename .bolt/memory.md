# Project memory

## Product intent & audience

- Smrithi ("Your memory, intelligently managed") — an Android personal-memory app: reliable reminders, alarms, voice notes, calendar/tasks, notes, and an AI assistant that operates on the user's real Smrithi data (not a generic chatbot).
- Existing native Android Studio (Kotlin) project is the source of truth for Android functionality; any web/Bolt UI design work must be translated into the native implementation, not shipped as a prototype.
- Brief demands production-grade behavior: working CRUD, persistence, background sync, notification/alarm reliability across reboots, offline support, error handling — no static screens, no fake data, no dead buttons.
- Open-source/kept integrations: Gemini (AI parsing) and Supabase (backend), with API secrets kept server-side (edge function). Existing backend functionality must be preserved, not removed.

## Brand personality & voice

- Premium, modern, intelligent, calm, trustworthy. Product people use every day; every screen and interaction must have a purpose.

## Visual design & UX direction

- Current identity is already strong (midnight-navy/charcoal surfaces, violet/electric-blue accents, token-based theming, light+dark). Direction chosen: evolve it rather than rebrand; focus on motion, home dashboard hierarchy, and voice-capture experience.
- Aesthetic rules: subtle gradients, soft lighting, controlled glass effects, refined typography, consistent rounded components; avoid excessive gradients/glassmorphism, generic AI-dashboard looks, decorative clutter.
- Motion: intentional but lightweight — micro-interactions, recording waveforms, animated task completion, bottom sheets, skeletons/shimmer, pull-to-refresh; no transitions that slow common tasks.
- Accessibility baseline: 48dp+ touch targets, readable typography with dynamic font scaling, sufficient contrast, screen-reader support, responsive across Android screen sizes, clear permission explanations.
- All colors via reusable design tokens.

## Decisions, constraints & rationale

- "1 minute → 1 hour" parser bug root-caused: silent "+1 hour" fallback when parsing failed (both offline fallback paths and Gemini trusting model math). Fixed by: deterministic server-side duration math in the deployed Supabase edge function (computed in user timezone) and removing silent fallback guesses in-app — ambiguous input now routes to clarification UI instead of guessing.
- Quick Capture/power-button shortcut fix: background launch from voice session is blocked on many OEMs; added fallback that posts a high-priority "Tap to capture" notification if both launch attempts fail. Full fix may require user to set Smrithi as default assistant app.
- Android 13+ notification permission was never requested (reminders silently invisible); now requested on first launch.
- Architecture audit: navigation, alarms, boot-restore, full-screen reminders are real and wired; no fake data. Capture screens already handle ambiguity correctly — the bug was in a parallel fallback path, not the screens.
- Constraints respected: Android background-execution/alarm/full-screen-intent restrictions; no arbitrary power-button interception (manufacturer-dependent); no API keys client-side; keep modular architecture compatible with the existing project.
- Sandbox has no Java toolchain — changes verified by inspection only; first Android Studio build is the real verification. Changes are conservative, using APIs already present in the project.

## Open questions & assumptions

- Unverified on device: spoken "remind me in 1 minute" accuracy, power-button shortcut behavior, Android compile of the new permission/fallback code.
- Whether the user will set Smrithi as default assistant app (most reliable power-button path) — pending user action.
- Redesign plan (motion + dashboard hierarchy + voice capture on existing token foundation) is proposed but not yet approved.
- Assistant feature (brief section F — AI on real Smrithi reminders/notes) doesn't exist yet; identified as the biggest structural gap. Next build step after user approval.
- Power-button shortcut configured via manufacturer settings — to be investigated separately, per brief.