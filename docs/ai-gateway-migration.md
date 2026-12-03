# AI migration: first-party Kiani gateway

Status: The Android transport uses an explicit build configuration. The APK contains no model weights. The gateway awaits deployment approval. The current private testing build still uses Gemini if the environment variable is absent. Not authorized for public/minor release.

## Proposed runtime

Qwen3-4B-Instruct-2507 (Apache-2.0) via llama.cpp (MIT), evaluated first with synthetic Colombian Spanish educational cases. The model server must bind privately, not be exposed directly to Android or the internet. A separately deployed first-party HTTPS gateway owns inference and security.

## API v1

- The Android client permits remote requests only for the active Google account, an adult registration and the Firebase custom claim `kiani_adult_ai_qa: true`. A declared age alone provides no authorization. The gateway must independently verify eligibility and consent. Neither registration nor Android grants the claim. Local lessons remain available independently of the gateway.
- POST /v1/learning/generate; JSON UTF-8 <= 96,000 bytes. HTTPS only, no redirects.
- Authorization: Bearer Firebase ID token. X-Firebase-AppCheck: verified App Check token. Verify on server using Firebase Admin with correct audience/project and expiry. Never trust claims supplied by client. Revoke/deny abusive or unauthorized users. No API keys in APK.
- Request fields are `version: 1`, `task`, `format: "json"`, and `prompt`. The allowed tasks are `diagnostic_question`, `profile_analysis`, `topic_organizer`, `adaptive_lesson`, `open_answer`, `adaptive_minigame`, and `profile_evolution`. The server must treat prompts as untrusted, impose its own policies, limit requests and output tokens, and validate each task schema.
- Response: {"version":1,"text":"..."} with complete validated and moderated text; structured output text is valid JSON. No stream before moderation. Error status 401/403/429/5xx, no private data in error. No silent fallback to Gemini.
- Server must enforce intended age/audience and verified consent as applicable, privacy minimization and redaction, input/output safety, output factuality benchmarks and human escalation; no personal prompts in logs, no grade or currency write permissions. Do not treat app token as proof of age or parental consent.
- Android uses existing validation and curriculum contracts. Evaluate the existing Gemini-specific prompt format against any candidate model, including its schema compliance and response safety. Connections use bounded response sizes and timeouts.

## Activation and acceptance
1. Select lawful hosting with capacity for model (cost, data residency, security); confirm model/engine and all deployment licenses. No hosting selected or paid for yet.
2. Implement server gateway, auth, policy, age/consent, schema validation, moderation, rate limiting and monitoring. Test with synthetic content only before handling students. Run a Spanish quality benchmark for each of the seven operations and measure latency, load and failure handling.
3. Build with environment KIANI_AI_GATEWAY_URL=https://<approved-host>/v1/learning/generate. This is a public endpoint, not a secret. GitHub Actions still builds with empty URL unless explicitly configured. Server unavailable must result in clear error rather than reversion to Gemini. Current default remains private legacy testing.
4. Validate signed APK, user isolation, retention/deletion, no direct model keys, no unauthorized audience, and legal review. Only then remove Gemini fallback implementation and Firebase AI SDK if no longer needed. Auth and Firestore independent.
