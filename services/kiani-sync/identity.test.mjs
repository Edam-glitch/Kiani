import test from 'node:test';
import assert from 'node:assert/strict';
import {generateKeyPairSync,sign,randomBytes,webcrypto} from 'node:crypto';
import {verifyDeviceChallenge,recoveryVerifier,randomHex} from './identity.mjs';
globalThis.crypto ??= webcrypto;
test('valid device signature accepted, altered challenge and foreign key rejected',async()=>{
 const {privateKey,publicKey}=generateKeyPairSync('ec',{namedCurve:'prime256v1'});
 const challenge=randomBytes(32);
 const signature=sign('sha256',challenge,privateKey);
 const spki=publicKey.export({type:'spki',format:'der'});
 assert.equal(await verifyDeviceChallenge(spki,challenge,signature),true);
 const altered=Buffer.from(challenge); altered[0]^=1;
 assert.equal(await verifyDeviceChallenge(spki,altered,signature),false);
 const foreign=generateKeyPairSync('ec',{namedCurve:'prime256v1'}).publicKey.export({type:'spki',format:'der'});
 assert.equal(await verifyDeviceChallenge(foreign,challenge,signature),false);
 assert.equal(await verifyDeviceChallenge(spki,challenge,Buffer.concat([signature,Buffer.from([0])])),false);
});
test('recovery verifier is account-bound and rejects malformed secrets',async()=>{
 const secret=randomHex(), account=randomHex(), pepper=randomHex();
 const verifier=await recoveryVerifier(secret,account,pepper);
 assert.equal(verifier.length,64);
 assert.equal(await recoveryVerifier(secret.toUpperCase().match(/.{8}/g).join('-'),account,pepper),verifier);
 assert.notEqual(await recoveryVerifier(secret,randomHex(),pepper),verifier);
 await assert.rejects(recoveryVerifier('123',account,pepper));
});
