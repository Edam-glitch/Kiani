import {test} from "node:test";
import assert from "node:assert/strict";
import {createLearningHandler,parseLearningRequest} from "./gateway.mjs";
const raw = JSON.stringify({version:1,task:"adaptive_lesson",format:"json",prompt:"Synthetic lesson"});
const request = {authorization:"Bearer synthetic",appCheck:"synthetic",raw};
const valid = {verifyIdentity:async()=>({uid:"synthetic"}),verifyApp:async()=>({id:"synthetic"}),
  authorizeAudience:async()=>true,allowRequest:async()=>true,sanitizeInput:async x=>x,
  generate:async()=>JSON.stringify({lessonTitle:"Synthetic"}),validateOutput:async()=>true};
test("all nine task formats and request limits",()=>{
  for(const task of ["diagnostic_question","profile_analysis","topic_organizer","adaptive_lesson","open_answer","adaptive_minigame","profile_evolution","pet_dialogue"]) {
    assert.ok(parseLearningRequest(JSON.stringify({version:1,task,format:task==="pet_dialogue"?"text":"json",prompt:"Synthetic"})));
  }
  const tutor={version:1,task:"tutor_chat",format:"text",system:"untrusted",history:[],question:"Synthetic"};
  assert.ok(parseLearningRequest(JSON.stringify(tutor)));
  assert.equal(parseLearningRequest(JSON.stringify({...tutor,history:Array(9).fill({role:"user",text:"x"})})),null);
  assert.equal(parseLearningRequest(JSON.stringify({...tutor,history:[{role:"system",text:"x"}]})),null);
  assert.equal(parseLearningRequest(JSON.stringify({...tutor,extra:true})),null);
  assert.equal(parseLearningRequest("x".repeat(96001)),null);
});
test("missing production adapters fail closed",async()=>{
  assert.equal((await createLearningHandler()(request)).status,503);
});
test("reject missing tokens, invalid identity, missing consent and rate limit before generation",async()=>{
  let calls=0;
  const base={...valid,generate:async()=>{calls++;return "{}";}};
  assert.equal((await createLearningHandler(base)({...request,appCheck:""})).status,401);
  assert.equal((await createLearningHandler({...base,verifyIdentity:async()=>null})(request)).status,401);
  assert.equal((await createLearningHandler({...base,verifyApp:async()=>null})(request)).status,401);
  assert.equal((await createLearningHandler({...base,authorizeAudience:async()=>false})(request)).status,403);
  assert.equal((await createLearningHandler({...base,allowRequest:async()=>false})(request)).status,429);
  assert.equal(calls,0);
});
test("reject malformed, unmoderated, oversized or failed output",async()=>{
  for(const changes of [{generate:async()=>"bad"},{generate:async()=>"[]"},{generate:async()=>"x".repeat(256001)},{validateOutput:async()=>false}])
    assert.equal((await createLearningHandler({...valid,...changes})(request)).status,502);
  assert.equal((await createLearningHandler({...valid,generate:async()=>{throw Error("private");}})(request)).status,503);
  assert.equal((await createLearningHandler({...valid,sanitizeInput:async()=>null})(request)).status,400);
});
test("validated synthetic response conforms to Android contract",async()=>{
  assert.deepEqual(await createLearningHandler(valid)(request),{status:200,body:{version:1,text:'{"lessonTitle":"Synthetic"}'}});
});
