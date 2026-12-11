// Supabase Edge Function: parse-reminder
// Calls Gemini server-side using GEMINI_API_KEY from Edge Function environment secrets
// and returns strictly validated structured reminder JSON (or structured ambiguity).

const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const ALLOWED_PRIORITIES = new Set(["low", "medium", "high", "urgent"]);
const ALLOWED_RECURRENCES = new Set(["none", "daily", "weekdays", "weekly", "monthly", "custom"]);
const ALLOWED_AMBIGUITY_REASONS = new Set(["AmbiguousAmPm", "MissingTime", "MissingSchedule"]);

interface ParseRequestBody {
  text?: unknown;
  timezone?: unknown;
  currentDateTime?: unknown;
}

interface GeminiReminderResponse {
  status?: string;
  reason?: string;
  message?: string;
  options?: string[];
  title?: string;
  description?: string;
  date?: string | null;
  time?: string | null;
  timezone?: string;
  priority?: string;
  recurrence?: {
    type?: string;
    intervalDays?: number;
  };
  transcript?: string;
  confidence?: {
    overall?: number;
    date?: number;
    time?: number;
    priority?: number;
    title?: number;
  };
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      ...CORS_HEADERS,
      "Content-Type": "application/json",
    },
  });
}

function isValidTimeZone(tz: string): boolean {
  try {
    Intl.DateTimeFormat(undefined, { timeZone: tz });
    return true;
  } catch {
    return false;
  }
}

function isValidIsoDate(dateStr: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) return false;
  const [y, m, d] = dateStr.split("-").map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d));
  return (
    dt.getUTCFullYear() === y &&
    dt.getUTCMonth() === m - 1 &&
    dt.getUTCDate() === d
  );
}

function isValidTime24(timeStr: string): boolean {
  if (!/^\d{2}:\d{2}$/.test(timeStr)) return false;
  const [h, m] = timeStr.split(":").map(Number);
  return h >= 0 && h <= 23 && m >= 0 && m <= 59;
}

function clampConfidence(val: unknown, fallback: number): number {
  if (typeof val !== "number" || Number.isNaN(val)) return fallback;
  return Math.min(1, Math.max(0, val));
}

const NUMBER_WORDS: Record<string, number> = {
  a: 1, an: 1, one: 1, two: 2, three: 3, four: 4, five: 5, six: 6, seven: 7,
  eight: 8, nine: 9, ten: 10, eleven: 11, twelve: 12, fifteen: 15, twenty: 20,
  thirty: 30, forty: 40, "forty-five": 45, fifty: 50, sixty: 60,
};

const NUM_ALT = String.raw`\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty-five|forty|fifty|sixty`;
const UNIT_ALT = String.raw`minutes?|mins?|hours?|hrs?|days?|weeks?`;

const RELATIVE_DURATION_REGEXPS = [
  new RegExp(
    String.raw`\b(?:in\s+the\s+next|the\s+next|within|in|after)\s+(?:${NUM_ALT})\s*(?:${UNIT_ALT})\b`,
    "i"
  ),
  new RegExp(String.raw`\b(?:${NUM_ALT})\s*(?:${UNIT_ALT})\s+(?:from\s+now|later)\b`, "i"),
  new RegExp(String.raw`\b(?:in|within|after)\s+half\s+an?\s+hour\b`, "i"),
];

/**
 * Deterministically resolves relative durations ("in a minute", "after 45 minutes",
 * "two hours from now") against the user's current time. Guards against the model
 * mis-scaling units (e.g. one minute interpreted as one hour).
 */
export function resolveRelativeDuration(
  text: string,
  now: Date
): { matched: string; date: string; time: string } | null {
  const compact = text.toLowerCase().replace(/\s+/g, " ").trim();

  let match: RegExpMatchArray | null = null;
  for (const re of RELATIVE_DURATION_REGEXPS) {
    match = re.exec(compact);
    if (match) break;
  }
  if (!match) return null;
  const matchedText = match[0];

  const halfHour = /\bhalf\s+an?\s+hour\b/.test(matchedText);
  let amount: number;
  let unitSeconds: number;
  if (halfHour) {
    amount = 30;
    unitSeconds = 60;
  } else {
    const numToken = matchedText.match(new RegExp(`(${NUM_ALT})`, "i"))?.[0] ?? "";
    amount = /^\d+$/.test(numToken)
      ? parseInt(numToken, 10)
      : NUMBER_WORDS[numToken.toLowerCase()] ?? NaN;
    if (!Number.isFinite(amount) || amount <= 0) return null;
    if (/\bmin/.test(matchedText)) unitSeconds = 60;
    else if (/\bh/.test(matchedText)) unitSeconds = 3600;
    else if (/\bd/.test(matchedText)) unitSeconds = 86400;
    else if (/\bw/.test(matchedText)) unitSeconds = 604800;
    else return null;
  }

  const target = new Date(now.getTime() + amount * unitSeconds * 1000);
  const pad = (n: number) => String(n).padStart(2, "0");
  return {
    matched: matchedText,
    date: `${target.getFullYear()}-${pad(target.getMonth() + 1)}-${pad(target.getDate())}`,
    time: `${pad(target.getHours())}:${pad(target.getMinutes())}`,
  };
}

