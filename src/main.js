// Smrithi preview: mirrors the Android app's Home dashboard and Assistant screens.
// The assistant here calls the same deployed Supabase edge function the Android app uses,
// so it answers from real reminders/notes sent by the app — this preview uses sample data.

const key = {
  primary: "#8b5cf6",
  secondary: "#3b82f6",
  accent: "#22d3ee",
  danger: "#ec4899",
  warning: "#fbbf24",
  borderSubtle: "rgba(139,92,246,0.25)",
  textPrimary: "#f5f7ff",
  textSecondary: "#8a93b8",
  muted: "#8a93b8",
  surface: "#0f1530",
  elevated: "#151c3d",
};

const icons = {
  home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 10.5 12 3l9 7.5V21H3z"/></svg>',
  list: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/></svg>',
  mic: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="2" width="6" height="12" rx="3"/><path d="M5 10a7 7 0 0 0 14 0M12 19v3"/></svg>',
  calendar: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/></svg>',
  settings: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h0a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h0a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v0a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>',
  search: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35"/></svg>',
  sparkles: '<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2l1.9 5.7L19.6 9.6 13.9 11.5 12 17.2 10.1 11.5 4.4 9.6 10.1 7.7zM19 15l.9 2.6 2.6.9-2.6.9L19 22l-.9-2.6-2.6-.9 2.6-.9z"/></svg>',
  send: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="m22 2-7 20-4-9-9-4z"/></svg>',
  back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 12H5M12 19l-7-7 7-7"/></svg>',
  bulb: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 18h6M10 22h4M12 2a7 7 0 0 0-4 12.7c.6.5 1 1.4 1 2.3h6c0-.9.4-1.8 1-2.3A7 7 0 0 0 12 2z"/></svg>',
  chat: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>',
};

// ---------- Sample data (mirrors Room schema in the Android app) ----------
const now = Date.now();
const HOUR = 3_600_000;
let tasks = [
  { id: "t1", title: "Call the bank about the card", when: now - 2 * HOUR, priority: "high", done: false },
  { id: "t2", title: "Renew gym membership", when: now + 3 * HOUR, priority: "medium", done: false },
  { id: "t3", title: "Pick up groceries", when: now + 26 * HOUR, priority: "low", done: false },
  { id: "t4", title: "Morning medication", when: now - 60 * HOUR, priority: "urgent", done: false },
];
const notes = [
  { id: "n1", title: "Book recommendation", content: "Priya recommended 'Thinking, Fast and Slow' — borrow from library." },
  { id: "n2", title: "Apartment measurements", content: "Living room wall is 4.2m; sofa must be under 2.4m wide." },
  { id: "n3", title: "Trip idea", content: "Coorg in March — check homestay availability near Madikeri." },
];

// ---------- Edge function endpoint (same one the Android app calls) ----------
const SUPABASE_URL = import.meta.env.VITE_SUPABASE_URL;
const SUPABASE_ANON_KEY = import.meta.env.VITE_SUPABASE_ANON_KEY;

async function askAssistant(question) {
  const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  const res = await fetch(`${SUPABASE_URL}/functions/v1/assistant-query`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      apikey: SUPABASE_ANON_KEY,
      Authorization: `Bearer ${SUPABASE_ANON_KEY}`,
    },
    body: JSON.stringify({
      question,
      context: buildContext(),
      currentDateTime: new Date().toISOString(),
      timezone: zone,
    }),
  });
  if (!res.ok) throw new Error(`Assistant request failed (${res.status})`);
  const body = await res.json();
  if (body.error) throw new Error(body.error);
  return body;
}

function buildContext() {
  const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  const fmt = new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric", hour: "numeric", minute: "2-digit", timeZone: zone });
  const today = new Date().toDateString();
  const taskLines = tasks
    .filter((t) => !t.done)
    .map((t) => {
      const d = new Date(t.when);
      const bucket = t.when < now ? "OVERDUE" : d.toDateString() === today ? "TODAY" : "UPCOMING";
      return `- [${bucket}] ${t.title} — ${fmt.format(d)}, priority ${t.priority}`;
    });
  const noteLines = notes.map((n) => `- ${n.title}: ${n.content}`);
  return `REMINDERS (${taskLines.length} active):\n${taskLines.join("\n") || "(none)"}\n\nNOTES (${notes.length} total):\n${noteLines.join("\n") || "(none)"}`;
}

