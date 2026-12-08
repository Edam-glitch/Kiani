import { createClient } from "@libsql/client";
import { readFile } from "node:fs/promises";
import { createHash } from "node:crypto";
const sql = await readFile(new URL("./schema.sql", import.meta.url), "utf8");
const hash = createHash("sha1").update("blob "+Buffer.byteLength(sql)+"\0").update(sql).digest("hex");
if(hash !== "ee56dee0b8fdfe4ab5d89e594f4f408a5c51e4fe") throw Error("Schema changed");
const body = sql.replace("PRAGMA foreign_keys = ON;", "");
export async function initialize(client, {dryRun=true, fail=false}={}) {
  const tx = await client.transaction("write");
  try {
    const n = await tx.execute("SELECT count(*) AS n FROM sqlite_schema WHERE name NOT LIKE 'sqlite_%'");
    if(Number(n.rows[0].n)!==0) throw Error("Database not empty");
    const fk = await tx.execute("PRAGMA foreign_keys");
    if(Number(fk.rows[0][0])!==1) throw Error("Foreign keys disabled");
    await tx.executeMultiple(body);
    for(const [table,count] of [["accounts",0],["shop_catalog",20],["reward_catalog",12]]) {
      const r=await tx.execute("SELECT count(*) AS n FROM "+table);
      if(Number(r.rows[0].n)!==count) throw Error("Unexpected catalog");
    }
    if((await tx.execute("PRAGMA foreign_key_check")).rows.length) throw Error("Foreign key violation");
    if(fail) throw Error("Injected failure");
    if(dryRun) await tx.rollback(); else await tx.commit();
  } finally { tx.close(); }
}
if(process.argv[2]==="--self-test") {
  const c=createClient({url:":memory:"});
  try {
    await initialize(c);
    const empty=async()=>Number((await c.execute("SELECT count(*) AS n FROM sqlite_schema")).rows[0].n)===0;
    if(!await empty()) throw Error("Dry run persisted");
    await initialize(c,{fail:true}).then(()=>{throw Error("Expected failure")},e=>{if(e.message!=="Injected failure") throw e});
    if(!await empty()) throw Error("Rollback failed");
    await initialize(c,{dryRun:false});
    await initialize(c).then(()=>{throw Error("Expected rejection")},e=>{if(e.message!=="Database not empty") throw e});
    console.log("SDK local checks passed");
  } finally {c.close();}
} else {
  const url=process.env.TURSO_URL;
  if(!url || !/^libsql:\/\/kiani-qa-edam-glitch\.[a-z0-9.-]+\.turso\.io$/i.test(url) || !process.env.TURSO_AUTH_TOKEN) throw Error("QA destination or token missing");
  if(!["--dry-run","--apply"].includes(process.argv[2])) throw Error("Explicit mode required");
  const c=createClient({url,authToken:process.env.TURSO_AUTH_TOKEN});
  try {await initialize(c,{dryRun:process.argv[2]!=="--apply"}); console.log("QA operation completed");}
  catch {console.error("QA operation failed; inspect database before retry");process.exitCode=1;}
  finally {c.close();}
}
