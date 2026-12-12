// Temporary entrypoint for kiani-sync-qa only. The normal Wrangler entry remains worker.mjs.
import worker, {createHandler, KianiQaBudget as Budget} from '../worker.mjs';
import {createTursoTransport} from '../turso.mjs';
import {claimPrivateRun, runPrivateQa} from './private-run.mjs';
import {exerciseFixture, privateFixture} from './exercise.mjs';
import {privateScope} from './scope.mjs';

const qaHost = 'kiani-qa-edam-glitch.aws-sa-east-1.turso.io';
const controlHost = 'kiani-private-qa.invalid';
const runIdPattern = /^[a-f0-9]{64}$/;
const fixturePaths = new Set(['enroll', 'challenge', 'login', 'snapshot', 'recovery-preview', 'recover',
    'wallet', 'academic/start', 'academic/submit', 'claim', 'buy', 'consume']);

function config(env) {
    return {runId: env.KIANI_PRIVATE_QA_RUN_ID, cron: env.KIANI_PRIVATE_QA_CRON,
        scheduledTime: Number(env.KIANI_PRIVATE_QA_SCHEDULED_TIME)};
}

function transport(env) {
    if (env.KIANI_QA_HOST !== qaHost) throw Error('Private QA destination mismatch');
    return createTursoTransport(env);
}

export class KianiQaBudget extends Budget {
    constructor(ctx, env) {
        super(ctx);
        this.objectId = ctx.id.toString();
        this.env = env;
    }

    async fetch(request) {
        const url = new URL(request.url);
        if (url.hostname !== controlHost) return super.fetch(request);
        try {
            const env = this.env;
            const {runId, scheduledTime} = config(env);
            if (!runIdPattern.test(runId) || !Number.isSafeInteger(scheduledTime) || scheduledTime % 60_000 !== 0 ||
                this.objectId !== env.KIANI_QA_BUDGET.idFromName('qa-run:' + runId).toString() ||
                Date.now() < scheduledTime || Date.now() >= scheduledTime + 300_000 ||
                url.search || request.method !== 'POST') {
                return new Response(null, {status: 404});
            }
            if (url.pathname === '/claim') {
                return Response.json({claimed: claimPrivateRun(this.storage, runId)});
            }

            // A duplicate arriving after the first write should still be rejected by
            // the claim, even if the original run has already created its fixtures.
            const claimsPresent = Array.from(this.storage.sql.exec(
                "SELECT 1 FROM sqlite_schema WHERE type='table' AND name='qa_run_claims'"
            )).length === 1;
            const claimed = claimsPresent && Array.from(this.storage.sql.exec(
                'SELECT id FROM qa_run_claims WHERE id=?', runId
            )).length === 1;
            if (url.pathname === '/preflight' && claimed) return Response.json({ok: true});
            const fixture = await privateFixture(runId);
            const execute = transport(env);
            const scoped = privateScope(execute, runId, fixture.accounts, fixture.activityId);
            if (url.pathname === '/preflight') {
                const compatible = await execute("SELECT count(*) FROM sqlite_schema WHERE type='trigger' AND name IN ('recover_account_atomic','wallet_operation_atomic','academic_submit_atomic')");
                return Response.json({ok: Number(compatible.rows[0]?.[0]?.value) === 3 && await scoped.empty()});
            }
            if (!claimed) return new Response(null, {status: 403});
            if (url.pathname === '/cleanup') return Response.json({ok: await scoped.cleanup()});
            if (url.pathname === '/admit') {
                await scoped.admit(fixture.accounts[0], scheduledTime - 1000, scheduledTime + 600_000);
                return Response.json({ok: true});
            }
            const path = url.pathname.slice('/action/'.length);
            if (!url.pathname.startsWith('/action/') || !fixturePaths.has(path)) return new Response(null, {status: 404});
            const {payload, token} = await request.json();
            const headers = new Headers({'Content-Type': 'application/json', 'CF-Connecting-IP': '192.0.2.1'});
            if (token) headers.set('Authorization', 'Bearer ' + token);
            return await createHandler(scoped.application, env.KIANI_RECOVERY_PEPPER)(
                new Request('https://fixture.invalid/v1/' + path, {
                    method: payload === undefined ? 'GET' : 'POST',
                    headers,
                    body: payload === undefined ? undefined : JSON.stringify(payload)
                })
            );
        } catch {
            return Response.json({error: 'qa_operation_failed'}, {status: 503});
        }
    }
}

export async function scheduledQa(controller, env) {
    const planned = config(env);
    let object;
    let requests = 0;
    const invoke = (path, payload) => object.fetch('https://' + controlHost + path, {
        method: 'POST', body: payload === undefined ? undefined : JSON.stringify(payload)
    });
    const result = await runPrivateQa(controller, planned, {
        async preflight() {
            if (env.KIANI_QA_HOST !== qaHost || typeof env.KIANI_QA_EDGE_LIMIT?.limit !== 'function') return false;
            object = env.KIANI_QA_BUDGET.get(env.KIANI_QA_BUDGET.idFromName('qa-run:' + planned.runId));
            const response = await invoke('/preflight');
            return response.ok && (await response.json()).ok === true;
        },
        async claim() {
            const response = await invoke('/claim');
            if (!response.ok) throw Error('Private QA claim failed');
            return (await response.json()).claimed;
        },
        async exercise() {
            const ns = env.KIANI_QA_BUDGET;
            const budget = ns.get(ns.idFromName('kiani-qa-global-v1'));
            async function request(path, code, payload, token) {
                if (++requests > 35) throw Error('Private QA request ceiling');
                const edge = await env.KIANI_QA_EDGE_LIMIT.limit({key: 'kiani-qa'});
                if (edge?.success !== true) throw Error('Existing edge ceiling');
                const reservation = await budget.fetch('https://budget.invalid/reserve', {method: 'POST'});
                if (reservation.status !== 200 || (await reservation.json()).allowed !== true) throw Error('Existing global ceiling');
                const response = await invoke('/action/' + path, {payload, token});
                if (response.status !== code) throw Error('Unexpected private QA response');
                return response.json();
            }
            return exerciseFixture(request, async () => {
                const response = await invoke('/admit');
                if (!response.ok || (await response.json()).ok !== true) throw Error('Private QA setup failed');
            }, await privateFixture(planned.runId));
        },
        async cleanup() {
            const response = await invoke('/cleanup');
            return response.ok && (await response.json()).ok === true;
        }
    });
    return {...result, requests};
}

export default {
    fetch: worker.fetch,
    async scheduled(controller, env) {
        const result = await scheduledQa(controller, env);
        if (result.status !== 'ignored') console.log(JSON.stringify(result));
        if (!['ignored', 'passed', 'already_claimed'].includes(result.status)) throw Error('Private QA did not pass');
    }
};
