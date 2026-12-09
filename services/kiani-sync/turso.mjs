// Server-side only. Never bundle this module or its credentials in Android.
export function createTursoTransport(env, fetcher = fetch) {
  const url = new URL(env.TURSO_URL?.replace(/^libsql:/, "https:") || "invalid");
  if (url.protocol !== "https:" || !/^kiani-qa-edam-glitch\.(?:[a-z0-9-]+\.)+turso\.io$/.test(url.hostname) ||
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
      body: JSON.stringify({ requests: [
        { type: "execute", stmt: { sql, args: args.map(value => {
          if (typeof value === "string") return { type: "text", value };
          if (Number.isSafeInteger(value)) return { type: "integer", value: String(value) };
          if (value === null) return { type: "null" };
          throw new Error("Unsupported parameter");
        }) } }, { type: "close" }
      ] })
    });
    if (!response.ok) throw new Error("Database unavailable");
    const data = await response.json();
    if (data.results?.length !== 2 || data.results.some(r => r.type !== "ok") ||
        data.results[0].response?.type !== "execute") throw new Error("Database operation failed");
    return data.results[0].response.result;
  };
}
// No public SQL endpoint. Authentication and account-scoped operations must be
// implemented before any Worker exposes this transport.
