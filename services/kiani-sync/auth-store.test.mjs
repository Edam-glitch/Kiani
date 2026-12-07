import test from 'node:test';
import assert from 'node:assert/strict';
import {createAuthStore} from './auth-store.mjs';
test('session lookup requires active device and expiration',async()=>{
 const store=createAuthStore(async(sql,args)=>{
  assert.match(sql,/d.account_id=s.account_id/);
  assert.match(sql,/s.expires_at>\?/);
  assert.match(sql,/d.revoked_at IS NULL/);
  assert.deepEqual(args,['hash',100]);
  return {rows:[]};
 });
 assert.equal(await store.findActiveSession('hash',100),null);
});
test('consumed or foreign challenge cannot return a key',async()=>{
 let calls=0;
 const store=createAuthStore(async(sql,args)=>{
  calls++;
  assert.match(sql,/DELETE FROM auth_challenges/);
  assert.deepEqual(args,['v','a','k',100,'a','k']);
  return {rows:[]};
 });
 assert.equal(await store.consumeChallenge({accountId:'a',keyId:'k',value:'v',now:100}),null);
 assert.equal(calls,1);
});
test('recovery uses one atomic statement and propagates rejection',async()=>{
 const input={accountId:'a',oldVerifier:'old',newVerifier:'new',keyId:'k',newPublicKey:new Uint8Array([1]),now:100};
 const store=createAuthStore(async(sql,args)=>{
  assert.match(sql,/INSERT INTO recovery_operations/);
  assert.deepEqual(args,['k','a','old','new','01',100]);
  return {};
 });
 assert.equal(await store.rotateRecovery(input),true);
 await assert.rejects(createAuthStore(async()=>{throw new Error('Rejected')}).rotateRecovery(input));
});
