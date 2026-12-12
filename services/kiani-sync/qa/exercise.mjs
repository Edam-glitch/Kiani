import {randomHex, derToRaw} from '../identity.mjs';

const encoder = new TextEncoder();
const hex = data => Array.from(new Uint8Array(data), value => value.toString(16).padStart(2, '0')).join('');
const bytes = value => Uint8Array.from(value.match(/../g), pair => parseInt(pair, 16));

export async function privateFixture(runId) {
    const digest = async label => hex(await crypto.subtle.digest('SHA-256', encoder.encode(`kiani-private-qa:${runId}:${label}`)));
    const [student, control, activity] = await Promise.all(['student', 'control', 'activity'].map(digest));
    return {accounts: [student, control], activityId: 'qa_' + activity.slice(0, 48)};
}

function derSignature(rawBuffer) {
    const raw = new Uint8Array(rawBuffer);
    const integers = [raw.subarray(0, 32), raw.subarray(32)].map(part => {
        const first = part.findIndex(byte => byte !== 0);
        const value = part.slice(first === -1 ? part.length - 1 : first);
        return [2, value.length + (value[0] >= 128 ? 1 : 0), ...(value[0] >= 128 ? [0] : []), ...value];
    }).flat();
    const der = Uint8Array.from([48, integers.length, ...integers]);
    // Verify that the same encoding accepted by Android-facing auth round-trips.
    if (hex(derToRaw(der)) !== hex(raw)) throw Error('QA signature encoding');
    return hex(der);
}

export async function exerciseFixture(request, admit, {accounts, activityId}) {
    function require(ok) { if (!ok) throw Error('Private QA expectation failed'); }
    async function device() {
        const key = await crypto.subtle.generateKey({name: 'ECDSA', namedCurve: 'P-256'}, true, ['sign', 'verify']);
        return {privateKey: key.privateKey, publicKey: hex(await crypto.subtle.exportKey('spki', key.publicKey))};
    }
    async function enroll(accountId) {
        const {privateKey, publicKey} = await device();
        const keyId = randomHex(), secret = randomHex();
        await request('enroll', 201, {accountId, keyId, publicKey, secret, consent: 'encrypted-sync-v1'});
        const {challenge} = await request('challenge', 200, {accountId, keyId});
        const signature = derSignature(await crypto.subtle.sign({name: 'ECDSA', hash: 'SHA-256'}, privateKey, bytes(challenge)));
        const login = {accountId, keyId, challenge, signature};
        const {token} = await request('login', 200, login);
        return {accountId, keyId, secret, token, login};
    }
    const a = await enroll(accounts[0]);
    const b = await enroll(accounts[1]);
    await request('login', 400, a.login);

    const dataKey = await crypto.subtle.generateKey({name: 'AES-GCM', length: 256}, false, ['encrypt', 'decrypt']);
    const plaintext = JSON.stringify({progress: {lesson: activityId, completed: true}, mochi: {energy: 64}});
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const additionalData = encoder.encode(`kiani-snapshot-v1:${a.accountId}:1`);
    const encrypted = new Uint8Array(await crypto.subtle.encrypt({name: 'AES-GCM', iv, additionalData}, dataKey, encoder.encode(plaintext)));
    const ciphertext = hex(Uint8Array.from([...iv, ...encrypted]));
    const snapshot = {expectedRevision: 0, ciphertext};
    require((await request('snapshot', 200, snapshot, a.token)).revision === 1);
    require((await request('snapshot', 200, snapshot, a.token)).revision === 1);
    await request('snapshot', 409, {...snapshot, ciphertext: 'ab'.repeat(48)}, a.token);
    require((await request('snapshot', 200, undefined, b.token)).revision === 0);
    await request('recovery-preview', 400, {accountId: a.accountId, secret: b.secret});
    const recreated = await request('recovery-preview', 200, {accountId: a.accountId, secret: a.secret});
    require(recreated.revision === 1 && recreated.ciphertext === ciphertext);
    const blob = bytes(recreated.ciphertext);
    const recovered = await crypto.subtle.decrypt({name: 'AES-GCM', iv: blob.subarray(0, 12), additionalData}, dataKey, blob.subarray(12));
    require(new TextDecoder().decode(recovered) === plaintext);
    const replacement = await device();
    const recovery = await request('recover', 200, {accountId: a.accountId, secret: a.secret,
        newSecret: randomHex(), publicKey: replacement.publicKey, expectedRevision: 1});
    await request('wallet', 401, undefined, a.token);
    await request('challenge', 400, {accountId: a.accountId, keyId: a.keyId});
    require((await request('snapshot', 200, undefined, recovery.token)).ciphertext === ciphertext);

    await admit(a.accountId);
    await request('academic/start', 400, {activityId}, b.token);
    const lesson = await request('academic/start', 200, {activityId}, recovery.token);
    require(lesson.questions.length === 1 && !('correct' in lesson.questions[0]));
    const submission = {sessionId: lesson.sessionId, answers: [0]};
    const score = await request('academic/submit', 200, submission, recovery.token);
    const repeated = await request('academic/submit', 200, submission, recovery.token);
    require(score.score === 100 && score.passed && score.xp > 0 && repeated.xp === score.xp);
    const wallet = await request('claim', 200, {}, recovery.token);
    const claimed = await request('claim', 200, {}, recovery.token);
    require(wallet.balance > 5 && claimed.balance === wallet.balance && claimed.ledger.length === wallet.ledger.length);
    const buy = {itemId: 'fruta_lulo', operationId: 'private-qa-buy'};
    const bought = await request('buy', 200, buy, recovery.token);
    const duplicate = await request('buy', 200, buy, recovery.token);
    require(bought.balance === claimed.balance - 5 && duplicate.balance === bought.balance);
    const consume = {...buy, operationId: crypto.randomUUID()};
    await request('consume', 200, consume, recovery.token);
    const final = await request('consume', 200, consume, recovery.token);
    require(final.consumptionCount === 1 && final.stock.find(item => item.id === buy.itemId)?.quantity === 0);
    require((await request('wallet', 200, undefined, b.token)).balance === 0);
    return true;
}
