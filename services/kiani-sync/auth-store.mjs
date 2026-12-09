// execute is the server-only Turso transport. Recovery requires a transactional batch.
const changed = r => r.affected_row_count === 1;
const unhex = s => Uint8Array.from(s.match(/../g), x=>parseInt(x,16));
const hex = b => Array.from(b,x=>x.toString(16).padStart(2,'0')).join('');
export function createAuthStore(execute) {
 return {
 async createChallengeIfActive({accountId,keyId,value,expiresAt}) {
  return changed(await execute('INSERT INTO auth_challenges(value,account_id,key_id,expires_at) SELECT ?,account_id,key_id,? FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL',[value,expiresAt,accountId,keyId]));
 },
 async consumeChallenge({accountId,keyId,value,now}) {
  const r=await execute('DELETE FROM auth_challenges WHERE value=? AND account_id=? AND key_id=? AND expires_at>? AND EXISTS (SELECT 1 FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL) RETURNING key_id',[value,accountId,keyId,now,accountId,keyId]);
  if(!r.rows.length) return null;
  const k=await execute('SELECT public_key FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL',[accountId,keyId]);
  return k.rows.length ? unhex(k.rows[0][0].value) : null;
 },
 async issueSessionIfActive({accountId,keyId,hash,expiresAt}) {
  const issued=changed(await execute('INSERT INTO auth_sessions(hash,account_id,key_id,expires_at) SELECT ?,account_id,key_id,? FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL',[hash,expiresAt,accountId,keyId]));
  if(issued){
   // Successful signed login or recovery only; bound each cleanup to 32 rows.
   const now=expiresAt-3600000;
   try{
    await execute('DELETE FROM auth_sessions WHERE hash IN (SELECT hash FROM auth_sessions WHERE expires_at<=? ORDER BY expires_at LIMIT 32)',[now]);
    await execute('DELETE FROM auth_challenges WHERE value IN (SELECT value FROM auth_challenges WHERE expires_at<=? ORDER BY expires_at LIMIT 32)',[now]);
   }catch(_){ /* maintenance must not invalidate an already issued session */ }
  }
  return issued;
 },
 async findActiveSession(hash,now) {
  const r=await execute('SELECT s.account_id,s.key_id FROM auth_sessions s JOIN device_keys d ON d.key_id=s.key_id AND d.account_id=s.account_id WHERE s.hash=? AND s.expires_at>? AND d.revoked_at IS NULL',[hash,now]);
  return r.rows.length ? {accountId:r.rows[0][0].value,keyId:r.rows[0][1].value} : null;
 },
 async findRecoveredDevice({accountId,newVerifier,newPublicKey,expectedRevision}) {
  const r=await execute('SELECT d.key_id FROM device_keys d JOIN recovery_keys r ON r.account_id=d.account_id JOIN snapshots s ON s.account_id=d.account_id WHERE d.account_id=? AND r.verifier=? AND d.public_key=? AND d.revoked_at IS NULL AND s.revision=? LIMIT 2',[accountId,newVerifier,hex(newPublicKey),expectedRevision]);
  return r.rows.length===1?r.rows[0][0].value:null;
 },
 async rotateRecovery({accountId,oldVerifier,newVerifier,keyId,newPublicKey,now,expectedRevision}) {
  const params=[keyId,accountId,oldVerifier,newVerifier,hex(newPublicKey),now];
  if(expectedRevision!==undefined){
   const result=await execute('INSERT INTO recovery_operations(key_id,account_id,old_verifier,new_verifier,public_key,created_at) SELECT ?,?,?,?,?,? WHERE EXISTS(SELECT 1 FROM snapshots WHERE account_id=? AND revision=?)',[...params,accountId,expectedRevision]);
   return changed(result);
  }
  // Retained internal interface for schema regression tests; public Worker always supplies a revision.
  await execute('INSERT INTO recovery_operations(key_id,account_id,old_verifier,new_verifier,public_key,created_at) VALUES(?,?,?,?,?,?)',params);
  return true;
 }
 };
}
