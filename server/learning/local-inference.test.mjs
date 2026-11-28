import {test} from "node:test";
import assert from "node:assert/strict";
import {createLocalInference} from "./local-inference.mjs";
const req={version:1,task:"adaptive_lesson",format:"json",prompt:"Synthetic lesson"};
const reply=(content,finish_reason="stop")=>new Response(JSON.stringify({choices:[{message:{content},finish_reason}]}));
test("reject external and invalid endpoints",()=>{
  for(const endpoint of ["https://example.org/v1/chat/completions","http://localhost:8080/v1/chat/completions","http://127.0.0.1:8080/other","http://127.0.0.1:8080/v1/chat/completions?x=1"])
    assert.throws(()=>createLocalInference({endpoint,model:"synthetic"}));
});
test("bounded JSON mode with server-owned system policy",async()=>{
  const generate=createLocalInference({model:"synthetic",fetchImpl:async(url,opts)=>{
    assert.equal(url.hostname,"127.0.0.1");
    assert.equal(opts.redirect,"error");
    const body=JSON.parse(opts.body);
    assert.equal(body.stream,false);
    assert.equal(body.response_format.type,"json_object");
    assert.equal(body.messages[0].role,"system");
    assert.equal(body.messages[1].role,"user");
    assert.equal(JSON.parse(body.messages[1].content).prompt,req.prompt);
    return reply('{"lessonTitle":"Synthetic"}');
  }});
  assert.equal(await generate(req),'{"lessonTitle":"Synthetic"}');
});
test("client tutor instructions remain user data",async()=>{
  const generate=createLocalInference({model:"synthetic",fetchImpl:async(url,opts)=>{
    const body=JSON.parse(opts.body);
    assert.equal(body.messages.length,2);
    assert.notEqual(body.messages[0].content,"untrusted");
    assert.equal(JSON.parse(body.messages[1].content).system,"untrusted");
    assert.equal(body.response_format,undefined);
    return reply("Synthetic");
  }});
  assert.equal(await generate({version:1,task:"tutor_chat",format:"text",system:"untrusted",history:[],question:"Synthetic"}),"Synthetic");
});
test("reject truncated or oversized response and release slot",async()=>{
  let i=0;
  const generate=createLocalInference({model:"synthetic",fetchImpl:async()=>[reply("cut","length"),reply("x".repeat(256001)),reply("ok")][i++]});
  await assert.rejects(generate(req));
  await assert.rejects(generate(req));
  assert.equal(await generate(req),"ok");
});
test("one active request, no unbounded queue",async()=>{
  let resolve;
  const generate=createLocalInference({model:"synthetic",fetchImpl:()=>new Promise(r=>{resolve=r;})});
  const first=generate(req);
  await assert.rejects(generate(req),/busy/);
  resolve(reply("ok"));
  assert.equal(await first,"ok");
});
