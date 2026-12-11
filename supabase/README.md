# Smrithi Supabase Edge Function (`parse-reminder`)

This Edge Function calls Gemini server-side to extract structured reminder JSON from natural-language input while keeping `GEMINI_API_KEY` completely out of the Android application.

## Security Rules

- **Never** place `GEMINI_API_KEY` in `local.properties`, `BuildConfig`, Kotlin code, `strings.xml`, or Git.
- The Android app authenticates to Supabase using only `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` (never a service-role key).
- `GEMINI_API_KEY` lives exclusively in Supabase Edge Function secrets (production) or a gitignored `supabase/.env` file (local development).

---

## Local Development Setup

1. Create `supabase/.env` (this file is gitignored):

   ```env
   GEMINI_API_KEY=your_gemini_api_key_here
   ```

2. Serve the Edge Function locally using the Supabase CLI:

   ```powershell
   supabase functions serve parse-reminder --env-file supabase/.env
   ```

3. Test the local endpoint:

   ```powershell
   curl -X POST "http://127.0.0.1:54321/functions/v1/parse-reminder" `
     -H "Content-Type: application/json" `
     -H "apikey: YOUR_SUPABASE_PUBLISHABLE_KEY" `
     -d '{"text":"Tomorrow at 7 PM remind me to submit my database assignment, high priority.","timezone":"Asia/Kolkata","currentDateTime":"2026-12-02T13:48:00+05:30"}'
   ```

---

## Production Setup & Deployment

1. Link your Supabase project (if not already linked):

   ```powershell
   supabase link --project-ref hhxpmyvcjrepyqlyxybd
   ```

2. Set the Gemini API key as a Supabase secret:

   ```powershell
   supabase secrets set GEMINI_API_KEY=your_gemini_api_key_here
   ```

3. Deploy the Edge Function:

   ```powershell
   supabase functions deploy parse-reminder
   ```

4. Test the deployed Edge Function:

   ```powershell
   curl -X POST "https://hhxpmyvcjrepyqlyxybd.supabase.co/functions/v1/parse-reminder" `
     -H "Content-Type: application/json" `
     -H "apikey: YOUR_SUPABASE_PUBLISHABLE_KEY" `
     -H "Authorization: Bearer YOUR_SUPABASE_PUBLISHABLE_KEY" `
     -d '{"text":"Tomorrow at 7 PM remind me to submit my database assignment, high priority.","timezone":"Asia/Kolkata","currentDateTime":"2026-12-02T13:48:00+05:30"}'
   ```

---

## Response & Fallback Behavior

- On valid extraction, the function returns HTTP `200` with strict JSON (`title`, `description`, `date`, `time`, `timezone`, `priority`, `recurrence`, `transcript`, `confidence`).
- On genuine ambiguity (e.g., `"Call John at 8"`), it returns HTTP `200` with `status: "ambiguous"`, `reason`, `message`, and `options`.
- On any upstream Gemini error, timeout, or invalid output, it returns a structured `4xx`/`5xx` JSON error and the Android `CompositeReminderParser` automatically falls back to the local deterministic `IntelligentReminderParser`.
- All scheduled alarms on Android still pass through `ReminderValidator` before `AndroidAlarmScheduler`.
