import {deepEqual, equal} from 'node:assert/strict';
import {DatabaseSync} from 'node:sqlite';
import test from 'node:test';
import {claimPrivateRun, runPrivateQa} from './qa/private-run.mjs';

const scheduledTime = 60_000;
const config = {runId: 'a'.repeat(64), cron: '1 0 * * *', scheduledTime};
const controller = {cron: config.cron, scheduledTime};

function fixture(t) {
    const db = new DatabaseSync(':memory:');
    t.after(() => db.close());
    const storage = {
        sql: {exec(query, ...args) {
            const statement = db.prepare(query);
            return statement.columns().length ? statement.all(...args) : (statement.run(...args), []);
        }},
        transactionSync(run) {
            db.exec('BEGIN IMMEDIATE');
            try {
                const result = run();
                db.exec('COMMIT');
                return result;
            } catch (error) {
                db.exec('ROLLBACK');
                throw error;
            }
        }
    };
    const calls = [];
    db.exec("CREATE TABLE fixture (id TEXT PRIMARY KEY); INSERT INTO fixture VALUES ('existing')");
    const operations = {
        preflight: () => true,
        claim: id => claimPrivateRun(storage, id),
        exercise() {
            calls.push('exercise');
            db.exec("INSERT INTO fixture VALUES ('synthetic')");
            return true;
        },
        cleanup() {
            calls.push('cleanup');
            db.exec("DELETE FROM fixture WHERE id='synthetic'");
            return db.prepare('SELECT id FROM fixture').all().map(row => row.id).join(',') === 'existing';
        }
    };
    return {db, calls, operations};
}

test('private QA ignores foreign, early and late scheduled events before accessing bindings', t => {
    const {operations} = fixture(t);
    operations.preflight = () => { throw new Error('unexpected call'); };
    return Promise.all([
        runPrivateQa({...controller, cron: '* * * * *'}, config, operations, scheduledTime),
        runPrivateQa({...controller, scheduledTime: scheduledTime + 60_000}, config, operations, scheduledTime),
        runPrivateQa(controller, config, operations, scheduledTime - 1),
        runPrivateQa(controller, config, operations, scheduledTime + 60_000)
    ]).then(results => deepEqual(results, Array(4).fill({status: 'ignored'})));
});

test('private QA runs once when scheduled invocations race and leaves the control account intact', async t => {
    const {db, calls, operations} = fixture(t);
    const results = await Promise.all([
        runPrivateQa(controller, config, operations, scheduledTime),
        runPrivateQa(controller, config, operations, scheduledTime + 1)
    ]);
    deepEqual(results, [
        {status: 'passed', exercisePassed: true, cleanupVerified: true},
        {status: 'already_claimed'}
    ]);
    deepEqual(calls, ['exercise', 'cleanup']);
    equal(db.prepare('SELECT count(*) AS n FROM qa_run_claims').get().n, 1);
});

test('private QA cleans partial writes before returning a redacted failure and prevents replay', async t => {
    const {db, operations} = fixture(t);
    const exercise = operations.exercise;
    operations.exercise = () => {
        exercise();
        throw new Error('private recovery material');
    };
    deepEqual(await runPrivateQa(controller, config, operations, scheduledTime),
        {status: 'failed', exercisePassed: false, cleanupVerified: true});
    deepEqual(db.prepare('SELECT id FROM fixture').all().map(row => row.id), ['existing']);
    deepEqual(await runPrivateQa(controller, config, operations, scheduledTime), {status: 'already_claimed'});
});

test('private QA stops without a verified destination and reports incomplete cleanup as failure', async t => {
    const {calls, operations} = fixture(t);
    operations.preflight = () => false;
    deepEqual(await runPrivateQa(controller, config, operations, scheduledTime), {status: 'preflight_failed'});
    deepEqual(calls, []);
    operations.preflight = () => true;
    operations.cleanup = () => false;
    deepEqual(await runPrivateQa(controller, config, operations, scheduledTime),
        {status: 'failed', exercisePassed: true, cleanupVerified: false});
});
