import {randomHex} from './identity.mjs';
const id=x=>typeof x==='string'&&/^[A-Za-z0-9_-]{1,64}$/.test(x);
const exact=(b,keys)=>Object.keys(b).length===keys.length&&keys.every(k=>Object.hasOwn(b,k));
const row=r=>r.rows[0]?.map(x=>x.value);
const active='EXISTS(SELECT 1 FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL) AND EXISTS(SELECT 1 FROM academic_access WHERE account_id=? AND expires_at>?)';
const questions=raw=>{
 if(typeof raw!=='string'||raw.length>400000)throw Error('Invalid bank');
 const q=JSON.parse(raw);
 if(!Array.isArray(q)||q.length<1||q.length>20||q.some(x=>!x||typeof x!=='object'||Array.isArray(x)||typeof x.prompt!=='string'||x.prompt.length>600||!Array.isArray(x.choices)||x.choices.length<2||x.choices.length>6||x.choices.some(c=>typeof c!=='string'||c.length>300)||new Set(x.choices).size!==x.choices.length||!Number.isInteger(x.correct)||x.correct<0||x.correct>=x.choices.length||typeof x.hint!=='string'||x.hint.length>600))throw Error('Invalid bank');
 return q;
};
export async function academic(execute,session,path,b,now){
 const a=session.accountId,k=session.keyId,guard=[a,k,a,now],day=new Date(now).toISOString().slice(0,10);
 const admitted=await execute('SELECT 1 WHERE '+active,guard);if(!admitted.rows.length)throw Error('Unauthorized');
 if(path==='academic/catalog'){
  if(!exact(b,[]))throw Error('Input');
  const r=await execute("SELECT id,topic,kind FROM academic_bank WHERE opens_at<=? AND closes_at>? AND (kind!='special' OR EXISTS(SELECT 1 FROM shop_stock WHERE account_id=? AND item_id='ventaja_mision_especial' AND quantity>0)) AND "+active+" ORDER BY id LIMIT 100",[now,now,a,...guard]);
  return {activities:r.rows.map(x=>{const [id,topic,kind]=x.map(y=>y.value);return {id,topic,kind};})};
 }
 const get=async sid=>row(await execute('SELECT id,activity_id,questions,expires_at,answers,score,xp_awarded FROM academic_sessions WHERE account_id=? AND id=? AND '+active,[a,sid,...guard]));
 if(path==='academic/start'){
  if(!exact(b,['activityId'])||!id(b.activityId))throw Error('Input');
  const def=row(await execute('SELECT topic,kind,questions,closes_at FROM academic_bank WHERE id=? AND opens_at<=? AND closes_at>?',[b.activityId,now,now]));
  if(!def)throw Error('Unavailable');questions(def[2]);
  const sid=randomHex(),expires=Math.min(now+30*60*1000,Date.parse(day)+86400000,Number(def[3]));
  await execute(`INSERT OR IGNORE INTO academic_sessions(account_id,id,activity_id,topic,kind,day,questions,expires_at)
 SELECT ?,?,id,topic,kind,?,questions,? FROM academic_bank WHERE id=? AND opens_at<=? AND closes_at>? AND questions=? AND closes_at=? AND `+active+
 ` AND (SELECT COUNT(*) FROM academic_sessions WHERE account_id=? AND day=?)<10
 AND (kind!='special' OR EXISTS(SELECT 1 FROM shop_stock WHERE account_id=? AND item_id='ventaja_mision_especial' AND quantity>0))
 AND (kind!='recall' OR EXISTS(SELECT 1 FROM academic_sessions s WHERE s.account_id=? AND s.topic=academic_bank.topic AND s.kind='lesson' AND s.score>=60 AND s.day<=date(?,'-7 day')))`,
 [a,sid,day,expires,b.activityId,now,now,def[2],Number(def[3]),...guard,a,day,a,a,day]);
  const s=row(await execute('SELECT id,activity_id,questions,expires_at,answers,score,xp_awarded FROM academic_sessions WHERE account_id=? AND activity_id=? AND day=? AND '+active,[a,b.activityId,day,...guard]));
  if(!s||Number(s[3])<=now&&!s[4])throw Error('Unavailable');
  return {sessionId:s[0],activityId:s[1],expiresAt:Number(s[3]),questions:questions(s[2]).map(({prompt,choices})=>({prompt,choices})),submitted:s[4]!=null,...(s[4]!=null?{result:{score:Number(s[5]),passed:Number(s[5])>=60,xp:Number(s[6])}}:{})};
 }
 if(!id(b.sessionId))throw Error('Input');
 const s=await get(b.sessionId);if(!s)throw Error('Missing');
 if(path==='academic/hint'){
  if(!exact(b,['sessionId','index'])||!Number.isInteger(b.index)||b.index<0||b.index>=questions(s[2]).length)throw Error('Input');
  await execute('INSERT INTO academic_hint_ops VALUES(?,?,?,?,?)',[a,k,b.sessionId,b.index,now]);
  return {hint:questions(s[2])[b.index].hint};
 }
 if(path==='academic/submit'){
  if(!exact(b,['sessionId','answers'])||!Array.isArray(b.answers)||b.answers.length!==questions(s[2]).length||b.answers.some((x,i)=>!Number.isInteger(x)||x<0||x>=questions(s[2])[i].choices.length))throw Error('Input');
  const encoded=JSON.stringify(b.answers);
  if(s[4]==null){try{await execute('INSERT INTO academic_submit_ops VALUES(?,?,?,?,?)',[a,k,b.sessionId,encoded,now]);}catch(e){if((await get(b.sessionId))?.[4]!==encoded)throw e;}}
  const result=await get(b.sessionId);if(!result||result[4]!==encoded)throw Error('Conflict');
  return {score:Number(result[5]),passed:Number(result[5])>=60,xp:Number(result[6])};
 }
 throw Error('Unknown route');
}
