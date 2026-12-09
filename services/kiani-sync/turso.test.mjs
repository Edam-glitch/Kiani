import test from 'node:test';
import assert from 'node:assert/strict';
import {createTursoTransport} from './turso.mjs';
import {DatabaseSync} from 'node:sqlite';
const okBatch=result=>Response.json({results:[{type:'ok',response:{type:'batch',result:{step_results:[{rows:[]},{rows:[[{type:'integer',value:'1'}]]},result],step_errors:[null,null,null]}}},{type:'ok',response:{type:'close'}}]});
const env = {TURSO_URL:'libsql://kiani-qa-edam-glitch.example.turso.io',TURSO_AUTH_TOKEN:'fake-test-token',KIANI_QA_HOST:'kiani-qa-edam-glitch.example.turso.io'};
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
    const steps=JSON.parse(options.body).requests[0].batch.steps;
    assert.equal(steps[0].stmt.sql,'PRAGMA foreign_keys = ON');
    assert.deepEqual(steps[1].condition,{type:'ok',step:0});
    assert.match(steps[1].stmt.sql,/pragma_foreign_keys/);
    assert.deepEqual(steps[2].condition,{type:'ok',step:1});
    const stmt=steps[2].stmt;
    assert.equal(stmt.sql,'SELECT ?');
    assert.deepEqual(stmt.args,[{type:'text',value:"' OR 1=1"}]);
    return okBatch({rows:[]});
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
    return okBatch({rows:[]});
  });
  for(let i=0;i<40;i++) await execute('SELECT 1');
  await assert.rejects(execute('SELECT 1'),/budget exceeded/);
  assert.equal(calls,40);
});

test('foreign key guard rejects failed activation or disabled enforcement',async()=>{
 for(const result of [
  {step_results:[null,null,null],step_errors:[{message:'pragma failed'},null,null]},
  {step_results:[{rows:[]},null,null],step_errors:[null,{message:'guard failed'},null]},
  {step_results:[{rows:[]},{rows:[[{type:'integer',value:'0'}]]},{rows:[]}],step_errors:[null,null,null]}
 ]){
  const execute=createTursoTransport(env,async()=>Response.json({results:[{type:'ok',response:{type:'batch',result}},{type:'ok',response:{type:'close'}}]}));
  await assert.rejects(execute('SELECT 1'),/Database operation failed/);
 }
});
test('guarded batch prevents orphan writes with real isolated SQLite',async()=>{
 const db=new DatabaseSync(':memory:',{enableForeignKeyConstraints:false});
 try{
  db.exec('CREATE TABLE parents(id INTEGER PRIMARY KEY); CREATE TABLE children(parent INTEGER REFERENCES parents(id));');
  const execute=createTursoTransport(env,async(url,options)=>{
   const steps=JSON.parse(options.body).requests[0].batch.steps;
   const step_results=[],step_errors=[];
   for(const step of steps){
    if(step.condition&&step_results[step.condition.step]===null){step_results.push(null);step_errors.push(null);continue;}
    try{
     const stmt=db.prepare(step.stmt.sql);
     if(stmt.columns().length){step_results.push({rows:stmt.all().map(row=>Object.values(row).map(value=>({type:'integer',value:String(value)})))});}
     else{step_results.push({rows:[],affected_row_count:Number(stmt.run().changes)});}
     step_errors.push(null);
    }catch(e){step_results.push(null);step_errors.push({message:'rejected'});}
   }
   return Response.json({results:[{type:'ok',response:{type:'batch',result:{step_results,step_errors}}},{type:'ok',response:{type:'close'}}]});
  });
  await assert.rejects(execute('INSERT INTO children VALUES(1)'),/Database operation failed/);
  assert.equal(db.prepare('SELECT count(*) AS n FROM children').get().n,0);
  await execute('INSERT INTO parents VALUES(1)');await execute('INSERT INTO children VALUES(1)');
  assert.equal(db.prepare('SELECT count(*) AS n FROM children').get().n,1);
 }finally{db.close();}
});

test('requires independently approved exact QA hostname',()=>{
 for(const host of [undefined,'','kiani-qa-edam-glitch.other.turso.io','kiani-qa-edam-glitch.example.turso.io.'])
  assert.throws(()=>createTursoTransport({...env,KIANI_QA_HOST:host}),/Invalid Turso configuration/);
 assert.throws(()=>createTursoTransport({...env,TURSO_URL:'libsql://kiani-qa-edam-glitch.other.turso.io'}));
});
