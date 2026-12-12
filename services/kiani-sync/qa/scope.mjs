// Constrain the temporary QA runner without changing maintenance in the pinned Worker.
const noRows = () => ({rows: [], affected_row_count: 0});
const accountWrites = [
    [/^INSERT INTO enroll_operations VALUES\(/, [0]],
    [/^INSERT INTO auth_challenges\(/, [2]],
    [/^INSERT INTO auth_sessions\(/, [2]],
    [/^DELETE FROM auth_challenges WHERE value=\? AND account_id=\? /, [1, 4]],
    [/^INSERT INTO recovery_operations\(/, [1, 6]],
    [/^INSERT INTO snapshots\(/, [0, 4, 7]],
    [/^INSERT INTO wallet_operations VALUES\(/, [0]],
    [/^INSERT INTO wallet_operations\(account_id,key_id,operation_id,kind,reference,created_at\) SELECT /, [2, 3]],
    [/^INSERT OR IGNORE INTO academic_sessions\(/, [0, 9, 11, 13, 15, 16]],
    [/^INSERT INTO academic_(?:hint|submit)_ops VALUES\(/, [0]]
];
const sessionMaintenance = /^DELETE FROM auth_sessions WHERE hash IN \(SELECT hash FROM auth_sessions WHERE expires_at<=\? ORDER BY expires_at LIMIT 32\)$/;
const challengeMaintenance = /^DELETE FROM auth_challenges WHERE value IN \(SELECT value FROM auth_challenges WHERE expires_at<=\? ORDER BY expires_at LIMIT 32\)$/;
const rateMaintenance = /^DELETE FROM request_windows WHERE bucket IN \(SELECT bucket FROM request_windows WHERE expires_at<=\? LIMIT 32\)$/;

export function privateScope(execute, runId, accounts, activityId) {
    if (!/^[a-f0-9]{64}$/.test(runId) || accounts.length !== 2 || new Set(accounts).size !== 2 ||
        accounts.some(id => !/^[a-f0-9]{64}$/.test(id)) || !/^qa_[a-f0-9]{48}$/.test(activityId)) {
        throw Error('Invalid private fixture scope');
    }
    const prefix = `qa:${runId}:`;
    async function empty() {
        const response = await execute(
            'SELECT 1 FROM accounts WHERE id IN (?,?) UNION ALL SELECT 1 FROM academic_protections WHERE account_id IN (?,?) UNION ALL SELECT 1 FROM academic_bank WHERE id=? UNION ALL SELECT 1 FROM request_windows WHERE substr(bucket,1,?)=? LIMIT 1',
            [...accounts, ...accounts, activityId, prefix.length, prefix]
        );
        return response.rows.length === 0;
    }
    return {
        async application(sql, args = []) {
            const statement = sql.trim().replace(/\s+/g, ' ');
            if ([sessionMaintenance, challengeMaintenance, rateMaintenance].some(pattern => pattern.test(statement))) {
                return noRows();
            }
            if (statement.startsWith('INSERT INTO request_windows(bucket,hits,expires_at) VALUES(')) {
                if (typeof args[0] !== 'string' || args.length !== 3) throw Error('Unexpected rate key');
                return execute(sql, [prefix + args[0], args[1], args[2]]);
            }
            if (statement.startsWith('SELECT ')) return execute(sql, args);
            const rule = accountWrites.find(([pattern]) => pattern.test(statement));
            if (!rule || rule[1].some(index => !accounts.includes(args[index])) ||
                (statement.startsWith('INSERT OR IGNORE INTO academic_sessions(') && args[4] !== activityId)) {
                throw Error('Write outside private fixture scope');
            }
            return execute(sql, args);
        },
        empty,
        async admit(account, opensAt, closesAt) {
            if (!accounts.includes(account)) throw Error('Unknown fixture account');
            const questions = JSON.stringify([{prompt: 'QA 2 + 2', choices: ['4', '5'], correct: 0, hint: 'QA'}]);
            await execute('INSERT INTO academic_bank VALUES (?,?,?,?,?,?)',
                [activityId, activityId, 'lesson', questions, opensAt, closesAt]);
            await execute('INSERT INTO academic_access VALUES (?,?)', [account, closesAt]);
        },
        async cleanup() {
            // Try all scoped deletions even after a transport failure. Verify their result separately.
            const commands = [
                ['DELETE FROM academic_protections WHERE account_id IN (?,?)', accounts],
                ['DELETE FROM accounts WHERE id IN (?,?)', accounts],
                ['DELETE FROM academic_bank WHERE id=?', [activityId]],
                ['DELETE FROM request_windows WHERE substr(bucket,1,?)=?', [prefix.length, prefix]]
            ];
            for (const [sql, args] of commands) {
                try { await execute(sql, args); } catch { /* verification reports any remainder */ }
            }
            return empty();
        }
    };
}
