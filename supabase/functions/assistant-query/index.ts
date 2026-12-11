// Supabase Edge Function: assistant-query
// Answers questions about the user's Smrithi data (reminders, notes) by calling Gemini
// server-side with GEMINI_API_KEY. The app passes its real data as context; nothing is stored.

const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

interface AssistantRequestBody {
  question?: unknown;
  timezone?: unknown;
  currentDateTime?: unknown;
  context?: unknown;
}

interface GeminiAssistantResponse {
  answer?: string;
  suggestion?: string | null;
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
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

const GEMINI_RESPONSE_SCHEMA = {
  type: "OBJECT",
  properties: {
    answer: { type: "STRING" },
    suggestion: { type: "STRING", nullable: true },
  },
  required: ["answer"],
} as const;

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
    return jsonResponse({ error: "Assistant service is not configured." }, 503);
  }

  let body: AssistantRequestBody;
  try {
    body = await req.json();
  } catch {
    return jsonResponse({ error: "Malformed JSON request body." }, 400);
  }

  const question = typeof body.question === "string" ? body.question.trim() : "";
  const timezone = typeof body.timezone === "string" ? body.timezone.trim() : "";
  const currentDateTime = typeof body.currentDateTime === "string" ? body.currentDateTime.trim() : "";
  const context = typeof body.context === "string" ? body.context.trim().slice(0, 24_000) : "";

  if (!question) {
    return jsonResponse({ error: "Field 'question' is required." }, 400);
  }
  if (!timezone || !isValidTimeZone(timezone)) {
    return jsonResponse({ error: "Field 'timezone' must be a valid IANA timezone." }, 400);
  }
  if (!currentDateTime || Number.isNaN(Date.parse(currentDateTime))) {
    return jsonResponse({ error: "Field 'currentDateTime' must be a valid ISO-8601 timestamp." }, 400);
  }

  const systemPrompt = [
    "You are Smrithi's personal memory assistant.",
    "You answer questions strictly using the user's REAL reminders and notes provided in the context block.",
    "Never invent reminders, notes, or commitments that are not in the context.",
    "If the context does not contain the answer, say so honestly.",
    `Reference current time: ${currentDateTime} (${timezone}). Use it to interpret 'today', 'tomorrow', 'overdue', etc.`,
    "Ground every claim in the provided data. Be concise and helpful.",
    "Optionally suggest one useful follow-up action in 'suggestion' (e.g. a reminder the user might create), or null.",
    "The 'context' block provided by the app lists the user's reminders and notes, one per line.",
  ].join("\n");

  const userContent = `Context (my real Smrithi data):\n${context || "(no data available)"}\n\nQuestion: ${question}`;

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
        contents: [{ role: "user", parts: [{ text: userContent }] }],
        generationConfig: {
          temperature: 0.3,
          responseMimeType: "application/json",
          responseSchema: GEMINI_RESPONSE_SCHEMA,
        },
      }),
    });
  } catch {
    return jsonResponse({ error: "Upstream AI service unreachable." }, 502);
  }

  if (!geminiRes.ok) {
    return jsonResponse({ error: "Upstream AI service returned an error." }, 502);
  }

  try {
    const payload = await geminiRes.json();
    const rawText = payload?.candidates?.[0]?.content?.parts?.[0]?.text;
    if (typeof rawText !== "string" || !rawText.trim()) {
      return jsonResponse({ error: "Empty response from AI model." }, 502);
    }
    const parsed = JSON.parse(rawText) as GeminiAssistantResponse;
    const answer = typeof parsed.answer === "string" ? parsed.answer.trim() : "";
    if (!answer) {
      return jsonResponse({ error: "AI model returned no answer." }, 502);
    }
    const suggestion =
      typeof parsed.suggestion === "string" && parsed.suggestion.trim().length > 0
        ? parsed.suggestion.trim().slice(0, 200)
        : null;
    return jsonResponse({ answer, suggestion, timezone }, 200);
  } catch {
    return jsonResponse({ error: "Malformed JSON returned by AI model." }, 502);
  }
});
