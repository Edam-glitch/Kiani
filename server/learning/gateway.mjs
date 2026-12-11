// Provider-independent request boundary. Not a deployed service.
const JSON_TASKS = new Set(["diagnostic_question","profile_analysis","topic_organizer","adaptive_lesson","open_answer","adaptive_minigame","profile_evolution"]);
const TEXT_TASKS = new Set(["pet_dialogue","tutor_chat"]);
const MAX_REQUEST = 96000;
const MAX_RESPONSE = 256000;
const text = (value, max) => typeof value === "string" && value.trim().length > 0 && Buffer.byteLength(value, "utf8") <= max;
const object = v => v !== null && typeof v === "object" && !Array.isArray(v);
const only = (v, keys) => Object.keys(v).every(k => keys.includes(k));
const failure = status => ({status, body:{error:"learning_service_unavailable"}});
export function parseLearningRequest(raw) {
  if (typeof raw !== "string" || Buffer.byteLength(raw, "utf8") > MAX_REQUEST) return null;
  let v;
  try { v = JSON.parse(raw); } catch { return null; }
  if (!object(v) || v.version !== 1 || (!JSON_TASKS.has(v.task) && !TEXT_TASKS.has(v.task))) return null;
  if (v.format !== (JSON_TASKS.has(v.task) ? "json" : "text")) return null;
  if (v.task === "tutor_chat") {
    if (!only(v, ["version","task","format","system","history","question"]) ||
        !text(v.system, 32000) || !text(v.question, 12000) ||
        !Array.isArray(v.history) || v.history.length > 8 ||
        !v.history.every(m => object(m) && only(m, ["role","text"]) &&
          ["user","assistant"].includes(m.role) && text(m.text, 12000))) return null;
  } else if (!only(v, ["version","task","format","prompt"]) || !text(v.prompt, MAX_REQUEST)) return null;
  return v;
}

// Production adapters must independently verify tokens, consent, moderation, schemas and rate limits.
// Missing adapters or failures never return generated text. No logging of prompts or tokens.
export function createLearningHandler(adapters = {}) {
  const required = ["verifyIdentity","verifyApp","authorizeAudience","allowRequest","sanitizeInput","generate","validateOutput"];
  if (!required.every(k => typeof adapters[k] === "function")) return async () => failure(503);
  return async ({authorization, appCheck, raw} = {}) => {
    if (typeof authorization !== "string" || !/^Bearer [^\s]+$/.test(authorization) || !text(appCheck, 8192) || authorization.length > 8192) return failure(401);
    const request = parseLearningRequest(raw);
    if (!request) return failure(400);
    try {
      const identity = await adapters.verifyIdentity(authorization.slice(7));
      const app = await adapters.verifyApp(appCheck);
      if (!identity || !text(identity.uid, 256) || !app) return failure(401);
      if (await adapters.authorizeAudience(identity, app) !== true) return failure(403);
      if (await adapters.allowRequest(identity.uid) !== true) return failure(429);
      const sanitized = await adapters.sanitizeInput(request);
      if (!sanitized || sanitized.task !== request.task || sanitized.format !== request.format ||
          !parseLearningRequest(JSON.stringify(sanitized))) return failure(400);
      const output = await adapters.generate(sanitized);
      if (!text(output, MAX_RESPONSE)) return failure(502);
      if (request.format === "json") {
        try { if (!object(JSON.parse(output))) return failure(502); } catch { return failure(502); }
      }
      if (await adapters.validateOutput(request.task, output) !== true) return failure(502);
      const body = {version:1,text:output};
      if (Buffer.byteLength(JSON.stringify(body),"utf8") > MAX_RESPONSE) return failure(502);
      return {status:200,body};
    } catch { return failure(503); }
  };
}
