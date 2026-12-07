// Cloudflare Workers compatible Web Crypto primitives. No public endpoint yet.
const encoder = new TextEncoder();
export function randomHex() {
  return Array.from(crypto.getRandomValues(new Uint8Array(32)), b => b.toString(16).padStart(2,'0')).join('');
}
export async function recoveryVerifier(secret, accountId, pepper) {
  const normalized = secret.replace(/[-\s]/g,'').toLowerCase();
  if (!/^[0-9a-f]{64}$/.test(normalized) || !/^[0-9a-f]{64}$/.test(accountId) ||
      !/^[0-9a-f]{64}$/.test(pepper)) throw new Error('Invalid recovery material');
  const key = await crypto.subtle.importKey('raw',encoder.encode(pepper),{name:'HMAC',hash:'SHA-256'},false,['sign']);
  return Array.from(new Uint8Array(await crypto.subtle.sign('HMAC',key,encoder.encode('kiani-recovery-v1:'+accountId+':'+normalized))),b=>b.toString(16).padStart(2,'0')).join('');
}
// Android ECDSA signatures are ASN.1 DER; Web Crypto expects 64-byte raw r||s.
export function derToRaw(der) {
  if (!(der instanceof Uint8Array) || der.length < 8 || der.length > 72 || der[0] !== 48 || der[1] !== der.length-2) throw new Error('Invalid signature');
  let offset=2;
  const out=new Uint8Array(64);
  for(let i=0;i<2;i++){
    if(der[offset++]!==2) throw new Error('Invalid integer');
    const n=der[offset++];
    if(!n || n>33 || offset+n>der.length) throw new Error('Invalid integer length');
    let part=der.slice(offset,offset+n); offset+=n;
    if(part[0]&128 || (part.length>1 && part[0]===0 && !(part[1]&128))) throw new Error('Invalid integer encoding');
    if(part[0]===0) part=part.slice(1);
    if(part.length>32) throw new Error('Invalid integer size');
    out.set(part,i*32+32-part.length);
  }
  if(offset!==der.length) throw new Error('Trailing signature data');
  return out;
}
export async function verifyDeviceChallenge(spki, challenge, derSignature) {
  if (!(challenge instanceof Uint8Array) || challenge.length!==32) return false;
  try {
    const key=await crypto.subtle.importKey('spki',spki,{name:'ECDSA',namedCurve:'P-256'},false,['verify']);
    return await crypto.subtle.verify({name:'ECDSA',hash:'SHA-256'},key,derToRaw(derSignature),challenge);
  } catch { return false; }
}
// Gateway must atomically consume challenges, bind them to account/device/action,
// rate-limit recovery, and rotate recovery secrets before issuing sessions.
