import {createTursoTransport} from './turso.mjs';
import {createAuthStore} from './auth-store.mjs';
import {createAuth} from './auth.mjs';
import {recoveryVerifier} from './identity.mjs';
import {offers} from './catalog.mjs';
import {academic} from './academic.mjs';

const isHex = s => typeof s==='string' && /^[a-f0-9]{64}$/.test(s);
const isId = s => typeof s==='string' && /^[A-Za-z0-9_-]{1,128}$/.test(s);
const bytes = (s,max=2048) => {
 if(typeof s!=='string'||s.length<2||s.length>max||s.length%2||!/^[a-f0-9]+$/.test(s)) throw new Error('Invalid input');
 return Uint8Array.from(s.match(/../g),x=>parseInt(x,16));
};
const hex = b => Array.from(b,x=>x.toString(16).padStart(2,'0')).join('');
const values = row => row?.map(x=>x.value);
const first = r => values(r.rows[0]);
const changed = r => r.affected_row_count===1;
const json = (body,status=200) => Response.json(body,{status,headers:{'Cache-Control':'private, no-store','X-Content-Type-Options':'nosniff','Referrer-Policy':'no-referrer'}});
const limit = 1_000_000; // hex-encoded AES-GCM envelope, not plaintext.
const jsonContent = request => /^application\/json(?:\s*;|\s*$)/i.test(request.headers.get('content-type')||'');
const publicPaths = new Set(['/v1/enroll','/v1/challenge','/v1/login','/v1/recover','/v1/recovery-preview']);
async function body(request,maxBytes=limit+4096) {
 if(!jsonContent(request)) throw new Error('Invalid input');
 const reader=request.body?.getReader(); if(!reader) throw new Error('Invalid input');
 let length=0; const chunks=[];
 try { for(;;){ const {done,value}=await reader.read(); if(done)break;
  length+=value.byteLength; if(length>maxBytes){await reader.cancel();throw new Error('Invalid input');} chunks.push(value); }
 } finally { reader.releaseLock(); }
 const buf=new Uint8Array(length); let offset=0;
 for(const c of chunks){buf.set(c,offset);offset+=c.length;}
 const data=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(buf));
 if(!data||Array.isArray(data)||typeof data!=='object') throw new Error('Invalid input');
 return data;
}
const exact = (obj,keys) => Object.keys(obj).length===keys.length && keys.every(k=>Object.hasOwn(obj,k));
const active = 'EXISTS (SELECT 1 FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL)';
// Shared atomic admission budget, across Worker instances and IPs.
 // Pilot ceiling is intentionally conservative; it is not a provider billing meter.
 export const QA_HOURLY_ADMISSIONS=200;
