import test from 'node:test';
import assert from 'node:assert/strict';
import {DatabaseSync} from 'node:sqlite';
import {readFileSync} from 'node:fs';
import {generateKeyPairSync,sign,webcrypto} from 'node:crypto';
import worker,{createHandler,KianiQaBudget,QA_HOURLY_ADMISSIONS} from './worker.mjs';
import {randomHex} from './identity.mjs';
import {offers,rewards} from './catalog.mjs';
import {claimPrivateRun,runPrivateQa} from './qa/private-run.mjs';
globalThis.crypto??=webcrypto;
const fixture=(clock=()=>Date.now(),globalLimit=undefined)=>{
 const db=new DatabaseSync(':memory:');db.exec(readFileSync(new URL('./schema.sql',import.meta.url),'utf8'));
 const execute=async(sql,args=[])=>{
  const stmt=db.prepare(sql);
  if(stmt.columns().length){return {rows:stmt.all(...args).map(row=>Object.values(row).map(value=>({value}))),affected_row_count:0};}
  return {rows:[],affected_row_count:Number(stmt.run(...args).changes)};
 };
 const handler=createHandler(execute,randomHex(),clock,globalLimit);
 const request=async(path,data,token,ip='192.0.2.1')=>{
  const res=await handler(new Request('https://test.invalid/v1/'+path,{method:data===undefined?'GET':'POST',
   headers:{'Content-Type':'application/json','CF-Connecting-IP':ip,...(token?{Authorization:'Bearer '+token}:{})},
   ...(data===undefined?{}:{body:JSON.stringify(data)})}));return {status:res.status,body:await res.json()};
 };
 const device=()=>{const pair=generateKeyPairSync('ec',{namedCurve:'prime256v1'});return {pair,publicKey:pair.publicKey.export({type:'spki',format:'der'}).toString('hex')};};
 const login=async(accountId,keyId,d)=>{
  const c=await request('challenge',{accountId,keyId});assert.equal(c.status,200);
  const payload={accountId,keyId,challenge:c.body.challenge,signature:sign('sha256',Buffer.from(c.body.challenge,'hex'),d.pair.privateKey).toString('hex')};
  const x=await request('login',payload);assert.equal(x.status,200);assert.notEqual((await request('login',payload)).status,200);return x.body.token;
 };
 const enroll=async()=>{const d=device(),accountId=randomHex(),keyId=randomHex(),secret=randomHex();
  const b={accountId,keyId,secret,publicKey:d.publicKey,consent:'encrypted-sync-v1'};
  assert.equal((await request('enroll',b)).status,201);assert.equal((await request('enroll',b)).status,201);
  return {d,accountId,keyId,secret,token:await login(accountId,keyId,d)};
 };
 return {db,request,enroll,device,login};
};
test('real SQLite: enroll, signed login, CAS snapshot, replay, recovery revokes old session, isolation',async()=>{
 const {db,request,enroll,device,login}=fixture();
 try{
  const a=await enroll(),b=await enroll();const envelope='ab'.repeat(80);
  assert.equal((await request('snapshot',undefined)).status,401);
  assert.equal((await request('snapshot',{expectedRevision:0,ciphertext:envelope},a.token)).body.revision,1);
  assert.equal((await request('snapshot',{expectedRevision:0,ciphertext:envelope},a.token)).body.revision,1);
  assert.equal((await request('snapshot',{expectedRevision:0,ciphertext:'cd'.repeat(80)},a.token)).status,409);
  assert.equal((await request('snapshot',{expectedRevision:9,ciphertext:envelope},b.token)).status,409);
  assert.equal((await request('snapshot',undefined,b.token)).body.revision,0);
  assert.equal(db.prepare('SELECT version FROM encrypted_sync_consents WHERE account_id=?').get(a.accountId).version,'encrypted-sync-v1');
  const preview=await request('recovery-preview',{accountId:a.accountId,secret:a.secret});
  assert.deepEqual(preview.body,{revision:1,ciphertext:envelope});
  assert.equal((await request('recovery-preview',{accountId:a.accountId,secret:b.secret})).status,400);
  const next=device(),newSecret=randomHex();
  assert.equal((await request('recover',{accountId:a.accountId,secret:a.secret,newSecret,publicKey:next.publicKey,expectedRevision:2})).status,400);
  assert.equal((await request('snapshot',undefined,a.token)).status,200);
  assert.notEqual((await request('recover',{accountId:a.accountId,secret:b.secret,newSecret,publicKey:next.publicKey,expectedRevision:1})).status,200);
  const recovery=await request('recover',{accountId:a.accountId,secret:a.secret,newSecret,publicKey:next.publicKey,expectedRevision:1});assert.equal(recovery.status,200);
  assert.equal((await request('snapshot',undefined,a.token)).status,401);
  assert.equal((await request('snapshot',undefined,recovery.body.token)).body.ciphertext,envelope);
  const retry={accountId:a.accountId,secret:a.secret,newSecret,publicKey:next.publicKey,expectedRevision:1};
  const repeated=await request('recover',retry);
  assert.equal(repeated.status,200);assert.equal(repeated.body.keyId,recovery.body.keyId);
  assert.equal((await request('snapshot',undefined,repeated.body.token)).body.ciphertext,envelope);
  assert.equal((await request('recover',{...retry,expectedRevision:2})).status,400);
  assert.equal((await request('recover',{...retry,publicKey:device().publicKey})).status,400);
  assert.equal(db.prepare('SELECT count(*) AS n FROM device_keys WHERE account_id=? AND revoked_at IS NULL').get(a.accountId).n,1);
  assert.notEqual((await request('challenge',{accountId:a.accountId,keyId:a.keyId})).status,200);
  assert.notEqual((await request('recover',{accountId:a.accountId,secret:a.secret,newSecret:randomHex(),publicKey:next.publicKey,expectedRevision:1})).status,200);
  assert.ok(await login(a.accountId,recovery.body.keyId,next));
 }finally{db.close();}
});
test('real SQLite: reviewed rewards only, canonical price, replay, stock, contention and account isolation',async()=>{
 const {db,request,enroll}=fixture();
 try{
  const a=await enroll(),b=await enroll();
  assert.equal((await request('credit',{evidenceId:'review'},a.token)).status,400);
  db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(a.accountId,'review','PASS_QUIZ','lesson1','independent-review');
  const credit=()=>request('credit',{evidenceId:'review'},a.token);
  assert.equal((await credit()).body.balance,25);assert.equal((await credit()).body.balance,25);
  assert.equal((await request('credit',{evidenceId:'review'},b.token)).status,400);
  assert.equal((await request('buy',{itemId:'fruta_lulo',operationId:'first',price:0},a.token)).status,400);
  const buy=(id,op)=>request('buy',{itemId:id,operationId:op},a.token);
  assert.equal((await buy('fruta_lulo','first')).body.balance,20);
  assert.equal((await buy('fruta_lulo','first')).body.balance,20);
  assert.equal((await buy('comida_completa','first')).status,400);
  const outcomes=await Promise.all([buy('comida_completa','second'),buy('comida_completa','third')]);
  assert.equal(outcomes.filter(x=>x.status===200).length,1);
  const receipt='12345678-1234-1234-1234-123456789abc';
  assert.equal((await request('consume',{itemId:'fruta_lulo',operationId:'invalid'},a.token)).status,400);
  const consume=()=>request('consume',{itemId:'fruta_lulo',operationId:receipt},a.token);
  assert.equal((await consume()).status,200);assert.equal((await consume()).status,200);
  const w=(await request('wallet',undefined,a.token)).body;
  assert.deepEqual(w.consumptions,[{id:'consume:'+receipt,item:'fruta_lulo'}]);
  assert.equal(w.balance,5);assert.equal(w.stock.find(x=>x.id==='fruta_lulo').quantity,0);
  assert.equal(w.ledger.length,3);
  assert.equal((await request('wallet',undefined,b.token)).body.balance,0);
  assert.equal((await request('buy',{itemId:'fruta_lulo',operationId:'other'},b.token)).status,400);
 }finally{db.close();}
});
test('catalog and reward values match Android and existing reviewed rewards',()=>{
 const kotlin=readFileSync(new URL('../../app/src/main/java/com/example/data/model/ShopCatalog.kt',import.meta.url),'utf8');
 const matches=[...kotlin.matchAll(/catalogId = "([^"]+)"[\s\S]*?price = (\d+)L,[\s\S]*?category = ShopCategory\.(\w+),[\s\S]*?consumable = (true|false),/g)];
 assert.deepEqual(offers,Object.fromEntries(matches.map(([,id,p,c,b])=>[id,{price:Number(p),category:c.toLowerCase(),stackable:b==='true'}])));
 const legacy=readFileSync(new URL('../../tools/koins/credit-reviewed-study.cjs',import.meta.url),'utf8');
 assert.deepEqual(rewards,Object.fromEntries([...legacy.matchAll(/^  ([A-Z_0-9]+): \[(\d+), /gm)].map(([,id,n])=>[id,Number(n)])));
});
test('public enrollment rate limit and malformed credentials',async()=>{
 const {db,request}=fixture();try{
 for(let i=0;i<12;i++)assert.equal((await request('enroll',{})).status,400);
 assert.equal((await request('enroll',{})).status,429);
 }finally{db.close();}
});

test('reviewed credits are automatically claimed once; protected perks require admission',async()=>{
 const {db,request,enroll}=fixture();try{
  const a=await enroll();
  db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(a.accountId,'review-a','STREAK_7_DAYS','streak','review');
  db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(a.accountId,'review-b','PASS_QUIZ','quiz','review');
  const claims=await Promise.all([request('claim',{},a.token),request('claim',{},a.token)]);
  assert.ok(claims.every(x=>x.status===200));
  const before=(await request('wallet',undefined,a.token)).body;assert.equal(before.balance,175);assert.equal(before.ledger.length,2);
  assert.equal((await request('buy',{itemId:'ventaja_pistas',operationId:'perk'},a.token)).status,400);
  assert.deepEqual((await request('wallet',undefined,a.token)).body,before);
  db.prepare('INSERT INTO academic_access VALUES(?,?)').run(a.accountId,Date.now()+86400000);
  assert.equal((await request('buy',{itemId:'ventaja_pistas',operationId:'perk'},a.token)).body.balance,160);
  assert.equal((await request('wallet',undefined,a.token)).body.perks.hints,3);
  assert.equal((await request('claim',{amount:999},a.token)).status,400);
 }finally{db.close();}
});

test('protected academic bank, four benefits, idempotent grading and claiming',async()=>{
 const {db,request,enroll}=fixture();try{
 const a=await enroll(),b=await enroll();const now=Date.now();
 db.prepare('INSERT INTO academic_access VALUES(?,?)').run(a.accountId,now+86400000);
 db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(a.accountId,'seed','STREAK_30_DAYS','seed','review');
 await request('claim',{},a.token);
 for(const [i,item] of ['ventaja_pistas','ventaja_xp_2x','ventaja_protector_racha','ventaja_mision_especial'].entries()){
  const q=await request('buy',{itemId:item,operationId:'perk'+i},a.token);assert.equal(q.status,200);
  assert.equal((await request('buy',{itemId:item,operationId:'perk'+i},a.token)).body.balance,q.body.balance);
 }
 const q=JSON.stringify([{prompt:'2+3?',choices:['5','6'],correct:0,hint:'Suma tres a dos.'}]);
 for(const [id,kind] of [['math','lesson'],['bonus','special']])db.prepare('INSERT INTO academic_bank VALUES(?,?,?,?,?,?)').run(id,'math',kind,q,now-1000,now+86400000);
 assert.equal((await request('academic/catalog',{},b.token)).status,400);
 assert.equal((await request('academic/catalog',{},a.token)).body.activities.length,2);
 const session=(await request('academic/start',{activityId:'math'},a.token)).body;
 assert.deepEqual(session.questions,[{prompt:'2+3?',choices:['5','6']}]);
 assert.equal((await request('academic/hint',{sessionId:session.sessionId,index:0},a.token)).status,200);
 assert.equal((await request('academic/hint',{sessionId:session.sessionId,index:0},a.token)).status,200);
 assert.equal((await request('academic/submit',{sessionId:session.sessionId,answers:[0],score:100},a.token)).status,400);
 const submit=()=>request('academic/submit',{sessionId:session.sessionId,answers:[0]},a.token);
 const results=await Promise.all([submit(),submit()]);assert.deepEqual(results.map(x=>x.body),[{score:100,passed:true,xp:60},{score:100,passed:true,xp:60}]);
 assert.equal((await request('academic/submit',{sessionId:session.sessionId,answers:[1]},a.token)).status,400);
 const wallet=(await request('claim',{},a.token)).body;
 assert.equal(wallet.perks.hints,2);assert.equal(wallet.perks.multipliers,2);assert.equal(wallet.perks.protectors,1);
 assert.equal(wallet.academic.xp,60);assert.equal(wallet.academic.streak,1);
 assert.deepEqual((await request('claim',{},a.token)).body,wallet);
 assert.equal((await request('academic/start',{activityId:'bonus'},a.token)).status,200);
 }finally{db.close();}
});

test('all twelve classic reward kinds, one-day protector, legacy dedup and failed answer',async()=>{
 let now=Date.UTC(2026,0,1,12);
 const {db,request,enroll,login}=fixture(()=>now);try{
 const a=await enroll();let token=a.token;
 db.prepare('INSERT INTO academic_access VALUES(?,?)').run(a.accountId,now+120*86400000);
 const q=JSON.stringify([{prompt:'Test',choices:['A','B'],correct:0,hint:'Hint'}]);
 for(const [id,kind] of [['lesson','lesson'],['quiz','quiz'],['surprise','surprise'],['recall','recall']])
 db.prepare('INSERT INTO academic_bank VALUES(?,?,?,?,?,?)').run(id,'topic',kind,q,now-1000,now+120*86400000);
 // Imported canonical review must prevent a second credit from the new engine.
 db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(a.accountId,'legacy-lesson','COMPLETE_LESSON','lesson','old-review');
 await request('claim',{},token);
 const run=async(activity,answer=0)=>{
  const x=await request('academic/start',{activityId:activity},token);assert.equal(x.status,200);
  const r=await request('academic/submit',{sessionId:x.body.sessionId,answers:[answer]},token);assert.equal(r.status,200);
  return r.body;
 };
 assert.equal((await run('lesson')).score,100);
 assert.equal((await run('quiz',1)).score,0);
 assert.equal((await run('surprise')).score,100);
 assert.equal((await request('academic/start',{activityId:'recall'},token)).status,400);
 let wallet=(await request('claim',{},token)).body;
 assert.equal(wallet.balance,235);
 assert.equal(db.prepare("SELECT count(*) n FROM reviewed_study WHERE account_id=? AND kind='COMPLETE_LESSON'").get(a.accountId).n,1);
 const protector=await request('buy',{itemId:'ventaja_protector_racha',operationId:'protect'},token);assert.equal(protector.status,200);
 // Controlled clock and previously verified progression simulate milestone boundaries.
 for(const [days,prior,activity] of [[8,6,'recall'],[31,29,'quiz'],[101,99,'lesson']]){
  now=Date.UTC(2026,0,1+days,12);token=await login(a.accountId,a.keyId,a.d);
  const last=new Date(now-(days===8?2:1)*86400000).toISOString().slice(0,10);
  db.prepare('UPDATE academic_status SET streak=?,last_day=? WHERE account_id=?').run(prior,last,a.accountId);
  await run(activity);
  wallet=(await request('claim',{},token)).body;
  assert.equal(wallet.academic.streak,prior+1);
 }
 assert.equal(wallet.perks.protectors,0);
 const kinds=db.prepare('SELECT DISTINCT kind FROM reviewed_study WHERE account_id=?').all(a.accountId).map(x=>x.kind).sort();
 assert.deepEqual(kinds,Object.keys(rewards).sort());
 const count=db.prepare('SELECT count(*) n FROM wallet_ledger WHERE account_id=?').get(a.accountId).n;
 const before=wallet.balance;
 for(let i=0;i<3;i++)assert.equal((await request('claim',{},token)).body.balance,before);
 assert.equal(db.prepare('SELECT count(*) n FROM wallet_ledger WHERE account_id=?').get(a.accountId).n,count);
 assert.equal(db.prepare("SELECT count(*) n FROM reviewed_study r WHERE account_id=? AND NOT EXISTS(SELECT 1 FROM wallet_ledger l WHERE l.account_id=r.account_id AND l.operation_id='earn:'||r.evidence_id)").get(a.accountId).n,0);
 }finally{db.close();}
});

test('invalid request headers are rejected before database traffic',async()=>{
 let calls=0;
 const handler=createHandler(async()=>{calls++;throw Error('unexpected database call');},randomHex());
 const ip={'CF-Connecting-IP':'192.0.2.1'};
 const req=(path,method,headers,body)=>handler(new Request('https://test.invalid/v1/'+path,{method,headers:{...ip,...headers},...(body===undefined?{}:{body})}));
 assert.equal((await req('wallet','GET',{})).status,401);
 assert.equal((await req('wallet','GET',{Authorization:'Bearer invalid'})).status,401);
 assert.equal((await req('enroll','POST',{'Content-Type':'application/jsonx'},'{}')).status,400);
 assert.equal((await req('enroll','POST',{'Content-Type':'application/json','Content-Length':'1004097'},'{}')).status,400);
 assert.equal(calls,0);
});

test('QA edge gate fails closed and rejects excess traffic before Turso',async()=>{
 const request=new Request('https://test.invalid/v1/wallet');
 let databaseAccess=0,checks=0;
 const env={get TURSO_URL(){databaseAccess++;throw Error('unexpected database access');}};
 assert.equal((await worker.fetch(request,env)).status,503);
 const gated={get TURSO_URL(){databaseAccess++;throw Error('unexpected database access');},KIANI_QA_EDGE_LIMIT:{async limit({key}){checks++;assert.equal(key,'kiani-qa');return {success:false};}}};
 assert.equal((await worker.fetch(request,gated)).status,429);
 assert.equal(checks,1);assert.equal(databaseAccess,0);
 gated.KIANI_QA_EDGE_LIMIT.limit=async()=>{throw Error('edge unavailable');};
 assert.equal((await worker.fetch(request,gated)).status,503);
 assert.equal(databaseAccess,0);
});
test('successful login cleans at most 32 expired sessions and challenges, preserves active records',async()=>{
 const now=1700000000000;
 const {db,enroll,login}=fixture(()=>now);
 try{
  const a=await enroll();
  const insertSession=db.prepare('INSERT INTO auth_sessions VALUES(?,?,?,?)');
  const insertChallenge=db.prepare('INSERT INTO auth_challenges VALUES(?,?,?,?)');
  for(let i=0;i<40;i++){
   insertSession.run('expired-session-'+i,a.accountId,a.keyId,now-1);
   insertChallenge.run('expired-challenge-'+i,a.accountId,a.keyId,now);
  }
  insertChallenge.run('active-challenge',a.accountId,a.keyId,now+60000);
  const token=await login(a.accountId,a.keyId,a.d);
  assert.ok(token);
  assert.equal(db.prepare('SELECT count(*) AS n FROM auth_sessions WHERE expires_at<=?').get(now).n,8);
  assert.equal(db.prepare('SELECT count(*) AS n FROM auth_challenges WHERE expires_at<=?').get(now).n,8);
  assert.equal(db.prepare('SELECT count(*) AS n FROM auth_sessions WHERE expires_at>?').get(now).n,2);
  assert.equal(db.prepare("SELECT count(*) AS n FROM auth_challenges WHERE value='active-challenge'").get().n,1);
 }finally{db.close();}
});

test('rate-window cleanup is bounded and skipped when request is denied',async()=>{
 const now=1700000000000;const {db,request}=fixture(()=>now);
 try{
  const insert=db.prepare('INSERT INTO request_windows VALUES(?,?,?)');
  for(let i=0;i<40;i++)insert.run('expired-'+i,1,now-1);
  await request('enroll',{});
  assert.equal(db.prepare('SELECT count(*) AS n FROM request_windows WHERE expires_at<=?').get(now).n,8);
  for(let i=0;i<11;i++)await request('enroll',{});
  insert.run('expired-after-limit',1,now-1);
  assert.equal((await request('enroll',{})).status,429);
  assert.equal(db.prepare("SELECT count(*) AS n FROM request_windows WHERE bucket='expired-after-limit'").get().n,1);
 }finally{db.close();}
});

test('receipt pagination preserves order, tied timestamps and account isolation',async()=>{
 const {db,request,enroll}=fixture();
 try{
  const a=await enroll(),b=await enroll();
  const insert=db.prepare('INSERT INTO shop_consumptions VALUES(?,?,?,?)');
  const id=i=>'consume:12345678-1234-1234-1234-'+String(i).padStart(12,'0');
  for(let i=205;i>=1;i--)insert.run(a.accountId,id(i),'fruta_lulo',1000+Math.floor(i/150));
  insert.run(b.accountId,id(999),'fruta_lulo',1000);
  let result=(await request('wallet',undefined,a.token)).body;
  assert.equal(result.consumptions.length,100);assert.equal(result.consumptionCount,205);let all=[...result.consumptions];
  const firstCursor=result.consumptionCursor;
  for(let n=0;result.consumptionCursor&&n<3;n++){
   const next=await request('wallet/consumptions',result.consumptionCursor,a.token);
   assert.equal(next.status,200);result=next.body;assert.ok(result.consumptions.length<=100);all.push(...result.consumptions);
  }
  assert.equal(result.consumptionCursor,null);
  assert.deepEqual(all.map(x=>x.id),Array.from({length:205},(_,i)=>id(i+1)));
  assert.equal((await request('wallet/consumptions',{...firstCursor,accountId:a.accountId},b.token)).status,400);
  const other=await request('wallet/consumptions',firstCursor,b.token);
  assert.equal(other.status,200);assert.ok(other.body.consumptions.every(x=>x.id===id(999)));
  assert.equal((await request('wallet/consumptions',firstCursor)).status,401);
  assert.equal((await request('wallet/consumptions',{createdAt:-1,id:id(1)},a.token)).status,400);
  assert.equal(db.prepare('SELECT count(*) AS n FROM shop_consumptions').get().n,206);
 }finally{db.close();}
});
test('non-snapshot bodies have a smaller streamed input limit',async()=>{
 const {db,request}=fixture();
 try{assert.equal((await request('enroll',{padding:'x'.repeat(65536)})).status,400);}
 finally{db.close();}
});

test('atomic QA admission ceiling spans IPs and paths and resets hourly',async()=>{
 let now=1700000000000;
 const {db,request}=fixture(()=>now,3);
 try{
  assert.equal((await request('enroll',{},undefined,'192.0.2.1')).status,400);
  assert.equal((await request('challenge',{},undefined,'192.0.2.2')).status,400);
  const responses=await Promise.all([request('login',{},undefined,'192.0.2.3'),request('recover',{},undefined,'192.0.2.4')]);
  assert.deepEqual(responses.map(x=>x.status).sort(),[400,429]);
  assert.equal((await request('enroll',{},undefined,'192.0.2.5')).status,429);
  assert.equal(db.prepare("SELECT hits FROM request_windows WHERE bucket LIKE 'qa-global-hour:%'").get().hits,3);
  now+=3600000;
  assert.equal((await request('enroll',{},undefined,'192.0.2.5')).status,400);
 }finally{db.close();}
});
test('academic access expires and invalid banks cannot create sessions',async()=>{
 const now=1700000000000;const {db,enroll,request}=fixture(()=>now);
 try{
  const a=await enroll(),b=await enroll();
  db.prepare('INSERT INTO academic_access VALUES(?,?)').run(a.accountId,now+1000);
  db.prepare('INSERT INTO academic_access VALUES(?,?)').run(b.accountId,now+1000);
  const insert=db.prepare('INSERT INTO academic_bank VALUES(?,?,?,?,?,?)');
  insert.run('bad','math','lesson',JSON.stringify([null]),now-1000,now+10000);
  insert.run('good','math','lesson',JSON.stringify([{prompt:'2+3?',choices:['5','6'],correct:0,hint:'add'}]),now-1000,now+10000);
  assert.equal((await request('academic/start',{activityId:'bad'},a.token)).status,400);
  assert.equal(db.prepare('SELECT count(*) AS n FROM academic_sessions').get().n,0);
  const session=await request('academic/start',{activityId:'good'},a.token);assert.equal(session.status,200);
  assert.deepEqual(session.body.questions,[{prompt:'2+3?',choices:['5','6']}]);
  assert.equal((await request('academic/submit',{sessionId:session.body.sessionId,answers:[0]},b.token)).status,400);
  db.prepare('UPDATE academic_access SET expires_at=? WHERE account_id=?').run(now,a.accountId);
  assert.equal((await request('academic/catalog',{},a.token)).status,400);
  assert.equal((await request('academic/submit',{sessionId:session.body.sessionId,answers:[0]},a.token)).status,400);
  assert.equal(db.prepare('SELECT score FROM academic_sessions WHERE id=?').get(session.body.sessionId).score,null);
 }finally{db.close();}
});
test('all responses prevent caching and referrer disclosure',async()=>{
 const handler=createHandler(async()=>{throw Error('private');},randomHex());
 const r=await handler(new Request('https://test.invalid/v1/unknown'));
 assert.equal(r.headers.get('Cache-Control'),'private, no-store');
 assert.equal(r.headers.get('Referrer-Policy'),'no-referrer');
 assert.equal(r.headers.get('X-Content-Type-Options'),'nosniff');
});

function budgetStorage(db) {
 return {
  sql:{exec(sql,...args){
   const statement=db.prepare(sql);
   if(statement.columns().length)return statement.all(...args);
   statement.run(...args);
   return [];
  }},
  transactionSync(run){
   db.exec('BEGIN IMMEDIATE');
   try{
    const result=run();
    db.exec('COMMIT');
    return result;
   }catch(error){
    db.exec('ROLLBACK');
    throw error;
   }
  }
 };
}
test('persistent QA budget survives instance replacement and rejects the next admission',async()=>{
 const db=new DatabaseSync(':memory:');
 const storage=budgetStorage(db);
 const reserve=instance=>instance.fetch(new Request('https://budget.invalid/reserve',{method:'POST'}));
 try{
  const first=new KianiQaBudget({storage});
  for(let i=0;i<QA_HOURLY_ADMISSIONS;i++)assert.equal((await reserve(first)).status,200);
  assert.equal((await reserve(new KianiQaBudget({storage}))).status,429);
  assert.equal(db.prepare('SELECT hour_count FROM budget').get().hour_count,QA_HOURLY_ADMISSIONS);
  // Simulate already exhausted daily and monthly windows without changing wall clock.
  db.exec('UPDATE budget SET hour_count=0,day_count=2400');
  assert.equal((await reserve(first)).status,429);
  db.exec('UPDATE budget SET day_count=0,month_count=40000');
  assert.equal((await reserve(first)).status,429);
  assert.equal(db.prepare('SELECT count(*) AS n FROM budget').get().n,1);
 }finally{db.close();}
});
test('global gate unavailable or denied never accesses Turso',async()=>{
 let calls=0;const req=new Request('https://test.invalid/v1/wallet');
 const env={KIANI_QA_EDGE_LIMIT:{limit:async()=>({success:true})},get TURSO_URL(){calls++;throw Error('unexpected');}};
 assert.equal((await worker.fetch(req,env)).status,503);
 let response=()=>Response.json({allowed:false},{status:429});
 env.KIANI_QA_BUDGET={idFromName:name=>{assert.equal(name,'kiani-qa-global-v1');return name;},get:()=>({fetch:async()=>response()})};
 assert.equal((await worker.fetch(req,env)).status,429);
 response=()=>Response.json({allowed:false});assert.equal((await worker.fetch(req,env)).status,503);
 response=()=>{throw Error('storage unavailable');};assert.equal((await worker.fetch(req,env)).status,503);
 assert.equal(calls,0);
});

test('one private invocation exercises the Worker and Turso protocol through local SQLite', async t => {
 const db=new DatabaseSync(':memory:',{enableForeignKeyConstraints:false});
 t.after(()=>db.close());
 db.exec(readFileSync(new URL('./schema.sql',import.meta.url),'utf8'));
 let calls=0;
 const host='kiani-qa-edam-glitch.local-fixture.turso.io';
 t.mock.method(globalThis,'fetch',async(url,options)=>{
  assert.equal(url.href,`https://${host}/v3/pipeline`);
  assert.equal(options.redirect,'error');
  calls++;
  const [batch,close]=JSON.parse(options.body).requests;
  assert.equal(batch.type,'batch');
  assert.equal(close.type,'close');
  const step_results=[],step_errors=[];
  for(const {condition,stmt} of batch.batch.steps){
   if(condition&&step_results[condition.step]===null){
    step_results.push(null);step_errors.push(null);continue;
   }
   try{
    const prepared=db.prepare(stmt.sql);
    const args=(stmt.args??[]).map(({type,value})=>type==='integer'?Number(value):type==='null'?null:value);
    const returnsRows=prepared.columns().length>0;
    const rows=returnsRows?prepared.all(...args).map(row=>Object.values(row).map(value=>{
     if(value===null)return {type:'null'};
     return typeof value==='number'?{type:'integer',value:String(value)}:{type:'text',value};
    })):[];
    const affected_row_count=returnsRows?0:Number(prepared.run(...args).changes);
    step_results.push({rows,affected_row_count});step_errors.push(null);
   }catch{
    step_results.push(null);step_errors.push({message:'Local SQLite rejected the statement'});
   }
  }
  return Response.json({results:[
   {type:'ok',response:{type:'batch',result:{step_results,step_errors}}},
   {type:'ok',response:{type:'close'}}
  ]});
 });
 const budgetDb=new DatabaseSync(':memory:');
 t.after(()=>budgetDb.close());
 const object=new KianiQaBudget({storage:budgetStorage(budgetDb)});
 const edge={limit:async()=>({success:true})};
 const reservations=[];
 const budget={
  idFromName:name=>name,
  get:id=>({fetch:async(url,options)=>{
   reservations.push(id);
   return object.fetch(new Request(url,options));
  }})
 };
 const env={KIANI_QA_EDGE_LIMIT:edge,KIANI_QA_BUDGET:budget,KIANI_QA_HOST:host,
  TURSO_URL:`libsql://${host}`,TURSO_AUTH_TOKEN:'local-fixture',KIANI_RECOVERY_PEPPER:randomHex()};
 async function request(path,status,data,token){
  const headers={'Content-Type':'application/json','CF-Connecting-IP':'192.0.2.1'};
  if(token)headers.Authorization='Bearer '+token;
  const res=await worker.fetch(new Request('https://worker.invalid/v1/'+path,{
   method:data===undefined?'GET':'POST',headers,body:data===undefined?undefined:JSON.stringify(data)
  }),env);
  assert.equal(res.status,status,path);
  return res.json();
 }
 const accountId=randomHex(),keyId=randomHex(),secret=randomHex();
 const device=generateKeyPairSync('ec',{namedCurve:'prime256v1'});
 const publicKey=device.publicKey.export({type:'spki',format:'der'}).toString('hex');
 const scheduledTime=60_000,cron='1 0 * * *',runId=randomHex();
 const controller={scheduledTime,cron};
 const schedule={...controller,runId};
 const claimDb=new DatabaseSync(':memory:');
 t.after(()=>claimDb.close());
 const claimStorage=budgetStorage(claimDb);
 const operations={
  preflight:()=>env.KIANI_QA_HOST===host,
  claim:id=>claimPrivateRun(claimStorage,id),
  async exercise(){
    await request('enroll',201,{accountId,keyId,secret,publicKey,consent:'encrypted-sync-v1'});
    const {challenge}=await request('challenge',200,{accountId,keyId});
    const signature=sign('sha256',Buffer.from(challenge,'hex'),device.privateKey).toString('hex');
    const {token}=await request('login',200,{accountId,keyId,challenge,signature});
    await request('login',400,{accountId,keyId,challenge,signature});
    const encoder=new TextEncoder();
    const key=await crypto.subtle.generateKey({name:'AES-GCM',length:256},false,['encrypt','decrypt']);
    const iv=crypto.getRandomValues(new Uint8Array(12));
    const params={name:'AES-GCM',iv,additionalData:encoder.encode(`kiani-snapshot-v1:${accountId}:1`)};
    const progress=JSON.stringify({progress:{lesson:'qa-synthetic',completed:1},mochi:{energy:64}});
    const encrypted=await crypto.subtle.encrypt(params,key,encoder.encode(progress));
    const ciphertext=Buffer.concat([iv,Buffer.from(encrypted)]).toString('hex');
    assert.equal((await request('snapshot',200,{expectedRevision:0,ciphertext},token)).revision,1);
    const recovered=await request('recovery-preview',200,{accountId,secret});
    assert.equal(recovered.revision,1);
    const envelope=Buffer.from(recovered.ciphertext,'hex');
    const decrypted=await crypto.subtle.decrypt({...params,iv:envelope.subarray(0,12)},key,envelope.subarray(12));
    assert.equal(new TextDecoder().decode(decrypted),progress);
    await request('credit',400,{evidenceId:'qa-review'},token);
    db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(accountId,'qa-review','PASS_QUIZ','qa-synthetic','local-review');
    assert.equal((await request('claim',200,{},token)).balance,25);
    assert.equal((await request('claim',200,{},token)).balance,25);
    const buy={itemId:'fruta_lulo',operationId:'qa-buy'};
    assert.equal((await request('buy',200,buy,token)).balance,20);
    assert.equal((await request('buy',200,buy,token)).balance,20);
    const wallet=await request('wallet',200,undefined,token);
    assert.equal(wallet.stock.find(item=>item.id===buy.itemId).quantity,1);
    const next=generateKeyPairSync('ec',{namedCurve:'prime256v1'});
    const replacement=next.publicKey.export({type:'spki',format:'der'}).toString('hex');
    const recovery=await request('recover',200,{accountId,secret,newSecret:randomHex(),publicKey:replacement,expectedRevision:1});
    await request('wallet',401,undefined,token);
    assert.deepEqual(await request('snapshot',200,undefined,recovery.token),{revision:1,ciphertext});
    const consumption={itemId:buy.itemId,operationId:'12345678-1234-1234-1234-123456789abc'};
    await request('consume',200,consumption,recovery.token);
    await request('consume',200,consumption,recovery.token);
    const finalWallet=await request('wallet',200,undefined,recovery.token);
    assert.equal(finalWallet.balance,20);
    assert.equal(finalWallet.stock.find(item=>item.id===buy.itemId).quantity,0);
    assert.deepEqual(finalWallet.consumptions,[{item:buy.itemId,id:'consume:'+consumption.operationId}]);
   return true;
  },
  cleanup(){
   db.prepare('DELETE FROM accounts WHERE id=?').run(accountId);
   return db.prepare('SELECT id FROM accounts WHERE id=?').get(accountId)===undefined &&
    db.prepare('SELECT account_id FROM reviewed_study WHERE account_id=?').get(accountId)===undefined;
  }
 };
 assert.deepEqual(await runPrivateQa(controller,schedule,operations,scheduledTime),
  {status:'passed',exercisePassed:true,cleanupVerified:true});
 assert.deepEqual(await runPrivateQa(controller,schedule,operations,scheduledTime),
  {status:'already_claimed'});
 assert.ok(calls>reservations.length);
 assert.equal(reservations.length,18);
 assert.ok(reservations.every(id=>id==='kiani-qa-global-v1'));
 assert.equal(budgetDb.prepare('SELECT day_count FROM budget').get().day_count,18);
 assert.equal(db.prepare('PRAGMA foreign_keys').get().foreign_keys,1);
});

test('fixture cleanup removes only the synthetic account and activity and preserves shared budget counters', t => {
 const db=new DatabaseSync(':memory:');
 t.after(()=>db.close());
 db.exec(readFileSync(new URL('./schema.sql',import.meta.url),'utf8'));
 const synthetic={accountId:randomHex(),activityId:'qa-'+randomHex().slice(0,32)};
 const existing={accountId:randomHex(),activityId:'existing-lesson'};
 for(const actor of [synthetic,existing]){
  db.prepare('INSERT INTO accounts VALUES (?,1)').run(actor.accountId);
  db.prepare("INSERT INTO academic_bank VALUES (?, 'Math', 'lesson', '[{}]', 1, 2)").run(actor.activityId);
  db.prepare("INSERT INTO academic_sessions (account_id,id,activity_id,topic,kind,day,questions,expires_at) VALUES (?, 'session', ?, 'Math','lesson','1970-01-01','[{}]',2)").run(actor.accountId,actor.activityId);
  db.prepare("INSERT INTO academic_protections VALUES (?, 'session')").run(actor.accountId);
  db.prepare("INSERT INTO wallets VALUES (?, 0)").run(actor.accountId);
  db.prepare("INSERT INTO shop_stock VALUES (?, 'fruta_lulo', 1)").run(actor.accountId);
 }
 db.exec("INSERT INTO request_windows VALUES ('qa-global-hour:1', 18, 3600000)");
 const tables=['accounts','academic_sessions','academic_protections','wallets','shop_stock'];
 // Only use exact identifiers captured at fixture creation. Protections have no foreign key.
 assert.equal(db.prepare('PRAGMA foreign_keys').get().foreign_keys,1);
 db.exec('BEGIN IMMEDIATE');
 db.prepare('DELETE FROM academic_protections WHERE account_id=?').run(synthetic.accountId);
 db.prepare('DELETE FROM accounts WHERE id=?').run(synthetic.accountId);
 db.prepare('DELETE FROM academic_bank WHERE id=?').run(synthetic.activityId);
 for(const table of tables){
  const key=table==='accounts'?'id':'account_id';
  assert.equal(db.prepare(`SELECT ${key} AS owner FROM ${table}`).get().owner,existing.accountId);
  assert.equal(db.prepare(`SELECT count(*) AS count FROM ${table}`).get().count,1);
 }
 assert.deepEqual(db.prepare('SELECT id FROM academic_bank').all().map(row=>row.id),[existing.activityId]);
 assert.equal(db.prepare('SELECT hits FROM request_windows').get().hits,18);
 assert.deepEqual(db.prepare('PRAGMA foreign_key_check').all(),[]);
 db.exec('COMMIT');
});
