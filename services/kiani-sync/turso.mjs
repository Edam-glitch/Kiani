// Server-side only. Never bundle this module or its credentials in Android.
export function createTursoTransport(env, fetcher = fetch) {
  const url = new URL(env.TURSO_URL?.replace(/^libsql:/, "https:") || "invalid");
  // A separately approved, non-secret hostname is mandatory; never infer it from the URL.
  if (url.protocol !== "https:" || !/^kiani-qa-edam-glitch\.(?:[a-z0-9-]+\.)+turso\.io$/.test(url.hostname) ||
      typeof env.KIANI_QA_HOST !== "string" || url.hostname !== env.KIANI_QA_HOST ||
      url.username || url.password || url.port || url.pathname !== "/" || url.search || url.hash ||
      !env.TURSO_AUTH_TOKEN) throw new Error("Invalid Turso configuration");
  // One transport per Worker request; reserve headroom under the Free plan limit.
  let remaining = 40;
  return async function execute(sql, args = []) {
    if (remaining <= 0) throw new Error("Database request budget exceeded");
    remaining--;
    const response = await fetcher(new URL("/v3/pipeline", url), {
      method: "POST", redirect: "error",
      headers: { "Authorization": "Bearer " + env.TURSO_AUTH_TOKEN, "Content-Type": "application/json" },
      // A batch condition prevents the business statement from running when
      // foreign-key activation or verification fails on this very stream.
      body: JSON.stringify({ requests: [
        { type: "batch", batch: { steps: [
          { stmt: { sql: "PRAGMA foreign_keys = ON" } },
          { condition: { type: "ok", step: 0 }, stmt: {
            sql: "SELECT CASE WHEN COALESCE((SELECT foreign_keys FROM pragma_foreign_keys),0)=1 THEN 1 ELSE abs(-9223372036854775808) END"
          } },
          { condition: { type: "ok", step: 1 }, stmt: { sql, args: args.map(value => {
          if (typeof value === "string") return { type: "text", value };
          if (Number.isSafeInteger(value)) return { type: "integer", value: String(value) };
          if (value === null) return { type: "null" };
          throw new Error("Unsupported parameter");
          }) } }
        ] } }, { type: "close" }
      ] })
    });
    if (!response.ok) throw new Error("Database unavailable");
    const data = await response.json();
    if (data.results?.length !== 2 || data.results.some(r => r.type !== "ok") ||
        data.results[0].response?.type !== "batch" ||
        data.results[1].response?.type !== "close") throw new Error("Database operation failed");
    const batch = data.results[0].response.result;
    if (batch?.step_results?.length !== 3 || batch?.step_errors?.length !== 3 ||
        batch.step_errors.some(e => e !== null) || batch.step_results.some(r => !r) ||
        batch.step_results[1].rows?.[0]?.[0]?.type !== "integer" ||
        String(batch.step_results[1].rows[0][0].value) !== "1") throw new Error("Database operation failed");
    return batch.step_results[2];
  };
}
// No public SQL endpoint. Authentication and account-scoped operations must be
// implemented before any Worker exposes this transport.
