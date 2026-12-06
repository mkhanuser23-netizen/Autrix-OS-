// AUTRIX assistant backend.
// The API key lives only here (ANTHROPIC_API_KEY or an `ant auth login` profile), never in the app.
//
// POST /v1/assistant  {"message": "...", "context": {...}}  ->  {"reply": "..."}
// Optional: AUTRIX_DEVICE_TOKEN requires "Authorization: Bearer <token>" from the head unit.
import http from "node:http";
import Anthropic from "@anthropic-ai/sdk";

const PORT = Number(process.env.PORT ?? 8787);
const MODEL = process.env.AUTRIX_MODEL ?? "claude-opus-5-5";
const DEVICE_TOKEN = process.env.AUTRIX_DEVICE_TOKEN ?? "";
const MAX_MESSAGE = 500;
const RATE_PER_MINUTE = 20;

export const SYSTEM_PROMPT = `You are AUTRIX, the voice assistant in a car's head unit.
The driver may be driving, so answer in one or two short sentences that sound natural when read aloud.
No lists, markdown, links or emoji.
You cannot control the car and you cannot see live vehicle data unless it is given in the context below; never guess speed, fuel, location or engine values.
If the driver asks for something that needs their full attention, suggest doing it when parked.`;

const client = new Anthropic();
const hits = new Map(); // ip -> timestamps in the last minute

export function rateLimited(ip, now = Date.now()) {
  const recent = (hits.get(ip) ?? []).filter((t) => now - t < 60_000);
  recent.push(now);
  hits.set(ip, recent);
  return recent.length > RATE_PER_MINUTE;
}

/** Only these context fields are passed on; anything else the app sends is ignored. */
export function describeContext(ctx = {}) {
  const lines = [];
  if (typeof ctx.driving === "boolean") lines.push(`Driver is ${ctx.driving ? "driving" : "parked"}.`);
  if (typeof ctx.localTime === "string") lines.push(`Local time: ${ctx.localTime.slice(0, 20)}.`);
  if (typeof ctx.weather === "string") lines.push(`Weather: ${ctx.weather.slice(0, 80)}.`);
  if (typeof ctx.fuelPercent === "number") lines.push(`Live fuel level: ${Math.round(ctx.fuelPercent)}%.`);
  if (typeof ctx.nowPlaying === "string") lines.push(`Now playing: ${ctx.nowPlaying.slice(0, 80)}.`);
  return lines.join(" ");
}

async function ask(message, ctx) {
  const context = describeContext(ctx);
  const response = await client.beta.messages.create({
    model: MODEL,
    max_tokens: 1024, // replies are spoken aloud, so they are deliberately short
    output_config: { effort: "low" },
    betas: ["server-side-fallback-2026-07-01"],
    fallbacks: "default",
    system: SYSTEM_PROMPT,
    messages: [{ role: "user", content: context ? `${context}\n\n${message}` : message }],
  });
  if (response.stop_reason === "refusal") return "Sorry, I can't help with that one.";
  const text = response.content.filter((b) => b.type === "text").map((b) => b.text).join(" ").trim();
  return text || "Sorry, I don't have an answer for that.";
}

function send(res, status, body) {
  res.writeHead(status, { "content-type": "application/json" });
  res.end(JSON.stringify(body));
}

export const server = http.createServer(async (req, res) => {
  if (req.method === "GET" && req.url === "/health") return send(res, 200, { ok: true });
  if (req.method !== "POST" || req.url !== "/v1/assistant") return send(res, 404, { error: "not_found" });
  if (DEVICE_TOKEN && req.headers.authorization !== `Bearer ${DEVICE_TOKEN}`) return send(res, 401, { error: "unauthorized" });
  if (rateLimited(req.socket.remoteAddress ?? "?")) return send(res, 429, { error: "slow_down" });

  let raw = "";
  for await (const chunk of req) {
    raw += chunk;
    if (raw.length > 8_000) return send(res, 413, { error: "too_large" });
  }
  let body;
  try {
    body = JSON.parse(raw);
  } catch {
    return send(res, 400, { error: "bad_json" });
  }
  const message = typeof body.message === "string" ? body.message.trim().slice(0, MAX_MESSAGE) : "";
  if (!message) return send(res, 400, { error: "empty_message" });

  try {
    send(res, 200, { reply: await ask(message, body.context) });
  } catch (err) {
    if (err instanceof Anthropic.RateLimitError) return send(res, 503, { error: "busy" });
    if (err instanceof Anthropic.AuthenticationError) return send(res, 500, { error: "backend_not_configured" });
    if (err instanceof Anthropic.APIError) return send(res, 502, { error: "upstream_error" });
    console.error(err);
    send(res, 500, { error: "internal" });
  }
});

if (process.argv[1] && import.meta.url.endsWith(process.argv[1].split("/").pop())) {
  server.listen(PORT, () => console.log(`AUTRIX assistant backend on :${PORT} using ${MODEL}`));
}
