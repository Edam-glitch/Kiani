// QA-only control for a temporary scheduled handler. The production Worker never imports this.
const minuteMs = 60_000;

// Use a dedicated SQLite Durable Object instance for the QA latch, separate
// from the shared admission counters. A claim stays consumed after a failure.
export function claimPrivateRun(storage, runId) {
    return storage.transactionSync(() => {
        const sql = storage.sql;
        sql.exec('CREATE TABLE IF NOT EXISTS qa_run_claims (id TEXT PRIMARY KEY NOT NULL)');
        return Array.from(sql.exec(
            'INSERT INTO qa_run_claims (id) VALUES (?) ON CONFLICT DO NOTHING RETURNING id',
            runId
        )).length === 1;
    });
}

export async function runPrivateQa(controller, config, operations, now = Date.now()) {
    const {runId, cron, scheduledTime} = config ?? {};
    const validTime = Number.isSafeInteger(scheduledTime) &&
        scheduledTime > 0 && scheduledTime % minuteMs === 0;
    if (typeof runId !== 'string' || !/^[a-f0-9]{64}$/.test(runId) ||
        !validTime || !Number.isSafeInteger(now) || typeof cron !== 'string' || !cron ||
        controller.cron !== cron || controller.scheduledTime !== scheduledTime ||
        now < scheduledTime || now >= scheduledTime + minuteMs) {
        return {status: 'ignored'};
    }

    // Check the destination and bindings before reserving or creating anything.
    try {
        if (await operations.preflight() !== true) return {status: 'preflight_failed'};
        if (await operations.claim(runId) !== true) return {status: 'already_claimed'};
    } catch {
        return {status: 'preflight_failed'};
    }

    let passed = false;
    let cleaned = false;
    try {
        passed = await operations.exercise() === true;
    } catch {
        // Never include thrown error text, identifiers or private state in evidence.
    } finally {
        try {
            cleaned = await operations.cleanup() === true;
        } catch {
            // Cleanup is mandatory even when the exercise fails partway through.
        }
    }
    return {status: passed && cleaned ? 'passed' : 'failed', exercisePassed: passed, cleanupVerified: cleaned};
}
