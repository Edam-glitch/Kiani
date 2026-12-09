import {randomHex,recoveryVerifier,verifyDeviceChallenge} from './identity.mjs';
const hex = x => typeof x === 'string' && /^[0-9a-f]{64}$/.test(x);
const bytes = x => Uint8Array.from(x.match(/../g),v=>parseInt(v,16));
async function digest(x) {
 return Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',bytes(x))),b=>b.toString(16).padStart(2,'0')).join('');
}
// Store operations must be atomic and durable; never use an in-memory store in production.
export function createAuth(store, pepper, now=()=>Date.now()) {
 if(!hex(pepper)) throw new Error('Missing recovery pepper');
 async function session(accountId,keyId) {
  const token=randomHex();
  const expiresAt=now()+3600000;
  if(!await store.issueSessionIfActive({accountId,keyId,hash:await digest(token),expiresAt})) throw new Error('Unauthorized');
  return {token,expiresAt};
 }
 return {
  async challenge(accountId,keyId) {
   if(!hex(accountId)||!hex(keyId)) throw new Error('Unauthorized');
   const value=randomHex();
   if(!await store.createChallengeIfActive({accountId,keyId,value,expiresAt:now()+60000})) throw new Error('Unauthorized');
   return value;
  },
  async login(accountId,keyId,value,signature) {
   if(![accountId,keyId,value].every(hex)) throw new Error('Unauthorized');
   const key=await store.consumeChallenge({accountId,keyId,value,now:now()});
   if(!key || !await verifyDeviceChallenge(key,bytes(value),signature)) throw new Error('Unauthorized');
   return session(accountId,keyId);
  },
  async authenticate(token) {
   if(!hex(token)) return null;
   return store.findActiveSession(await digest(token),now());
  },
  async recover(accountId,secret,newSecret,newPublicKey,expectedRevision) {
   if(!hex(accountId)||!(newPublicKey instanceof Uint8Array)) throw new Error('Unauthorized');
   await crypto.subtle.importKey('spki',newPublicKey,{name:'ECDSA',namedCurve:'P-256'},false,['verify']);
   const oldVerifier=await recoveryVerifier(secret,accountId,pepper);
   const newVerifier=await recoveryVerifier(newSecret,accountId,pepper);
   if(oldVerifier===newVerifier) throw new Error('Unauthorized');
   let keyId=randomHex();
   // On an uncertain outcome, the current new secret, public key and snapshot revision
   // must all match. A stale old secret alone never authorizes a retry.
   try{
    if(!await store.rotateRecovery({accountId,oldVerifier,newVerifier,keyId,newPublicKey,now:now(),expectedRevision})) throw new Error('Unauthorized');
   }catch(error){
    if(!Number.isSafeInteger(expectedRevision)||expectedRevision<1)throw error;
    const existing=await store.findRecoveredDevice({accountId,newVerifier,newPublicKey,expectedRevision});
    if(!existing)throw error;
    keyId=existing;
   }
   return {keyId,...await session(accountId,keyId)};
  }
 };
}