// ---------- App state & rendering ----------
const screen = document.getElementById("screen");
const bottomNav = document.getElementById("bottomNav");
let currentTab = "home";
let turns = [];
let loading = false;
let error = null;

const navTabs = [
  { id: "home", label: "Home", icon: icons.home },
  { id: "tasks", label: "Tasks", icon: icons.list },
  { id: "capture", label: "Capture", icon: icons.mic },
  { id: "calendar", label: "Calendar", icon: icons.calendar },
  { id: "settings", label: "Settings", icon: icons.settings },
];

function renderNav() {
  bottomNav.innerHTML = navTabs
    .map(
      (t) => `
    <button class="nav-item ${currentTab === t.id ? "active" : ""}" data-tab="${t.id}">
      ${t.icon}<span>${t.label}</span>
    </button>`
    )
    .join("");
  bottomNav.querySelectorAll("[data-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      currentTab = btn.dataset.tab;
      renderNav();
      render();
    });
  });
}

function fmtTime(ms) {
  return new Date(ms).toLocaleString("en-US", { weekday: "short", hour: "numeric", minute: "2-digit" });
}

function priorityStyle(p) {
  const colors = { low: key.muted, medium: key.secondary, high: key.warning, urgent: key.danger };
  const c = colors[p] || key.muted;
  return `color:${c};background:${c}22`;
}

function renderHome() {
  const pending = tasks.filter((t) => !t.done);
  const total = tasks.length;
  const completed = total - pending.length;
  const pct = total ? Math.round((completed / total) * 100) : 0;
  const overdue = pending.filter((t) => t.when < now);
  const today = pending.filter((t) => t.when >= now).slice(0, 3);
  const upNext = pending.find((t) => t.when >= now) || overdue[0];

  const taskRow = (t, isOverdue) => `
    <div class="task-row ${t.done ? "done" : ""}">
      <div class="task-main">
        <div class="task-title">${t.title}</div>
        <div class="task-time ${isOverdue && !t.done ? "overdue" : ""}">${isOverdue && !t.done ? "Overdue — " : ""}${fmtTime(t.when)}</div>
      </div>
      <span class="badge" style="${priorityStyle(t.priority)}">${t.priority}</span>
      <button class="check" data-done="${t.id}" title="Complete">✓</button>
    </div>`;

  screen.innerHTML = `
    <div class="topbar">
      <span class="wordmark">SMRITHI</span>
      <div class="topbar-right">
        <span class="date-pill">${new Date().toLocaleDateString("en-US", { weekday: "long", month: "long", day: "numeric" })}</span>
        <button class="icon-btn" id="openAssistant" title="Ask your assistant" style="color:${key.primary}">${icons.sparkles}</button>
        <button class="icon-btn" title="Search" style="color:${key.textSecondary}">${icons.search}</button>
      </div>
    </div>
    <div class="greeting">Good ${new Date().getHours() < 12 ? "morning" : new Date().getHours() < 18 ? "afternoon" : "evening"}<span>.</span></div>

    <div class="card summary">
      <div class="ring" style="--progress:${pct}">${pct}%</div>
      <div>
        <div class="summary-title">Today's progress</div>
        <div class="summary-sub">${completed} of ${total} completed</div>
      </div>
    </div>

    <div class="hero">
      <div class="mic" style="color:${key.voice}">${icons.mic}</div>
      <div class="hero-title">What do you want to remember?</div>
      <div class="pills">
        <button class="pill">Voice</button>
        <button class="pill">Type</button>
        <button class="pill">Note</button>
      </div>
    </div>

    ${upNext ? `<div class="section-header">UP NEXT</div>
    <div class="card">
      <div class="task-title">${upNext.title}</div>
      <div class="task-time">${fmtTime(upNext.when)}</div>
    </div>` : ""}

    ${overdue.length ? `<div class="section-header">OVERDUE <span class="link">View all</span></div>` : ""}
    ${overdue.map((t) => taskRow(t, true)).join("")}

    ${today.length ? `<div class="section-header">TODAY <span class="link">View all</span></div>` : ""}
    ${today.map((t) => taskRow(t, false)).join("")}

    <div class="section-header">RECENT MEMORIES</div>
    <div class="card">
      ${notes.slice(0, 2).map((n) => `<div style="padding:6px 0"><div class="task-title">${n.title}</div><div class="task-time">${n.content.slice(0, 60)}…</div></div>`).join("")}
    </div>

    ${tasks.every((t) => t.done) ? `<div class="empty"><strong>Your mind is clear</strong>Tap Voice or Task above to store something in Smrithi.</div>` : ""}
  `;

  document.getElementById("openAssistant").addEventListener("click", () => {
    currentTab = "assistant";
    renderNav();
    render();
  });
  screen.querySelectorAll("[data-done]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const t = tasks.find((x) => x.id === btn.dataset.done);
      if (t) t.done = !t.done;
      render();
    });
  });
}

