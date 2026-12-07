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
test('recovery requires successful compare-and-swap and new device insertion',async()=>{
 const input={accountId:'a',oldVerifier:'old',newVerifier:'new',keyId:'k',newPublicKey:new Uint8Array([1]),now:100};
 for(const count of [0,1]){
  const store=createAuthStore(null,async steps=>{
   assert.equal(steps.length,3);
   assert.match(steps[0].sql,/WHERE account_id=\? AND verifier=\?/);
   assert.match(steps[1].sql,/WHERE changes\(\)=1/);
   return [{affected_row_count:count},{affected_row_count:count},{affected_row_count:0}];
  });
  assert.equal(await store.rotateRecovery(input),count===1);
 }
});
