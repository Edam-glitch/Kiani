# Integración de los ocho formatos — MPAK 2.0

## Release revisada
96 actividades (12 por formato), 55 pruebas Python aprobadas en el ZIP Kiani_Diagnostic_Bank_Complete_96.zip. SHA-256 e8014b65d3e899f02c8d597ea0e869d365ccadb0ee942d9838c32c68b13c49ab.

## Interfaz
AdaptiveBankReader recibe un JSONObject validado de actividad, sessionId, callback (activityId, version, optionId) -> Boolean y parámetros de envío/reintento. Manga conserva su lector. Lectura segmentada, debate por turnos y reflexión local, simulación con estados discretos, exploración de elementos y conexiones, juego de selección/orden, expediente de caso, guion audiovisual con navegación por escenas.

Las evaluaciones no muestran material de estudio durante la pregunta; las preferencias no son correctas/incorrectas. La retención diferida necesita autorización real de exposición anterior e intervalo calculado con tiempo confiable. El booleano de UI no es un mecanismo de seguridad.

DiagnosticBankArchive comprueba la huella del ZIP y de cada banco y carga las 96 actividades sin ejecutar los scripts contenidos. DiagnosticBankLab se abre desde Aprender o Perfil. Carga el recurso empaquetado o reutiliza una copia anterior que pase las mismas verificaciones. Las clases originales y el manga se muestran con independencia de esa edición. Se retiró el selector ZIP de la interfaz del estudiante. No registra evidencias académicas ni recompensa práctica. Las actividades diferidas están bloqueadas en el laboratorio.

## Pendientes para AI Studio
1. Copiar el ZIP completo exacto a app/src/main/assets/diagnostic/Kiani_Diagnostic_Bank_Complete_96.zip para empaquetado de práctica. Conservar la copia fuente revisada del lado técnico; no modificar claves, IDs o versiones.
2. Conectar AdaptiveBankReader al selector determinista oficial en LearningTestScreen/MainActivity. Persistir UID, sessionId, activityId, bankVersion, activityVersion, optionId, exposición y evidencias, con transacciones idempotentes y separación de preferencias.
3. No tomar la práctica como prueba de dominio ni calificar por tiempo. Validar elegibilidad diferida antes de construir la presentación. El backend debe evaluar la opción con la rúbrica fijada, no Gemini.
4. Producir y vincular ilustraciones, clips y voces. El audiovisual actual presenta guiones/transcripción, no archivos de video. El diagrama actual presenta elementos y relaciones; las escenas gráficas completas requieren más recursos.
5. Ejecutar CI y pruebas en Android con el ZIP real. Verificar Firebase OAuth/App Check/Firestore con credenciales del propietario.

No se ha fusionado en main ni completado integración oficial de Firebase.

## Guías pedagógicas reutilizables

La versión anterior usaba estas actividades en las clases incluidas. Se conservan para reutilizarlas dentro de la interfaz clásica. El caso, la explicación y la primera pregunta se toman del contenido verificado de cada lección.

| Estrategia | Actividad |
| --- | --- |
| Constructivismo | Observa el caso y propone una regla que lo explique. Después compárala con el concepto de la clase. |
| Conductismo | Resuelve un reto a la vez. Después de comprobar tu respuesta, usa la explicación para ajustar tu siguiente intento. |
| Cognitivismo | Organiza el concepto, el ejemplo y su explicación en tres recuadros. Une con flechas los elementos que se relacionen. |
| Aprendizaje significativo | Recuerda una situación que se parezca al ejemplo. Identifica qué parte del concepto ya conocías y qué parte es nueva. |
| Teoría sociocultural | Explica a otra persona cómo resolverías el primer reto, o hazlo en voz baja. Usa el ejemplo como pista al comienzo y prueba el último reto sin esa ayuda. |
| Aprendizaje experiencial | Imagina que estás en la situación del ejemplo. Predice qué ocurriría, explica tu predicción y adapta tu idea al primer reto. |
| Método socrático | Propón una respuesta y pregúntate qué tendría que ser cierto para que funcionara. Busca un contraejemplo antes de leer. |
| Aprendizaje basado en problemas | Identifica qué necesitas saber para resolver el problema. Piensa en dos soluciones posibles y elige la que puedas justificar. |
| Aprendizaje por proyectos | Prepara una tarjeta para enseñar este tema. Escribe una regla, crea un ejemplo propio y comprueba que la tarjeta ayude a resolver los retos. |
| Gamificación | Completa los retos de la misión. Usa cada reto comprobado para seguir el avance del recorrido. |
| Repetición espaciada | Recuerda lo aprendido desde la sesión anterior. Empieza por la primera pregunta y compara tu explicación con la clase. |
| Recuperación activa | Responde de memoria antes de volver a leer. Después identifica qué parte recordaste y cuál necesitas recuperar. |
| Metacognición | Antes de responder, decide cómo comprobarás que tu razonamiento funciona. Al final, identifica qué cambiarías en tu próximo intento. |
| Aprendizaje por dominio | Practica el concepto clave. Si alguna respuesta falla, vuelve a su explicación y repite. |
| Carga cognitiva | Avanza en bloques cortos. Lee primero una idea, luego mira su ejemplo y por último resuelve un solo reto a la vez. |