function renderAssistant() {
  const empty = turns.length === 0 && !loading;
  screen.innerHTML = `
    <div class="assistant-header">
      <button class="icon-btn" id="assistantBack" style="color:${key.textPrimary}">${icons.back}</button>
      <div style="flex:1">
        <div class="assistant-title">Assistant</div>
        <div class="assistant-sub">Grounded in your reminders &amp; notes</div>
      </div>
      <span style="color:${key.primary};display:grid;place-items:center;width:22px">${icons.sparkles}</span>
    </div>
    <div class="chat" id="chat">
      ${empty ? `
        <div class="chat-empty">
          <div class="orb" style="color:${key.primary}">${icons.chat}</div>
          <h3>Ask Smrithi anything about your day</h3>
          <p>Answers come from your real reminders and notes — never invented.</p>
          <div class="chip-col">
            ${["What's due today?", "What's overdue?", "Summarize my recent notes"].map((s) => `<button class="chip" data-suggest="${s}">${s}</button>`).join("")}
          </div>
        </div>` : ""}
      ${turns.map((t) => `
        <div class="bubble-q">${escapeHtml(t.question)}</div>
        <div class="bubble-a">
          <div class="brand">SMRITHI</div>
          ${escapeHtml(t.answer)}
          ${t.suggestion ? `<button class="suggestion-chip" data-suggest="${escapeHtml(t.suggestion)}">${icons.bulb} ${escapeHtml(t.suggestion)}</button>` : ""}
        </div>`).join("")}
      ${loading ? `<div class="thinking"><span></span><span></span><span></span></div>` : ""}
    </div>
    ${error ? `<div class="chat-error">${escapeHtml(error)}</div>` : ""}
    <div class="chat-input">
      <input id="chatInput" type="text" placeholder="Ask about your memories..." value="${escapeHtml(draft)}" />
      <button class="send-btn" id="sendBtn" ${loading ? "disabled" : ""} style="background:${key.primary}">${icons.send}</button>
    </div>
  `;

  document.getElementById("assistantBack").addEventListener("click", () => {
    currentTab = "home";
    renderNav();
    render();
  });

  const input = document.getElementById("chatInput");
  input.addEventListener("input", (e) => { draft = e.target.value; });
  input.addEventListener("keydown", (e) => { if (e.key === "Enter") send(); });
  document.getElementById("sendBtn").addEventListener("click", send);
  screen.querySelectorAll("[data-suggest]").forEach((chip) => {
    chip.addEventListener("click", () => { draft = chip.dataset.suggest; send(); });
  });
  if (!empty) {
    const chat = document.getElementById("chat");
    chat.scrollTop = chat.scrollHeight;
  }
}

let draft = "";
let turnId = 0;

async function send() {
  const q = draft.trim();
  if (!q || loading) return;
  draft = "";
  error = null;
  loading = true;
  render();
  try {
    const body = await askAssistant(q);
    turns.push({ id: ++turnId, question: q, answer: body.answer, suggestion: body.suggestion });
  } catch (e) {
    error = e instanceof Error ? e.message : "Something went wrong. Please try again.";
  } finally {
    loading = false;
    render();
  }
}

function escapeHtml(s) {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}

function render() {
  if (currentTab === "assistant") renderAssistant();
  else renderHome();
}

renderNav();
render();
