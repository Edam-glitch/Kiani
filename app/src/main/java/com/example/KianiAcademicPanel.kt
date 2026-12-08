package com.example

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.LocalMentiViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Separate verified activities; offline lessons remain unchanged and cannot mint Koins. */
@Composable
internal fun KianiAcademicPanel(model:LocalMentiViewModel,onClose:()->Unit){
    val scope=rememberCoroutineScope()
    val busy by model.busy.collectAsStateWithLifecycle()
    val dashboard by model.dashboard.collectAsStateWithLifecycle()
    var catalog by remember {mutableStateOf<JSONArray?>(null)}
    var session by remember {mutableStateOf<JSONObject?>(null)}
    var answers by remember {mutableStateOf<Map<Int,Int>>(emptyMap())}
    var hints by remember {mutableStateOf<Map<Int,String>>(emptyMap())}
    var result by remember {mutableStateOf<JSONObject?>(null)}
    var error by remember {mutableStateOf<String?>(null)}
    var loading by remember {mutableStateOf(false)}
    fun call(route:String,body:JSONObject,done:(JSONObject)->Unit){
        if(loading||busy)return
        loading=true;error=null
        scope.launch {
            try {done(model.academic(route,body))}
            catch(e:CancellationException){throw e}
            catch(_:Exception){error="No se confirmó la operación. Reintenta; las respuestas ya enviadas no se vuelven a acreditar."}
            finally{loading=false}
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)){
        TextButton(onClick=onClose,enabled=!loading&&!busy){Text("Volver")}
        Text("Actividades verificadas",style=MaterialTheme.typography.headlineMedium)
        Text("El servidor califica las respuestas. Una práctica local no concede Koins. Las pistas no cambian las notas.")
        dashboard?.profile?.let{Text("Pistas: ${it.extraHints} · XP x2: ${it.xpMultiplierRemaining} · Protectores: ${it.streakProtectors}")}
        if(session==null){
            Button(onClick={call("catalog",JSONObject()){catalog=it.getJSONArray("activities")}},enabled=!loading&&!busy){Text("Consultar actividades autorizadas")}
            catalog?.let{list->
                if(list.length()==0)Text("No hay actividades habilitadas.")
                for(i in 0 until list.length()){
                    val item=list.getJSONObject(i)
                    OutlinedButton(onClick={call("start",JSONObject().put("activityId",item.getString("id"))){
                        session=it;answers=emptyMap();hints=emptyMap();result=it.optJSONObject("result")
                    }},enabled=!loading&&!busy){Text(item.getString("topic")+" · "+item.getString("id"))}
                }
            }
        }else{
            val current=requireNotNull(session)
            val sid=current.getString("sessionId")
            val q=current.getJSONArray("questions")
            val submitted=current.optBoolean("submitted")
            if(submitted)Text("Esta actividad ya tiene un envío. Se conserva el resultado original.")
            for(i in 0 until q.length()){
                val question=q.getJSONObject(i)
                Text(question.getString("prompt"),style=MaterialTheme.typography.titleMedium)
                val choices=question.getJSONArray("choices")
                for(j in 0 until choices.length())Row{
                    RadioButton(selected=answers[i]==j,onClick={answers=answers+(i to j)},enabled=!loading&&result==null)
                    Text(choices.getString(j),modifier=Modifier.padding(top=12.dp))
                }
                if(!submitted&&result==null)TextButton(enabled=!loading&&!busy,onClick={
                    call("hint",JSONObject().put("sessionId",sid).put("index",i)){hints=hints+(i to it.getString("hint"))}
                }){Text("Usar pista extra")}
                hints[i]?.let{Text(it)}
            }
            Button(enabled=!loading&&!busy&&answers.size==q.length()&&result==null,onClick={
                val values=JSONArray();for(i in 0 until q.length())values.put(requireNotNull(answers[i]))
                call("submit",JSONObject().put("sessionId",sid).put("answers",values)){result=it}
            }){Text("Enviar respuestas")}
            result?.let{Text("Resultado verificado: ${it.getInt("score")}% · XP: ${it.getInt("xp")}. El saldo se actualiza con recibos del servidor.")}
            TextButton(enabled=!loading&&!busy,onClick={session=null;result=null;answers=emptyMap();hints=emptyMap()}){Text("Otras actividades")}
        }
        if(loading||busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    }
}
