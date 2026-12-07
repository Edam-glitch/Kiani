// execute is the server-only Turso transport. Recovery requires a transactional batch.
const changed = r => r.affected_row_count === 1;
const unhex = s => Uint8Array.from(s.match(/../g), x=>parseInt(x,16));
const hex = b => Array.from(b,x=>x.toString(16).padStart(2,'0')).join('');
export function createAuthStore(execute, batch) {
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
  return changed(await execute('INSERT INTO auth_sessions(hash,account_id,key_id,expires_at) SELECT ?,account_id,key_id,? FROM device_keys WHERE account_id=? AND key_id=? AND revoked_at IS NULL',[hash,expiresAt,accountId,keyId]));
 },
 async findActiveSession(hash,now) {
  const r=await execute('SELECT s.account_id,s.key_id FROM auth_sessions s JOIN device_keys d ON d.key_id=s.key_id AND d.account_id=s.account_id WHERE s.hash=? AND s.expires_at>? AND d.revoked_at IS NULL',[hash,now]);
  return r.rows.length ? {accountId:r.rows[0][0].value,keyId:r.rows[0][1].value} : null;
 },
 async rotateRecovery({accountId,oldVerifier,newVerifier,keyId,newPublicKey,now}) {
  // Batch must guarantee rollback on any failed statement and return per-step results.
  const results=await batch([
   {sql:'UPDATE recovery_keys SET verifier=?,rotated_at=? WHERE account_id=? AND verifier=?',args:[newVerifier,now,accountId,oldVerifier]},
   {sql:'INSERT INTO device_keys(account_id,key_id,public_key) SELECT ?,?,? WHERE changes()=1',args:[accountId,keyId,hex(newPublicKey)]},
   {sql:'UPDATE device_keys SET revoked_at=? WHERE account_id=? AND key_id<>? AND revoked_at IS NULL AND EXISTS (SELECT 1 FROM device_keys WHERE account_id=? AND key_id=?)',args:[now,accountId,keyId,accountId,keyId]}
  ]);
  return changed(results[0]) && changed(results[1]);
 }
 };
}
