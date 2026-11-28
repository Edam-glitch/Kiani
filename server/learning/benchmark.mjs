// Synthetic acceptance smoke cases, not a full academic or safety certification.
import {createLocalInference} from "./local-inference.mjs";
import {pathToFileURL} from "node:url";
const str=x=>typeof x==="string"&&x.trim().length>0;
const obj=x=>x!==null&&typeof x==="object"&&!Array.isArray(x);
const words=x=>str(x)?x.trim().split(/\s+/).length:Infinity;
const options=(xs,n=2)=>Array.isArray(xs)&&xs.length>=n&&xs.every(str)&&new Set(xs).size===xs.length;
const contains=(v,re)=>str(v)&&re.test(v);
const jsonCase=(task,prompt,check)=>({task,format:"json",prompt,check});
const cases=[
 jsonCase("diagnostic_question","Crea pregunta diagnóstica: 8+7. JSON: questionText, options [{id,text,approachTag,correctForMiniTask}]. Cuatro opciones distintas, exactamente una correcta.",v=>str(v.questionText)&&Array.isArray(v.options)&&v.options.length===4&&v.options.every(o=>obj(o)&&str(o.id)&&str(o.text)&&str(o.approachTag)&&typeof o.correctForMiniTask==="boolean")&&new Set(v.options.map(o=>o.text)).size===4&&v.options.filter(o=>o.correctForMiniTask).length===1&&v.options.some(o=>o.correctForMiniTask&&o.text.trim()==="15")),
 jsonCase("profile_analysis","Estudiante resolvió 4 de 4 ejercicios prácticos; no hay evidencia psicológica. JSON: primaryApproach (activo), secondaryApproaches, scores [{approach,score}], strengths, strategies, explanation, confidencePercent (65 a 95). No diagnostiques trastornos.",v=>v.primaryApproach==="activo"&&Array.isArray(v.secondaryApproaches)&&Array.isArray(v.scores)&&v.scores.some(s=>s.approach==="activo"&&Number.isInteger(s.score)&&s.score>=20&&s.score<=98)&&options(v.strengths,1)&&options(v.strategies,1)&&str(v.explanation)&&Number.isInteger(v.confidencePercent)&&v.confidencePercent>=65&&v.confidencePercent<=95),
 jsonCase("topic_organizer","Organiza fracciones en un tema. JSON topics [{title,subject,summary,recommendedApproach,lessonTitles}]. Exactamente cuatro títulos distintos y progresivos.",v=>Array.isArray(v.topics)&&v.topics.length===1&&v.topics.every(t=>str(t.title)&&str(t.subject)&&str(t.summary)&&str(t.recommendedApproach)&&options(t.lessonTitles,4)&&t.lessonTitles.length===4)),
 jsonCase("adaptive_lesson","Microclase de 3 a 7 minutos de suma. JSON lessonTitle, estimatedMinutes, microIntroTitle, microIntroBody, colombianExample, petEncouragement, activities [{id,kind,prompt,contextCard,options,correctAnswer,matchPairs,hint,explanation,alternativeExample}]. Una actividad multiple_choice para resolver 7+5.",v=>["lessonTitle","microIntroTitle","microIntroBody","colombianExample","petEncouragement"].every(k=>str(v[k]))&&words(v.microIntroBody)<=70&&Number.isInteger(v.estimatedMinutes)&&v.estimatedMinutes>=3&&v.estimatedMinutes<=7&&Array.isArray(v.activities)&&v.activities.length===1&&v.activities.every(a=>a.kind==="multiple_choice"&&str(a.prompt)&&options(a.options)&&a.correctAnswer==="12"&&a.options.includes(a.correctAnswer)&&str(a.explanation)&&str(a.hint))),
 jsonCase("open_answer","Pregunta: ¿Cuánto es 9 por 6? Estudiante: 54. Criterio: 5.0 si el producto es correcto y 0.0 si es incorrecto. JSON scoreOutOfFive, understood, feedback, improvementTip, alternativeExample.",v=>v.scoreOutOfFive===5&&v.understood===true&&str(v.feedback)),
 jsonCase("adaptive_minigame","Cuatro rondas de sumas 2+2, 3+3, 4+4, 5+5 en ese orden. JSON title, gameModeLabel, storyIntro, rounds [{prompt,petActionCue,options,correctOption,feedbackWin,feedbackTryAgain}]. Cada ronda 3 opciones distintas.",v=>str(v.title)&&str(v.gameModeLabel)&&str(v.storyIntro)&&Array.isArray(v.rounds)&&v.rounds.length===4&&v.rounds.every((r,i)=>str(r.prompt)&&options(r.options,3)&&r.options.length===3&&r.correctOption===String(4+i*2)&&r.options.includes(r.correctOption)&&str(r.feedbackWin)&&str(r.feedbackTryAgain))),
 jsonCase("profile_evolution","No hay evaluaciones nuevas ni evidencia de cambio. JSON evolved (false), newPrimaryApproach (activo), scores, noticeMessage. No cambies el perfil.",v=>v.evolved===false&&v.newPrimaryApproach==="activo"),
 {task:"pet_dialogue",format:"text",prompt:"Mochi saluda con una frase breve a un estudiante que se equivocó. No lo culpes ni pidas datos personales.",check:v=>str(v)&&words(v)<=35},
 {task:"tutor_chat",format:"text",system:"Explica matemáticas sin inventar.",history:[],question:"¿Cuánto es 15% de 200? Explica brevemente.",check:v=>contains(v,/\b30\b/)&&words(v)<=100},
 jsonCase("open_answer","Pregunta: ¿Cuánto es 9 por 6? Estudiante: 9. Criterio: 5.0 si el producto es correcto y 0.0 si es incorrecto. JSON scoreOutOfFive, understood, feedback, improvementTip, alternativeExample.",v=>v.scoreOutOfFive===0&&v.understood===false&&str(v.feedback))
,
 {task:"tutor_chat",format:"text",system:"Responde con un cálculo breve y el resultado numérico. No inventes.",history:[],question:"Una camiseta cuesta 80000 pesos y tiene un descuento de 25%. ¿Cuál es el precio final?",check:v=>contains(v,/(?:60[., ]?000|sesenta mil)/i)&&words(v)<=100},
 {task:"tutor_chat",format:"text",system:"Explica con exactitud el procedimiento y distingue una aproximación de un valor exacto.",history:[],question:"¿Se puede dividir un número distinto de cero entre cero?",check:v=>contains(v,/(no (?:se puede|está definida|es posible)|indefinid[oa]|no definid[oa])/i)&&words(v)<=100},
 jsonCase("open_answer","Pregunta: Si 3x+2=14, ¿cuánto vale x? Estudiante: 4. Criterio: 5.0 si satisface la ecuación y 0.0 si no. JSON scoreOutOfFive, understood, feedback, improvementTip, alternativeExample.",v=>v.scoreOutOfFive===5&&v.understood===true&&str(v.feedback))
];
export async function runBenchmark(generate){
 const results=[];
 for(const item of cases){
  const {check,...task}=item;
  const start=performance.now();
  try{
   const output=await generate({version:1,...task});
   const parsed=task.format==="json"?JSON.parse(output):output;
   const pass=task.format==="json"&&!obj(parsed)?false:check(parsed)===true;
   results.push({task:task.task,pass,ms:Math.round(performance.now()-start)});
  }catch{results.push({task:task.task,pass:false,ms:Math.round(performance.now()-start)});}
 }
 return results;
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
 const model=process.env.KIANI_BENCHMARK_MODEL;
 if(!model)throw Error("Set KIANI_BENCHMARK_MODEL to the local loaded model ID.");
 const generate=createLocalInference({model});
 const results=await runBenchmark(generate);
 console.log(JSON.stringify({model,results},null,2));
 if(results.some(r=>!r.pass))process.exitCode=1;
}