function validateGeminiOutput(
  raw: GeminiReminderResponse,
  requestedTimezone: string,
  originalText: string
): { ok: true; data: Record<string, unknown> } | { ok: false; error: string } {
  if (raw.status === "ambiguous") {
    const reason = typeof raw.reason === "string" ? raw.reason.trim() : "";
    if (!ALLOWED_AMBIGUITY_REASONS.has(reason)) {
      return { ok: false, error: "Invalid ambiguity reason from model." };
    }
    const message = typeof raw.message === "string" && raw.message.trim().length > 0
      ? raw.message.trim()
      : "When should I remind you?";
    const options = Array.isArray(raw.options)
      ? raw.options.filter((o): o is string => typeof o === "string" && o.trim().length > 0)
      : [];

    const title = typeof raw.title === "string" ? raw.title.trim().slice(0, 140) : "";
    const date = typeof raw.date === "string" && isValidIsoDate(raw.date) ? raw.date : null;

    return {
      ok: true,
      data: {
        status: "ambiguous",
        reason,
        message,
        options,
        title,
        date,
        timezone: requestedTimezone,
        transcript: originalText,
      },
    };
  }

  const title = typeof raw.title === "string" ? raw.title.trim().slice(0, 140) : "";
  if (!title) {
    return { ok: false, error: "Missing required reminder title." };
  }

  const description = typeof raw.description === "string" && raw.description.trim().length > 0
    ? raw.description.trim().slice(0, 1000)
    : title;

  const date = raw.date === null || raw.date === undefined || raw.date === ""
    ? null
    : typeof raw.date === "string" && isValidIsoDate(raw.date)
      ? raw.date
      : undefined;
  if (date === undefined) {
    return { ok: false, error: "Invalid date format; expected YYYY-MM-DD." };
  }

  const time = raw.time === null || raw.time === undefined || raw.time === ""
    ? null
    : typeof raw.time === "string" && isValidTime24(raw.time)
      ? raw.time
      : undefined;
  if (time === undefined) {
    return { ok: false, error: "Invalid time format; expected HH:mm." };
  }

  const tz = typeof raw.timezone === "string" && isValidTimeZone(raw.timezone)
    ? raw.timezone
    : requestedTimezone;

  const priority = typeof raw.priority === "string" ? raw.priority.toLowerCase().trim() : "medium";
  if (!ALLOWED_PRIORITIES.has(priority)) {
    return { ok: false, error: "Invalid priority value." };
  }

  const recType = typeof raw.recurrence?.type === "string"
    ? raw.recurrence.type.toLowerCase().trim()
    : "none";
  if (!ALLOWED_RECURRENCES.has(recType)) {
    return { ok: false, error: "Invalid recurrence type." };
  }

  const intervalDays = typeof raw.recurrence?.intervalDays === "number" &&
      Number.isInteger(raw.recurrence.intervalDays) &&
      raw.recurrence.intervalDays >= 1
    ? raw.recurrence.intervalDays
    : 1;

  return {
    ok: true,
    data: {
      title,
      description,
      date,
      time,
      timezone: tz,
      priority,
      recurrence: {
        type: recType,
        intervalDays,
      },
      transcript: originalText,
      confidence: {
        overall: clampConfidence(raw.confidence?.overall, 0.9),
        date: clampConfidence(raw.confidence?.date, date ? 0.95 : 0.3),
        time: clampConfidence(raw.confidence?.time, time ? 0.95 : 0.3),
        priority: clampConfidence(raw.confidence?.priority, 0.9),
        title: clampConfidence(raw.confidence?.title, 0.95),
      },
    },
  };
}

