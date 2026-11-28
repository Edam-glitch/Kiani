import test from "node:test";
import assert from "node:assert/strict";
import {runBenchmark} from "./benchmark.mjs";
import {parseLearningRequest} from "./gateway.mjs";

test("every benchmark request is compatible with the actual inference boundary", async () => {
  const tasks = new Set();
  let accepted = 0;
  const results = await runBenchmark(async request => {
    assert.deepEqual(parseLearningRequest(JSON.stringify(request)), request);
    tasks.add(request.task);
    accepted++;
    return "";
  });
  assert.equal(tasks.size, 9);
  assert.equal(accepted, 13);
  assert.equal(results.length, 13);
  assert.ok(results.every(r => r.pass === false && Number.isFinite(r.ms)));
});

test("benchmark reports inference failures without silently passing", async () => {
  const results = await runBenchmark(async () => { throw Error("synthetic unavailable"); });
  assert.equal(results.length, 13);
  assert.ok(results.every(r => r.pass === false));
});
