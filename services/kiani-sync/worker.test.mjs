import test from 'node:test';
import assert from 'node:assert/strict';
import {DatabaseSync} from 'node:sqlite';
import {readFileSync} from 'node:fs';
import {generateKeyPairSync,sign,webcrypto} from 'node:crypto';
import worker,{createHandler,KianiQaBudget,QA_HOURLY_ADMISSIONS} from './worker.mjs';
import {randomHex} from './identity.mjs';
import {offers,rewards} from './catalog.mjs';
import {KianiQaBudget as TemporaryQaBudget,scheduledQa} from './qa/entry.mjs';
import {privateFixture} from './qa/exercise.mjs';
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
 const expected=JSON.parse(readFileSync(new URL('../../app/src/test/resources/kiani-shop-receipt.json',import.meta.url),'utf8'));
 const {db,request,enroll}=fixture(()=>expected.createdAt);
 try{
  const a=await enroll(),b=await enroll();
  assert.equal((await request('credit',{evidenceId:'review'},a.token)).status,400);
  db.prepare('INSERT INTO reviewed_study VALUES(?,?,?,?,?)').run(a.accountId,'review','PASS_QUIZ','lesson1','independent-review');
  const credit=()=>request('credit',{evidenceId:'review'},a.token);
  assert.equal((await credit()).body.balance,25);assert.equal((await credit()).body.balance,25);
  assert.equal((await request('credit',{evidenceId:'review'},b.token)).status,400);
  assert.equal((await request('buy',{itemId:'fruta_lulo',operationId:'first',price:0},a.token)).status,400);
  const buy=(id,op)=>request('buy',{itemId:id,operationId:op},a.token);
  for(let attempt=0;attempt<2;attempt++){
   const wallet=(await buy('fruta_lulo','first')).body;
   assert.equal(wallet.balance,expected.balanceAfter);
   assert.deepEqual(wallet.ledger.filter(row=>row.kind==='spend'),[expected]);
   assert.deepEqual(wallet.stock,[{id:expected.item,quantity:1}]);
  }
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
test('successful login cleans at most 32 expired sessions and challenges, including for another account, and preserves active records',async()=>{
 const now=1700000000000;
 const {db,enroll,login}=fixture(()=>now);
 try{
  const a=await enroll(), other=await enroll();
  const insertSession=db.prepare('INSERT INTO auth_sessions VALUES(?,?,?,?)');
  const insertChallenge=db.prepare('INSERT INTO auth_challenges VALUES(?,?,?,?)');
  for(let i=0;i<40;i++){
   insertSession.run('expired-session-'+i,other.accountId,other.keyId,now-1);
   insertChallenge.run('expired-challenge-'+i,other.accountId,other.keyId,now);
  }
  insertChallenge.run('active-challenge',a.accountId,a.keyId,now+60000);
  const token=await login(a.accountId,a.keyId,a.d);
  assert.ok(token);
  assert.equal(db.prepare('SELECT count(*) AS n FROM auth_sessions WHERE expires_at<=?').get(now).n,8);
  assert.equal(db.prepare('SELECT count(*) AS n FROM auth_challenges WHERE expires_at<=?').get(now).n,8);
  assert.equal(db.prepare('SELECT count(*) AS n FROM auth_sessions WHERE expires_at>?').get(now).n,3);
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

test('temporary scheduled Worker exercises an isolated fixture and retains unrelated expired rows', async t => {
 const db=new DatabaseSync(':memory:',{enableForeignKeyConstraints:false});
 t.after(()=>db.close());
 db.exec(readFileSync(new URL('./schema.sql',import.meta.url),'utf8'));
 let calls=0;
 const host='kiani-qa-edam-glitch.aws-sa-east-1.turso.io';
 let failPurchase=false;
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
    if(failPurchase&&stmt.sql.startsWith('INSERT INTO wallet_operations VALUES('))throw Error('Injected outage');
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
 const scheduledTime=Date.UTC(2026,11,12,8,0),cron='0 8 12 12 *';
 t.mock.method(Date,'now',()=>scheduledTime+500);
 const account=randomHex(),key=randomHex();
 db.prepare('INSERT INTO accounts VALUES (?,1)').run(account);
 db.prepare("INSERT INTO device_keys VALUES (?,?,'existing',NULL)").run(account,key);
 db.prepare("INSERT INTO auth_sessions VALUES ('old-session',?,?,1)").run(account,key);
 db.prepare("INSERT INTO auth_challenges VALUES ('old-challenge',?,?,1)").run(account,key);
 db.exec("INSERT INTO request_windows VALUES ('old-window',8,1)");
 db.prepare('INSERT INTO request_windows VALUES (?,9,?)')
  .run('qa-global-hour:'+Math.floor(scheduledTime/3600000),scheduledTime+60000);
 const unrelated=()=>({
  sessions:db.prepare('SELECT * FROM auth_sessions WHERE account_id=?').all(account),
  challenges:db.prepare('SELECT * FROM auth_challenges WHERE account_id=?').all(account),
  windows:db.prepare("SELECT * FROM request_windows WHERE bucket NOT LIKE 'qa:%' ORDER BY bucket").all()
 });
 const before=unrelated();
 const stores=new Map();
 let edgeCalls=0;
 const env={KIANI_QA_EDGE_LIMIT:{limit:async()=>{edgeCalls++;return {success:true};}},
  KIANI_QA_HOST:host,TURSO_URL:`libsql://${host}`,TURSO_AUTH_TOKEN:'fixture-only',
  KIANI_RECOVERY_PEPPER:randomHex(),KIANI_PRIVATE_QA_RUN_ID:randomHex(),
  KIANI_PRIVATE_QA_CRON:cron,KIANI_PRIVATE_QA_SCHEDULED_TIME:String(scheduledTime)};
 env.KIANI_QA_BUDGET={
  idFromName:name=>name,
  get(id){
   if(!stores.has(id)){
    const store=new DatabaseSync(':memory:');t.after(()=>store.close());
    stores.set(id,store);
   }
   const object=new TemporaryQaBudget({id,storage:budgetStorage(stores.get(id))},env);
   return {fetch:(url,options)=>object.fetch(new Request(url,options))};
  }
 };
 const controller={scheduledTime,cron};
 assert.equal((await scheduledQa(controller,{...env,KIANI_QA_HOST:'incorrect.invalid'})).status,'preflight_failed');
 assert.equal(calls,0);
 const racing=await Promise.all([scheduledQa(controller,env),scheduledQa(controller,env)]);
 assert.deepEqual(racing.map(result=>result.status).sort(),['already_claimed','passed']);
 const completed=racing.find(result=>result.status==='passed');
 assert.equal(completed.cleanupVerified,true);
 assert.equal(completed.requests,28);
 assert.equal(edgeCalls,completed.requests);
 assert.equal(stores.get('kiani-qa-global-v1').prepare('SELECT day_count FROM budget').get().day_count,completed.requests);
 assert.deepEqual(unrelated(),before);
 assert.equal(db.prepare('SELECT count(*) AS n FROM accounts').get().n,1);
 assert.equal(db.prepare('SELECT count(*) AS n FROM academic_bank').get().n,0);
 assert.equal(db.prepare("SELECT count(*) AS n FROM request_windows WHERE bucket LIKE 'qa:%'").get().n,0);
 assert.equal(db.prepare('PRAGMA foreign_keys').get().foreign_keys,1);

 // Rehearse removing the temporary trigger configuration, then a separately approved failed run.
 assert.equal((await scheduledQa(controller,{...env,KIANI_PRIVATE_QA_CRON:''})).status,'ignored');
 env.KIANI_PRIVATE_QA_RUN_ID=randomHex();
 failPurchase=true;
 const partial=await scheduledQa(controller,env);
 assert.equal(partial.status,'failed');
 assert.equal(partial.cleanupVerified,true);
 assert.deepEqual(unrelated(),before);
 assert.equal(db.prepare('SELECT count(*) AS n FROM accounts').get().n,1);
 assert.equal(db.prepare('SELECT count(*) AS n FROM academic_bank').get().n,0);
 assert.equal(db.prepare("SELECT count(*) AS n FROM request_windows WHERE bucket LIKE 'qa:%'").get().n,0);

 env.KIANI_PRIVATE_QA_RUN_ID=randomHex();
 const collision=(await privateFixture(env.KIANI_PRIVATE_QA_RUN_ID)).accounts[0];
 db.prepare('INSERT INTO accounts VALUES (?,1)').run(collision);
 const requestsBeforeCollision=edgeCalls;
 assert.equal((await scheduledQa(controller,env)).status,'preflight_failed');
 assert.equal(edgeCalls,requestsBeforeCollision);
 assert.equal(db.prepare('SELECT id FROM accounts WHERE id=?').get(collision).id,collision);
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