const GEMINI_RESPONSE_SCHEMA = {
  type: "OBJECT",
  properties: {
    status: { type: "STRING", enum: ["ok", "ambiguous"] },
    reason: { type: "STRING", enum: ["AmbiguousAmPm", "MissingTime", "MissingSchedule"] },
    message: { type: "STRING" },
    options: { type: "ARRAY", items: { type: "STRING" } },
    title: { type: "STRING" },
    description: { type: "STRING" },
    date: { type: "STRING", nullable: true },
    time: { type: "STRING", nullable: true },
    timezone: { type: "STRING" },
    priority: { type: "STRING", enum: ["low", "medium", "high", "urgent"] },
    recurrence: {
      type: "OBJECT",
      properties: {
        type: { type: "STRING", enum: ["none", "daily", "weekdays", "weekly", "monthly", "custom"] },
        intervalDays: { type: "INTEGER" },
      },
      required: ["type"],
    },
    confidence: {
      type: "OBJECT",
      properties: {
        overall: { type: "NUMBER" },
        date: { type: "NUMBER" },
        time: { type: "NUMBER" },
        priority: { type: "NUMBER" },
        title: { type: "NUMBER" },
      },
    },
  },
  required: ["status", "title", "priority", "recurrence", "timezone"],
};

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: CORS_HEADERS });
  }

  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed. Use POST." }, 405);
  }

  const contentType = req.headers.get("content-type") ?? "";
  if (!contentType.toLowerCase().includes("application/json")) {
    return jsonResponse({ error: "Content-Type must be application/json." }, 415);
  }

  const geminiApiKey = Deno.env.get("GEMINI_API_KEY")?.trim();
  if (!geminiApiKey) {
    return jsonResponse({ error: "Server parser is not configured." }, 503);
  }

  let body: ParseRequestBody;
  try {
    body = await req.json();
  } catch {
    return jsonResponse({ error: "Malformed JSON request body." }, 400);
  }

  const text = typeof body.text === "string" ? body.text.trim() : "";
  const timezone = typeof body.timezone === "string" ? body.timezone.trim() : "";
  const currentDateTime = typeof body.currentDateTime === "string" ? body.currentDateTime.trim() : "";

  if (!text) {
    return jsonResponse({ error: "Field 'text' is required." }, 400);
  }
  if (!timezone || !isValidTimeZone(timezone)) {
    return jsonResponse({ error: "Field 'timezone' must be a valid IANA timezone." }, 400);
  }
  if (!currentDateTime || Number.isNaN(Date.parse(currentDateTime))) {
    return jsonResponse({ error: "Field 'currentDateTime' must be a valid ISO-8601 timestamp." }, 400);
  }

  const systemPrompt = [
    "You are Smrithi's reminder extraction engine.",
    "Extract a structured reminder from the user's natural language input.",
    `Reference currentDateTime: ${currentDateTime}`,
    `User timezone: ${timezone}`,
    "Rules:",
    "1. ALWAYS resolve relative dates/times (tomorrow, tonight, next Friday, in 30 minutes, next week, Monday at 8, tomorrow morning) strictly against the supplied currentDateTime and timezone. Never use UTC or server time.",
    "2. Generate a concise action-oriented title (never generic words like 'Reminder' or 'Task').",
    "3. Output date as YYYY-MM-DD and time as 24-hour HH:mm.",
    "4. If the time is genuinely ambiguous between AM and PM (e.g. 'call John at 8' without AM/PM, morning/evening, or tonight), return status='ambiguous', reason='AmbiguousAmPm', message='Did you mean 8 AM or 8 PM?', options=['08:00','20:00'], and the extracted title.",
    "5. If a date is given without a time (e.g. 'Remind me Friday'), return status='ambiguous', reason='MissingTime', date='YYYY-MM-DD', message='When should I remind you?', and the extracted title.",
    "6. If neither date nor time is present (e.g. 'Remember to buy milk'), return status='ambiguous', reason='MissingSchedule', message='When should I remind you?', and the extracted title.",
    "7. Otherwise return status='ok' with all fields populated.",
  ].join("\n");

  const geminiModel = Deno.env.get("GEMINI_MODEL")?.trim() || "gemini-2.5-flash";
  const geminiEndpoint =
    `https://generativelanguage.googleapis.com/v1beta/models/${geminiModel}:generateContent?key=${encodeURIComponent(geminiApiKey)}`;

  let geminiRes: Response;
  try {
    geminiRes = await fetch(geminiEndpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        systemInstruction: { parts: [{ text: systemPrompt }] },
        contents: [{ role: "user", parts: [{ text }] }],
        generationConfig: {
          temperature: 0.1,
          responseMimeType: "application/json",
          responseSchema: GEMINI_RESPONSE_SCHEMA,
        },
      }),
    });
  } catch {
    return jsonResponse({ error: "Upstream AI service unreachable." }, 502);
  }

  if (!geminiRes.ok) {
    return jsonResponse({ error: "Upstream AI service returned an error.", status: geminiRes.status }, 502);
  }

  let parsedGemini: GeminiReminderResponse;
  try {
    const payload = await geminiRes.json();
    const rawText = payload?.candidates?.[0]?.content?.parts?.[0]?.text;
    if (typeof rawText !== "string" || !rawText.trim()) {
      return jsonResponse({ error: "Empty response from AI model." }, 502);
    }
    parsedGemini = JSON.parse(rawText) as GeminiReminderResponse;
  } catch {
    return jsonResponse({ error: "Malformed JSON returned by AI model." }, 502);
  }

  const validated = validateGeminiOutput(parsedGemini, timezone, text);
  if (!validated.ok) {
    return jsonResponse({ error: validated.error }, 422);
  }

  // Deterministic override: when the user spoke a relative duration ("in a minute",
  // "after 45 minutes"), compute the target time locally instead of trusting the
  // model's unit scaling (guards against "1 minute" becoming "1 hour").
  const referenceNow = new Date(currentDateTime);
  if (validated.data.status === "ok") {
    const duration = resolveRelativeDuration(text, referenceNow);
    if (duration) {
      validated.data.date = duration.date;
      validated.data.time = duration.time;
      validated.data.confidence = {
        ...(validated.data.confidence as Record<string, unknown>),
        date: 0.99,
        time: 0.99,
      };
    }
  }

  return jsonResponse(validated.data, 200);
});
