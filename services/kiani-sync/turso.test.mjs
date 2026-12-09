import test from 'node:test';
import assert from 'node:assert/strict';
import {createTursoTransport} from './turso.mjs';
const env = {TURSO_URL:'libsql://kiani-qa-edam-glitch.example.turso.io',TURSO_AUTH_TOKEN:'fake-test-token'};
test('rejects unsafe configuration',()=>{
  for(const url of ['http://kiani-qa-edam-glitch.example.turso.io','https://evil.example','https://kiani-prod-edam-glitch.example.turso.io','https://other.example.turso.io','https://kiani-qa-edam-glitch.example.turso.io.evil.example','https://kiani-qa-edam-glitch.example.turso.io/path'])
    assert.throws(()=>createTursoTransport({...env,TURSO_URL:url}));
  assert.throws(()=>createTursoTransport({...env,TURSO_AUTH_TOKEN:''}));
});
test('uses HTTPS and parameter binding without redirects',async()=>{
  const execute=createTursoTransport(env,async(url,options)=>{
    assert.equal(url.href,'https://kiani-qa-edam-glitch.example.turso.io/v3/pipeline');
    assert.equal(options.redirect,'error');
    assert.equal(options.headers.Authorization,'Bearer fake-test-token');
    const stmt=JSON.parse(options.body).requests[0].stmt;
    assert.equal(stmt.sql,'SELECT ?');
    assert.deepEqual(stmt.args,[{type:'text',value:"' OR 1=1"}]);
    return Response.json({results:[{type:'ok',response:{type:'execute',result:{rows:[]}}},{type:'ok',response:{type:'close'}}]});
  });
  assert.deepEqual(await execute('SELECT ?',["' OR 1=1"]),{rows:[]});
});
test('rejects database errors',async()=>{
  const execute=createTursoTransport(env,async()=>Response.json({results:[{type:'error',error:{message:'private'}}]}));
  await assert.rejects(execute('SELECT 1'),/Database operation failed/);
});

test('caps outgoing database requests per transport',async()=>{
  let calls=0;
  const execute=createTursoTransport(env,async()=>{
    calls++;
    return Response.json({results:[{type:'ok',response:{type:'execute',result:{rows:[]}}},{type:'ok',response:{type:'close'}}]});
  });
  for(let i=0;i<40;i++) await execute('SELECT 1');
  await assert.rejects(execute('SELECT 1'),/budget exceeded/);
  assert.equal(calls,40);
});