async function rate(execute,pepper,ip,path,now,globalLimit) {
 if(typeof ip!=='string'||ip.length>100||!ip) return false;
 const hour=Math.floor(now/3600000);
 const expires=(hour+1)*3600000;
 const global=await execute('INSERT INTO request_windows(bucket,hits,expires_at) VALUES(?,1,?) ON CONFLICT(bucket) DO UPDATE SET hits=hits+1 WHERE hits<? RETURNING hits',['qa-global-hour:'+hour,expires,globalLimit]);
 if(global.rows.length!==1)return false;
 const key=await crypto.subtle.importKey('raw',new TextEncoder().encode(pepper),{name:'HMAC',hash:'SHA-256'},false,['sign']);
 const bucket=hex(new Uint8Array(await crypto.subtle.sign('HMAC',key,new TextEncoder().encode(ip+'|'+path+'|'+hour))));
 const ceiling=['/v1/enroll','/v1/recover','/v1/recovery-preview'].includes(path)?12:120;
 const r=await execute('INSERT INTO request_windows(bucket,hits,expires_at) VALUES(?,1,?) ON CONFLICT(bucket) DO UPDATE SET hits=hits+1 WHERE hits<? RETURNING hits',[bucket,(hour+1)*3600000,ceiling]);
 if(r.rows.length!==1)return false;
 // No cleanup on denied requests; cap deletions to avoid unbounded write bursts.
 await execute('DELETE FROM request_windows WHERE bucket IN (SELECT bucket FROM request_windows WHERE expires_at<=? LIMIT 32)',[now]);
 return true;
}
// Keep the chronological receipt order, including ties, and never accept a client account ID.
const receiptPageSize=100;
const receiptId=s=>typeof s==='string'&&/^consume:[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/.test(s);
function receiptPage(rows){
 const page=rows.slice(0,receiptPageSize);
 const last=page[page.length-1];
 return {consumptions:page.map(({id,item})=>({id,item})),
  consumptionCursor:rows.length>receiptPageSize?{createdAt:Number(last.createdAt),id:last.id}:null};
}
async function moreReceipts(execute,session,b){
 if(!exact(b,['createdAt','id'])||!Number.isSafeInteger(b.createdAt)||b.createdAt<0||!receiptId(b.id))throw new Error('Invalid cursor');
 const a=session.accountId,k=session.keyId;
 const r=await execute('SELECT operation_id,item_id,created_at FROM shop_consumptions WHERE account_id=? AND '+active+
  ' AND (created_at,operation_id)>(?,?) ORDER BY created_at,operation_id LIMIT 101',[a,a,k,b.createdAt,b.id]);
 return receiptPage(r.rows.map(row=>{const [id,item,createdAt]=values(row);return {id,item,createdAt};}));
}
// One SQLite read for the wallet and first receipt page.
async function wallet(execute,session) {
 const a=session.accountId,k=session.keyId;
 const row=first(await execute(`SELECT w.balance,
   (SELECT json_group_array(json_object('id',item_id,'quantity',quantity)) FROM
     (SELECT item_id,quantity FROM shop_stock WHERE account_id=w.account_id ORDER BY item_id)),
   (SELECT json_group_array(json_object('id',operation_id,'kind',kind,'item',item_id,'amount',amount,'balanceAfter',balance_after,'createdAt',created_at)) FROM
     (SELECT * FROM wallet_ledger WHERE account_id=w.account_id ORDER BY created_at DESC,operation_id DESC LIMIT 100)),
   (SELECT json_group_array(json_object('id',operation_id,'item',item_id,'createdAt',created_at)) FROM
     (SELECT operation_id,item_id,created_at FROM shop_consumptions WHERE account_id=w.account_id ORDER BY created_at,operation_id LIMIT 101))
    ,(SELECT json_object('hints',hints,'multipliers',multipliers,'protectors',protectors) FROM academic_perks WHERE account_id=w.account_id)
   ,(SELECT json_object('xp',xp,'streak',streak,'lastDay',last_day) FROM academic_status WHERE account_id=w.account_id)
   ,(SELECT count(*) FROM shop_consumptions WHERE account_id=w.account_id)
   FROM wallets w WHERE w.account_id=? AND `+active,[a,a,k]));
 if(!row)throw new Error('Unauthorized');
 return {balance:Number(row[0]),stock:JSON.parse(row[1]),ledger:JSON.parse(row[2]),...receiptPage(JSON.parse(row[3])),consumptionCount:Number(row[6]),perks:row[4]?JSON.parse(row[4]):{hints:0,multipliers:0,protectors:0},academic:row[5]?JSON.parse(row[5]):{xp:0,streak:0,lastDay:''}};
}
async function operate(execute,session,kind,reference,id,now) {
 const a=session.accountId,k=session.keyId;
 const op=kind+':'+id;
 // Atomic trigger; on a transport retry check the durable receipt rather than debit again.
 const receipt=async()=>first(await execute(kind==='consume'
  ? 'SELECT item_id FROM shop_consumptions WHERE account_id=? AND operation_id=? AND '+active
  : 'SELECT '+(kind==='earn'?'operation_id':'item_id')+' FROM wallet_ledger WHERE account_id=? AND operation_id=? AND '+active,[a,op,a,k]));
 const expected=kind==='earn'?op:reference;
 let old=await receipt();
 if(!old){
  try{await execute('INSERT INTO wallet_operations VALUES(?,?,?,?,?,?)',[a,k,op,kind,reference,now]);}
  catch(e){old=await receipt();if(!old)throw e;}
 }
 if(old&&old[0]!==expected)throw new Error('Conflict');
 const confirmed=await receipt();
 if(!confirmed||confirmed[0]!==expected)throw new Error('Unauthorized');
 return wallet(execute,session);
}
export function createHandler(execute,pepper,clock=()=>Date.now(),globalLimit=QA_HOURLY_ADMISSIONS) {
 if(!Number.isInteger(globalLimit)||globalLimit<1||globalLimit>QA_HOURLY_ADMISSIONS)throw Error('Invalid QA budget');
 const auth=createAuth(createAuthStore(execute),pepper,clock);
 return async request=>{
  const path=new URL(request.url).pathname;
  if(!['/v1/enroll','/v1/challenge','/v1/login','/v1/recover','/v1/recovery-preview','/v1/snapshot','/v1/wallet','/v1/wallet/consumptions','/v1/buy','/v1/consume','/v1/credit','/v1/claim','/v1/academic/catalog','/v1/academic/start','/v1/academic/hint','/v1/academic/submit'].includes(path))return json({error:'not_found'},404);
  const read=request.method==='GET';
  if(read?!['/v1/snapshot','/v1/wallet'].includes(path):request.method!=='POST'||path==='/v1/wallet')return json({error:'method'},405);
  // Reject obvious invalid traffic before the database-backed limiter.
  const header=request.headers.get('Authorization')||'';
  const token=header.startsWith('Bearer ')?header.slice(7):'';
  if(!publicPaths.has(path)&&!isHex(token))return json({error:'unauthorized'},401);
  const maxBytes=path==='/v1/snapshot'?limit+4096:65536;
  const declared=request.headers.get('Content-Length');
  if(!read&&(!jsonContent(request)|| (declared!==null&&(!/^\d+$/.test(declared)||Number(declared)>maxBytes))))return json({error:'request_rejected'},400);
  try{
   const now=clock();
   if(!await rate(execute,pepper,request.headers.get('CF-Connecting-IP'),path,now,globalLimit))return json({error:'rate_limit'},429);
   const b=read?{}:await body(request,maxBytes);
   if(path==='/v1/enroll'){
    if(!exact(b,['accountId','keyId','publicKey','secret','consent'])||!isHex(b.accountId)||!isHex(b.keyId)||b.consent!=='encrypted-sync-v1')throw new Error('Invalid input');
    const key=bytes(b.publicKey);
    await crypto.subtle.importKey('spki',key,{name:'ECDSA',namedCurve:'P-256'},false,['verify']);
    const verifier=await recoveryVerifier(b.secret,b.accountId,pepper);
    const same=async()=>first(await execute('SELECT d.public_key,r.verifier FROM device_keys d JOIN recovery_keys r ON r.account_id=d.account_id WHERE d.account_id=? AND d.key_id=? AND d.revoked_at IS NULL',[b.accountId,b.keyId]));
    try{await execute('INSERT INTO enroll_operations VALUES(?,?,?,?,?)',[b.accountId,b.keyId,hex(key),verifier,now]);}
    catch(e){const old=await same();if(!old||old[0]!==hex(key)||old[1]!==verifier)throw e;}
    return json({accountId:b.accountId,keyId:b.keyId},201);
   }
   if(path==='/v1/challenge'){
    if(!exact(b,['accountId','keyId']))throw new Error('Invalid input');
    return json({challenge:await auth.challenge(b.accountId,b.keyId)});
   }
   if(path==='/v1/login'){
    if(!exact(b,['accountId','keyId','challenge','signature']))throw new Error('Invalid input');
    return json(await auth.login(b.accountId,b.keyId,b.challenge,bytes(b.signature,144)));
   }
   if(path==='/v1/recovery-preview'){
    if(!exact(b,['accountId','secret'])||!isHex(b.accountId))throw new Error('Invalid input');
    const verifier=await recoveryVerifier(b.secret,b.accountId,pepper);
    const row=first(await execute('SELECT s.revision,s.ciphertext FROM snapshots s JOIN recovery_keys r ON r.account_id=s.account_id WHERE s.account_id=? AND r.verifier=?',[b.accountId,verifier]));
    if(!row)throw new Error('Recovery unavailable');
    return json({revision:Number(row[0]),ciphertext:row[1]});
   }
   if(path==='/v1/recover'){
    if(!exact(b,['accountId','secret','newSecret','publicKey','expectedRevision'])||
       !Number.isSafeInteger(b.expectedRevision)||b.expectedRevision<1)throw new Error('Invalid input');
    return json(await auth.recover(b.accountId,b.secret,b.newSecret,bytes(b.publicKey),b.expectedRevision));
   }
   const session=await auth.authenticate(token);
   if(!session)return json({error:'unauthorized'},401);
   const a=session.accountId,k=session.keyId;
   if(path.startsWith('/v1/academic/'))return json(await academic(execute,session,path.slice(4),b,now));
   if(path==='/v1/snapshot'){
    const get=async()=>first(await execute('SELECT revision,ciphertext FROM snapshots WHERE account_id=? AND '+active,[a,a,k]));
    if(read){const row=await get();return json(row?{revision:Number(row[0]),ciphertext:row[1]}:{revision:0,ciphertext:null});}
    if(!exact(b,['expectedRevision','ciphertext'])||!Number.isSafeInteger(b.expectedRevision)||b.expectedRevision<0||b.expectedRevision>=Number.MAX_SAFE_INTEGER-1||
       typeof b.ciphertext!=='string'||b.ciphertext.length<56||b.ciphertext.length>limit||b.ciphertext.length%2||!/^[a-f0-9]+$/.test(b.ciphertext))throw new Error('Invalid input');
    const r=await execute('INSERT INTO snapshots(account_id,revision,ciphertext,updated_at) SELECT ?,?,?,? WHERE '+active+' AND (?=0 OR EXISTS(SELECT 1 FROM snapshots WHERE account_id=? AND revision=?)) ON CONFLICT(account_id) DO UPDATE SET revision=excluded.revision,ciphertext=excluded.ciphertext,updated_at=excluded.updated_at WHERE snapshots.revision=?',[a,b.expectedRevision+1,b.ciphertext,now,a,k,b.expectedRevision,a,b.expectedRevision,b.expectedRevision]);
    if(changed(r))return json({revision:b.expectedRevision+1});
    const old=await get();
    if(old&&Number(old[0])===b.expectedRevision+1&&old[1]===b.ciphertext)return json({revision:b.expectedRevision+1});
    return json({error:'conflict',revision:old?Number(old[0]):0},409);
   }
   if(path==='/v1/wallet')return json(await wallet(execute,session));
   if(path==='/v1/wallet/consumptions')return json(await moreReceipts(execute,session,b));
   if(path==='/v1/claim'){
    if(!exact(b,[]))throw new Error('Invalid input');
    // Only the protected reviewed_study table can authorize credits; client cannot write it.
    // One statement with triggers, account/device binding and unique immutable ledger IDs.
    await execute(`INSERT INTO wallet_operations(account_id,key_id,operation_id,kind,reference,created_at)
      SELECT r.account_id,?,'earn:'||r.evidence_id,'earn',r.evidence_id,?
      FROM reviewed_study r WHERE r.account_id=? AND `+active+
      ` AND NOT EXISTS(SELECT 1 FROM wallet_ledger l WHERE l.account_id=r.account_id AND l.operation_id='earn:'||r.evidence_id)
      ORDER BY r.evidence_id LIMIT 100`,[k,now,a,a,k]);
    return json(await wallet(execute,session));
   }
   if(path==='/v1/credit'){
    if(!exact(b,['evidenceId'])||!isId(b.evidenceId))throw new Error('Invalid input');
    return json(await operate(execute,session,'earn',b.evidenceId,b.evidenceId,now));
   }
   if(!exact(b,['itemId','operationId'])||!Object.hasOwn(offers,b.itemId)||!isId(b.operationId))throw new Error('Invalid input');
   if(path==='/v1/consume'&&!/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/.test(b.operationId))throw new Error('Invalid consumption receipt');
   return json(await operate(execute,session,path==='/v1/buy'?'spend':'consume',b.itemId,b.operationId,now));
  }catch(_){return json({error:'request_rejected'},400);}
 };
}
// SQLite-backed Durable Object. Only a private binding may reach this class.
 // The fixed row stores aggregate counters, never user identifiers or request bodies.
export class KianiQaBudget {
 constructor(ctx){this.storage=ctx.storage;}
 async fetch(request){
  if(request.method!=='POST'||new URL(request.url).pathname!=='/reserve')return json({error:'not_found'},404);
  try{
   const now=Date.now(),month=new Date(now).toISOString().slice(0,7),day=Math.floor(now/86400000),hour=Math.floor(now/3600000);
   const allowed=this.storage.transactionSync(()=>{
    const sql=this.storage.sql;
    sql.exec('CREATE TABLE IF NOT EXISTS budget (id INTEGER PRIMARY KEY CHECK(id=1), month TEXT NOT NULL, day INTEGER NOT NULL, hour INTEGER NOT NULL, month_count INTEGER NOT NULL, day_count INTEGER NOT NULL, hour_count INTEGER NOT NULL)');
    const prior=Array.from(sql.exec('SELECT * FROM budget WHERE id=1'))[0];
    if(prior&&(month<prior.month||day<prior.day||hour<prior.hour))return false;
    const m=prior?.month===month?prior.month_count:0,d=prior?.day===day?prior.day_count:0,h=prior?.hour===hour?prior.hour_count:0;
    if(m>=40000||d>=2400||h>=QA_HOURLY_ADMISSIONS)return false;
    sql.exec('INSERT INTO budget VALUES(1,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET month=excluded.month,day=excluded.day,hour=excluded.hour,month_count=excluded.month_count,day_count=excluded.day_count,hour_count=excluded.hour_count',month,day,hour,m+1,d+1,h+1);
    return true;
   });
   return json({allowed},allowed?200:429);
  }catch(_){return json({error:'service_unavailable'},503);}
 }
}
export default {async fetch(request,env){
 try{
  // No remote database access until the QA edge gate is explicitly configured.
  // The Cloudflare binding is approximate and per location, not a global quota.
  if(typeof env.KIANI_QA_EDGE_LIMIT?.limit!=='function')return json({error:'service_unavailable'},503);
  const decision=await env.KIANI_QA_EDGE_LIMIT.limit({key:'kiani-qa'});
  if(decision?.success!==true)return json({error:'rate_limit'},429);
  // Require the persistent global gate before constructing the Turso transport.
  const ns=env.KIANI_QA_BUDGET;
  if(typeof ns?.idFromName!=='function'||typeof ns?.get!=='function')return json({error:'service_unavailable'},503);
  const reservation=await ns.get(ns.idFromName('kiani-qa-global-v1')).fetch('https://budget.invalid/reserve',{method:'POST'});
  if(reservation.status===429)return json({error:'rate_limit'},429);
  if(reservation.status!==200||(await reservation.json()).allowed!==true)return json({error:'service_unavailable'},503);
  return await createHandler(createTursoTransport(env),env.KIANI_RECOVERY_PEPPER)(request);
 }
 catch(_){return json({error:'service_unavailable'},503);}
}};
