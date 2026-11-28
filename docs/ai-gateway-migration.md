# AI migration: first-party Kiani gateway

Status: Android transport integrated behind an explicit build configuration; no gateway deployed, no model weights downloaded, no provider account purchased. The application disables remote AI when no endpoint is configured. Legacy Gemini requires an explicit KIANI_PRIVATE_LEGACY_AI=true debug build for private adult-owner testing; release builds cannot enable that flag. Not authorized for public/minor release.

## Proposed runtime

Qwen3-4B-Instruct-2507 (Apache-2.0) via llama.cpp (MIT), evaluated first with synthetic Colombian Spanish educational cases. The model server must bind privately, not be exposed directly to Android or the internet. A separately deployed first-party HTTPS gateway owns inference and security.

## API v1
- POST /v1/learning/generate; JSON UTF-8 <= 96,000 bytes. HTTPS only, no redirects.
- Authorization: Bearer Firebase ID token. X-Firebase-AppCheck: verified App Check token. Verify on server using Firebase Admin with correct audience/project and expiry. Never trust claims supplied by client. Revoke/deny abusive or unauthorized users. No API keys in APK.
- Request: version=1; task in diagnostic_question, profile_analysis, topic_organizer, adaptive_lesson, open_answer, adaptive_minigame, profile_evolution, pet_dialogue; format=json or text; prompt (untrusted data). Tutor: task=tutor_chat, format=text, system, history (at most 8 role/text entries), question. Server must treat client system/prompt as untrusted, impose its own policies, limit requests and output tokens, and validate task schema.
- Response: {"version":1,"text":"..."} with complete validated and moderated text; structured output text is valid JSON. No stream before moderation. Error status 401/403/429/5xx, no private data in error. No silent fallback to Gemini.
- Server must enforce intended age/audience and verified consent as applicable, privacy minimization and redaction, input/output safety, output factuality benchmarks and human escalation; no personal prompts in logs, no grade or currency write permissions. Do not treat app token as proof of age or parental consent.
- Android uses existing validation and curriculum contracts. Existing Gemini-specific prompt format remains and must be evaluated against Qwen; not all inputs are guaranteed safe or schemas valid. Connection uses bounded response size and timeouts; full response is emitted for tutor, not genuine live streaming.

## Activation and acceptance
1. Select lawful hosting with capacity for model (cost, data residency, security); confirm model/engine and all deployment licenses. No hosting selected or paid for yet.
2. Implement server gateway, auth, policy, age/consent, schema validation, moderation, rate limiting and monitoring. Test with synthetic content only before handling students. Run Spanish quality benchmark for each of nine operations, time to response, load and failure handling.
3. Build with environment KIANI_AI_GATEWAY_URL=https://<approved-host>/v1/learning/generate. This is a public endpoint, not a secret. GitHub Actions still builds with empty URL unless explicitly configured. Server unavailable must result in clear error rather than reversion to Gemini. The default is now unavailable remote AI, not legacy testing; local content is independent.
4. Validate signed APK, user isolation, retention/deletion, no direct model keys, no unauthorized audience, and legal review. Only then remove Gemini fallback implementation and Firebase AI SDK if no longer needed. Auth and Firestore independent.
