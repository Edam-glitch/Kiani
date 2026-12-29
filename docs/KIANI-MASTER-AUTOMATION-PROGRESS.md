# Kiani · Integración maestra
19 de diciembre de 2026 · chatgpt/kiani-master-integration · ejecución inicial
Antes de editar, consultar HEAD y CI reales. Base da96f567f81b1504eb589e22c7526a1b4fa4c4b0. Incorporación selectiva de 5e27335b73221f36d4e72a6a435db3fe251a4ca8. Ancestro compartido e70e960df3fcb64239b7d043cc4e55000b09f9d7. No reemplazar el flujo Google, la proyección P1 ni las mejoras del reproductor con versiones anteriores. La aplicación requiere Internet y cuenta Google. No reactivar rutas de invitado o local. Últimas seis instrucciones del propietario prevalecen sobre decisiones anteriores.

## Evidencia previa comprobada directamente
- 15 commits desde 8d314398da86eb9258ff46d6553a8053d9b7a513. [CI online](https://github.com/Edam-glitch/Kiani/actions/runs/50505065371) 266 JVM + 34 Firestore + 2 ejecuciones de registro con bases distintas = 302. Reglas y Auth en emuladores.
- 4 commits de la rama pedagógica desde el ancestro común. [CI intermedia](https://github.com/Edam-glitch/Kiani/actions/runs/50475645191) 257 Android y 3 OpenMAIC. [CI final](https://github.com/Edam-glitch/Kiani/actions/runs/50476206833) 259 y 3. No sumar suites solapadas. Historial en KIANI-steps-4-7-progress.md y KIANI-V1-ONLINE.md.
- Local en esta entrega, node --test tools/kale-openmaic/fractions.test.mjs, 3 aprobadas sin omisiones. Integración Android nueva aún por comprobar en CI. No se infiere validación física.

## Estado y trabajo pendiente
1. Mantener regresiones corregidas y auditar componentes históricos sin perder datos.
2. Entrada online y Google probada en emulador. Pendiente emisor autorizado y OAuth físico.
2.5. Recuperación P1 y manual previa. Comprobar cobertura real de ajustes, inventario, monedas, partidas y progreso por titular. Pendiente transporte físico.
3. Flujo P1 integrado en base. Verificar continuidad, sesión y cambio de nivel en combinación.
4. Se integra en el lector nativo la lección de fracciones generada por @openmaic/dsl 0.14.0, solo en autoría, MIT, lock y atribución en tools/kale-openmaic. Sin proveedor generativo acreditado. Mantener contenido revisado, evaluar alternativas gratuitas compatibles con menores.
5. Elección de métodos en la base. Pendiente demostrar conductas diferenciadas de los quince enfoques.
6. Recomendación desde P1 existente. Falta ampliar adaptación y comprobar ajustes manuales.
7. Conservar cuatro cursos, pausa y profesor. Comprobar voz, gestos y 3D en dispositivo.
8. Pendiente integrar evaluación por competencias y retorno a KALE.
9. Auditar recursos y modalidades antes de ampliar. Sin nuevas dependencias Android.
10. Localizar fuentes autorizadas y conectar material de vida por nivel.
11. Comparar arcade fcc4ab9a con esta rama sin perder guardados. Validar cada juego en Android.
12. QA privado confirmado. [Preflight](https://github.com/Edam-glitch/Kiani-QA/actions/runs/47259667325) falló al comprobar credenciales. Sin nueva APK verificada. No sustituir firma ni exponer secretos.

## Continuidad
Verificar resultados del CI maestro, corregir fallos reales y probar continuidad de lección tras cierre, identidad y restauración. En paralelo avanzar tareas independientes. Registrar fecha, SHA de código, enlaces de CI, pruebas, licencias, bloqueos y evidencias sin datos sensibles. No certificar lo pendiente.

## 19/12/2026 · Segunda tanda
- Integración de código ac7cc7ccc3f78bc4ca984eac2387e3b0d708ff10. [CI 50531998771](https://github.com/Edam-glitch/Kiani/actions/runs/50531998771) confirmó 34 pruebas de reglas y dos recorridos de registro. Consultar resultado JVM y DSL al finalizar.
- Pasos 3 a 5. Rechazar evidencia de actividad ambigua, repetida o con índice no positivo antes de recomendar un método en KALE. No modificar el perfil ni sus respuestas. Se añade prueba de regresión. Pendiente resultado de CI para esta revisión.
- Paso 11. Frente a la base maestra, la rama preparacion/arcade-moderno-deepseek fcc4ab9a713064da92d808debd24e7b1191e1ab3 solo aporta tres scripts de empaquetado, no cinco juegos nuevos. Incorporada la corrección de UID de audio Tycoon. Se conserva el tratamiento moderno de texturas portátiles de la rama online. No se sustituye por una configuración de compresión distinta sin pruebas de dispositivo.
- python3 -B tools/dev/test_tycoon_audio.py falló antes y pasó después (1 caso, dos pasadas del conversor). Godot 4.8 headless importó una escena mínima de prueba con tono sintético de 440 Hz y cargó AudioStreamWAV con duración positiva. Es una comprobación de recurso, no jugabilidad. Sin nuevas bibliotecas de aplicación. Verificar los cinco paquetes en Android y revisar los límites del respaldo del perfil conectado.

## 19/12/2026 · Verificación y protección de recursos
- [Integración ac7cc7cc](https://github.com/Edam-glitch/Kiani/actions/runs/50531998771) aprobada. 267 JVM/Robolectric, 6 OpenMAIC, 34 Firestore y 2 ejecuciones de registro = 309. Kotlin generado reproducible. En fc1a2448b383a4abde450086a8bb1557c9e0b13c comprobados los 20 archivos conjuntos contra GitHub. [Ejecución 50532257508](https://github.com/Edam-glitch/Kiani/actions/runs/50532257508) tuvo un fallo de resolución del plugin Foojay antes de compilar. Se reintentó solo el trabajo fallido.
- Arcade. El reemplazo por nombre parcial cambiaba también doubleclick.ogg y recursos ajenos. Falló en los cuatro directorios de prueba. Corregido por coincidencia de ruta completa entre comillas. Una segunda regresión detectó sobrescritura de WAV existente. Se detiene la conversión ante colisión sin tocar ambos originales. python3 -B tools/dev/test_tycoon_audio.py aprobó 3/3 con FFmpeg real y recursos temporales. Solo scripts y documentación desde fc1a2448. La suite Android no prueba estos scripts. Pendiente validar referencias dinámicas, música en bucle y los cinco juegos completos.
- Revisión 2.5 en fc1a2448. KianiAutoBackup prepara instantáneas de progreso y P1 por separado. KianiRoomSyncStore.snapshotForBackup requiere activeId y añade partidas y ajustes. MainActivity consulta ConnectedProfileAccess.restoreAutomatic para P1. No dar por demostrada la restauración de los demás datos con Google por las pruebas de P1. Siguiente tarea ejecutable: probar la ruta de titular conectado desde sesión verificada hasta captura y recuperación de partidas, ajustes e inventario en el mismo UID y rechazo de otro. No usar saldo en caché como autoridad. Si hace falta un transporte real, continuar pruebas aisladas de continuidad de las lecciones y voz.

## Verificación de entrega · 19 de diciembre de 2026
- [d9ca826f](https://github.com/Edam-glitch/Kiani/commit/d9ca826ff8ed2abf27e28bf1d6da8abc5a36d856) verificado en GitHub. Además de las tres pruebas de Python, Godot 4.8 headless importó y cargó 4/4 escenas mínimas tras convertir tonos sintéticos de 0,2 s con FFmpeg 7.1.6. Directorios de ensayo platformer, city-builder, farm y tycoon. Cada escena instanció un AudioStreamPlayer con un AudioStreamWAV de duración positiva. No se ejecutaron los juegos completos ni se probó salida física. Sin cambios Android desde fc1a2448.
- Paso 2.5. ConnectedProfileAutoBackupTest comprueba que restaurar P1 no crea la identidad local activa. Determinar cómo se vinculan las demás categorías al titular verificado antes de extender la cobertura. No crear sesiones locales alternativas ni autorizar importaciones cruzadas.
- [CI fc1a2448, reintento](https://github.com/Edam-glitch/Kiani/actions/runs/50532257508) finalizado con éxito. 268 JVM/Robolectric, 0 fallos, 0 errores, 0 omitidas. 6 OpenMAIC y contenido reproducible, 34 reglas Firestore y 2 recorridos en registro. Total 310 ejecuciones aprobadas. No sumar las de revisiones anteriores. El reintento resolvió la dependencia sin cambiar versiones. No hay nueva APK ni validación física.

## 19/12/2026 · Inicio comprobable de Mochi Evaluador
- Se añadió una decisión adaptativa determinista al cierre de las prácticas verificadas de los cuatro cursos. Usa únicamente respuestas correctas: 2/2 permite avanzar con repaso espaciado; 1/2 propone recuperación activa; 0/2 refuerza por dominio. Nunca usa tiempo, velocidad de lectura ni borradores.
- El estudiante conserva el control: puede terminar o repetir con el método sugerido. La repetición vuelve a retos reales y no inventa una calificación, Koins ni evidencia remota.
- Pruebas unitarias cubren los tres resultados y conteos inválidos. Pendiente CI de esta revisión, persistir la evidencia conectada y enlazarla con la siguiente clase/KALE. Esto inicia el paso 8; no lo certifica.

## Verificación CI del evaluador · 19/12/2026
- Código [eec860d4](https://github.com/Edam-glitch/Kiani/commit/eec860d4c5f135a3cbdb0f7ca2c945ad18976242); [CI 50539444013](https://github.com/Edam-glitch/Kiani/actions/runs/50539444013) aprobada.
- 272/272 JVM y Robolectric en 72 suites, 0 fallos, 0 errores, 0 omitidas; compilación Kotlin correcta. 6/6 controles OpenMAIC y contenido reproducible. 34/34 reglas Firestore. Dos recorridos aislados de registro/Auth + Firestore (base predeterminada y nombrada) concluyeron correctamente. No sumar revisiones anteriores.
- Paso 8 queda **iniciado y probado automáticamente**, no completo: el resultado adapta la repetición dentro de la práctica. Falta persistencia conectada, retorno a KALE/siguiente clase, respuestas abiertas y validación Android física. Sin APK nueva.
- Próxima tarea ejecutable: registrar una evidencia mínima de la práctica verificada en el perfil conectado sin duplicar recompensas ni aceptar el cliente como autoridad de Koins; usarla para elegir refuerzo o siguiente clase con pruebas de reintento.

## 19/12/2026 · Evidencia conectada de Mochi Evaluador
- Código [fe95a904](https://github.com/Edam-glitch/Kiani/commit/fe95a90477b27b0c8016a3c58c5a7647af7f73f2). La práctica nativa genera un UUID por intento y escribe un documento de evaluación inmutable con ID determinista. Un reintento lee y acepta solo la misma evidencia; nunca actualiza otra versión.
- La ruta es cuenta Google activa → LearnScreen → MentiViewModel → MentiFirestoreRepository. Verifica UID, registro y diagnóstico terminados. Registra curso, método, aciertos, total, nota y siguiente refuerzo; no cambia tema, racha, XP, inventario, Koins ni recompensas.
- La interfaz informa guardando, guardado o error y permite reintento explícito conservando el mismo intento. Las pruebas cubren propietario ajeno, conteos inválidos, ausencia de campos de premios, ID estable y recorrido Compose 2/2 hasta estado guardado.
- [CI 50547755370](https://github.com/Edam-glitch/Kiani/actions/runs/50547755370), reintento del trabajo unitario tras fallo transitorio de resolución Foojay: **276/276 JVM/Robolectric, 74 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; 34/34 Firestore; dos recorridos de registro/Auth + Firestore aprobados**. No sumar revisiones anteriores.
- Correcciones durante la tanda: visibilidad Kotlin de contratos internos y una prueba UI que reiniciaba el efecto por la identidad de la lambda. No se desactivaron pruebas.
- Paso 8 avanza a evidencia conectada compilada y probada automáticamente. Pendiente usar la nueva evaluación para elegir la próxima clase y actualizar el perfil adaptativo sin duplicar recompensas, además de respuestas abiertas y validación física. Sin APK nueva.


## 19/12/2026 · Retorno de la evaluación a la siguiente práctica
- Código [0e055ed2](https://github.com/Edam-glitch/Kiani/commit/0e055ed2cf338ea5e58990cd06c4f890ddc73f6e). La evidencia inmutable de cada curso revisado queda en un alcance separado `verified_<curso>`; no se confunde con una evaluación ordinaria ni actualiza el tema, Koins o recompensas.
- LearnScreen toma únicamente el resultado válido más reciente de la cuenta activa. 2/2 selecciona repetición espaciada; al menos la mitad selecciona recuperación activa; menos de la mitad selecciona aprendizaje por dominio. Ignora registros ajenos, alcances ordinarios, conteos inválidos y nunca usa velocidad.
- [CI 50552102120](https://github.com/Edam-glitch/Kiani/actions/runs/50552102120): **278/278 JVM/Robolectric, 74 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- La primera ejecución 50551509466 detectó dos expectativas de prueba que usaban `percentage` en lugar del ID real `percent`. Se corrigieron las pruebas sin debilitar la lógica; la segunda ejecución quedó verde.
- Paso 8 ya conecta evaluación objetiva → evidencia remota → método de la próxima práctica. Sigue abierto: respuestas abiertas verificables sin proveedor restringido, actualización acumulativa del perfil y validación Android física. Sin APK nueva.


## 19/12/2026 · Respuestas abiertas locales en Mochi Evaluador
- Código [321a5a09](https://github.com/Edam-glitch/Kiani/commit/321a5a09ec8769675df6f36369701e8f4107de2a). Cada uno de los cuatro cursos revisados añade un tercer reto abierto: porcentaje, ecuaciones, comprensión lectora y ciclo del agua.
- La corrección usa rúbricas locales explícitas y revisadas; no llama a Gemini, no envía el texto a un proveedor y no guarda la respuesta. Solo persiste aciertos/total. Rechaza respuestas vacías, demasiado largas y patrones de correo o teléfono. La interfaz informa que no se incluya información personal.
- La evidencia adaptativa ahora registra 3 retos. El resultado sigue sin usar velocidad ni otorgar Koins; el tercer reto entra en el refuerzo y la recomendación de la siguiente práctica.
- [CI 50557300217](https://github.com/Edam-glitch/Kiani/actions/runs/50557300217): **279/279 JVM/Robolectric, 74 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- La primera ejecución 50556776297 conservó tres recorridos UI antiguos de dos retos y falló. Se ampliaron para realizar la respuesta abierta real y comprobar progreso/aislamiento; no se retiraron aserciones.
- Paso 8 ya combina selección/ejercicios objetivos con una respuesta abierta revisada y conecta el resultado a la próxima práctica. Sigue abierto: ampliar competencias y evolución acumulativa del perfil, prueba Android física y APK privada firmada.


## 19/12/2026 · Adaptación acumulativa por evidencia reciente
- Código [346ec462](https://github.com/Edam-glitch/Kiani/commit/346ec462a378962e9d0e8af8adc7e3635a1ca59a). KALE ya no decide el método por un único intento aislado: usa como máximo los cinco resultados válidos más recientes del mismo titular y curso.
- Ignora registros ajenos, cursos ordinarios y conteos inválidos. Solo propone repetición espaciada si el intento más reciente es perfecto y el conjunto conserva al menos 80 %; con 50 % o más propone recuperación activa y por debajo propone dominio. No usa velocidad, tiempo, borradores ni etiquetas permanentes.
- [CI 50562420196](https://github.com/Edam-glitch/Kiani/actions/runs/50562420196): **280/280 JVM/Robolectric, 74 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Paso 8 dispone ahora de ejercicios objetivos, respuesta abierta local, evidencia inmutable, adaptación de la siguiente práctica y ventana acumulativa reciente. Sigue pendiente validación Android física y ampliar el modelo de competencias a contenidos fuera de los cuatro cursos revisados. Sin APK nueva.


## 19/12/2026 · Selección de multimedia real por método KALE
- Código [97ae211c](https://github.com/Edam-glitch/Kiani/commit/97ae211c3bb4522cfa3d5684ae155ca3e49ece41). El paso 9 comienza con una política verificable que elige entre texto, voz del dispositivo, manga empaquetado y actividad interactiva según el método KALE y los recursos realmente disponibles.
- La práctica siempre conserva texto, voz y retos interactivos. Solo ofrece manga cuando el curso del agua dispone del recurso revisado; si un método solicita un formato ausente, vuelve a texto en vez de simular vídeo, 3D o una simulación inexistente.
- La interfaz muestra el formato recomendado y su motivo. Se añadieron pruebas unitarias del selector y una prueba de interfaz del cambio voluntario de método.
- [CI 50578989109](https://github.com/Edam-glitch/Kiani/actions/runs/50578989109): **282/282 JVM/Robolectric, 75 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Esto inicia el paso 9, pero no lo completa: siguen pendientes recursos reales de simulación/animación compatibles, ampliación fuera de los cuatro cursos, validación Android física y APK privada firmada. No se añadieron dependencias ni se generó APK.


## 20/12/2026 · Primera práctica verificada de conocimientos para la vida
- Código [2fe9496d](https://github.com/Edam-glitch/Kiani/commit/2fe9496d28be8f2edce59a7f34a86f896e14f6c8). El paso 10 comienza con «Presupuesto personal» dentro del mismo catálogo, motor KALE, Mochi Profesor y Mochi Evaluador de los cuatro cursos anteriores.
- Integra seis ejercicios revisados sobre ingresos, gastos y saldo, más una respuesta abierta con rúbrica local. No llama a IA externa, no pide datos bancarios, no cuenta crédito como ingreso, no almacena el texto libre y no entrega Koins por la evaluación.
- El curso aparece en la biblioteca de práctica, conserva progreso aislado por titular/curso, admite los 15 métodos disponibles y habilita un proyecto de presupuesto con datos ficticios. Solo temas y materias de una lista estricta pueden entrar al contenido verificado.
- [CI 50584076963](https://github.com/Edam-glitch/Kiani/actions/runs/50584076963): **282/282 JVM/Robolectric, 75 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Esto inicia el paso 10, pero no lo completa: faltan ciudadanía, seguridad digital, primeros auxilios con fuentes autorizadas y más habilidades cotidianas; tampoco existe validación Android física ni APK privada nueva.


## 20/12/2026 · Seguridad digital verificable
- Código [ab9d9c22](https://github.com/Edam-glitch/Kiani/commit/ab9d9c220ac9f013b00454c44e4a19d87600591e). El paso 10 añade «Seguridad digital» como sexto curso del catálogo nativo de KALE, Mochi Profesor y Mochi Evaluador.
- Incluye seis decisiones revisadas sobre códigos de verificación, enlaces inesperados, contraseñas distintas, verificación en dos pasos, permisos y actividad desconocida. La respuesta abierta se evalúa localmente y exige no compartir el código y acudir al canal oficial o pedir ayuda.
- Solo títulos y materias de la lista estricta pueden entrar al curso verificado. No pide contraseñas ni códigos reales, no almacena el texto libre, no usa proveedor de IA y no concede recompensas por la evaluación.
- [CI 50589250285](https://github.com/Edam-glitch/Kiani/actions/runs/50589250285): **283/283 JVM/Robolectric, 75 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Paso 10 cuenta ahora con presupuesto personal y seguridad digital verificables. Aún faltan ciudadanía, primeros auxilios con fuentes autorizadas y otras habilidades cotidianas; sin validación Android física ni APK privada nueva.


## 20/12/2026 · Ciudadanía y convivencia con fuentes oficiales
- Código [0a22b2ec](https://github.com/Edam-glitch/Kiani/commit/0a22b2ec021b0c747b6948a0c068ebdffe87aa81) y corrección [7df53014](https://github.com/Edam-glitch/Kiani/commit/7df530148ae3d2defb91fdd91fde56876aa26bf1). El paso 10 añade «Ciudadanía y convivencia» como séptimo curso verificado de KALE y ambos Mochi.
- Incluye seis decisiones y una respuesta abierta sobre respeto de derechos, educación, peticiones respetuosas, convivencia, verificación de hechos y participación pacífica. El alcance se limita a los artículos 23, 67 y 95 de la Constitución; no enseña plazos, trámites ni promete resultados jurídicos.
- Fuentes primarias, alcance y fecha de revisión quedaron registrados en `docs/content-sources/citizenship.md` con enlaces a Función Pública y Secretaría del Senado. La entrada sigue una lista estricta de títulos y materias; el texto libre es efímero y la evaluación no entrega recompensas.
- La primera ejecución 50593785342 detectó que la prueba nueva no importó `assertTrue`; se agregó el import sin retirar comprobaciones. [CI 50594205070](https://github.com/Edam-glitch/Kiani/actions/runs/50594205070): **284/284 JVM/Robolectric, 75 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Paso 10 dispone ahora de presupuesto, seguridad digital y ciudadanía verificables. Siguen pendientes primeros auxilios con fuentes sanitarias autorizadas y otras habilidades; sin validación Android física ni APK privada nueva.


## 20/12/2026 · Primeros auxilios: respuesta segura
- Código [7e674cfc](https://github.com/Edam-glitch/Kiani/commit/7e674cfc232346c78f86946fabe269dc7885f052). El paso 10 añade «Primeros auxilios: respuesta segura» como octavo curso verificado de KALE y ambos Mochi.
- Incluye seis decisiones y una respuesta abierta sobre seguridad de la escena, aviso temprano, información clara, posible lesión de cabeza/cuello/espalda y actuación limitada al nivel de formación. No enseña RCP, maniobras, diagnósticos, medicamentos ni tratamientos, y no sustituye un curso certificado ni al sistema local de emergencias.
- Las fuentes y los límites quedaron registrados en `docs/content-sources/first-aid.md`: Ministerio de Salud de Colombia, OMS y Cruz Roja. El curso evita fijar un número de emergencias porque depende de la ubicación, y su entrada sigue restringida a títulos y materias aprobados.
- [CI 50599786969](https://github.com/Edam-glitch/Kiani/actions/runs/50599786969): **285/285 JVM/Robolectric, 75 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Paso 10 ya dispone de presupuesto, seguridad digital, ciudadanía y respuesta segura a emergencias. Siguen pendientes ahorro ampliado, resolución de problemas y otras habilidades cotidianas; sin validación Android física ni APK privada nueva.


## 20/12/2026 · Partidas arcade aisladas y recuperables
- Código [0c4ebc7e](https://github.com/Edam-glitch/Kiani/commit/0c4ebc7e69b1e169697febed01bdc917f7a584c7). El paso 11 añade pruebas directas del puente de guardado usado por Mochi Obby, Ciudad Kiani, Granja Mochi, Mochi Tycoon y Mochi Heist.
- Se comprobó que los cinco identificadores admitidos se guardan separados por titular, que un estudiante no puede leer las partidas de otro, que una divergencia no sobrescribe progreso y que una actualización esperada conserva una copia anterior.
- También se probaron el rechazo de juegos o JSON inválidos y el bloqueo de dos escritores simultáneos para el mismo perfil. Las partidas continúan incluidas en el respaldo manual cifrado existente; no se habilitó una segunda ruta de guardado.
- La primera ejecución 50611204908 falló porque las pruebas nuevas usaban componentes Android fuera de Robolectric; se corrigió el entorno sin retirar comprobaciones. [CI 50611805389](https://github.com/Edam-glitch/Kiani/actions/runs/50611805389): **288/288 JVM/Robolectric, 76 suites, 0 fallos, 0 errores, 0 omitidas; 6/6 OpenMAIC; Firestore y los dos recorridos aislados de registro/Auth aprobados**.
- Esto fortalece el guardado del paso 11, pero no demuestra todavía jugabilidad ni rendimiento de los cinco juegos en un teléfono. Siguen pendientes empaquetado de recursos Godot, validación Android física y APK privada firmada.


## 20/12/2026 · Reglas de los cinco juegos comprobadas con Godot
- Código [4847152c](https://github.com/Edam-glitch/Kiani/commit/4847152cbef1721a6c5e9a4d1f961b69c5089581). Se habilitó en la rama maestra el flujo gratuito y aislado de Godot 4.7.2 que ya existía, sin APK, credenciales ni servicios de producción.
- [CI Godot 50616362250](https://github.com/Edam-glitch/Kiani/actions/runs/50616362250) aprobó el aislamiento y recorrido del guardado, checkpoints de Mochi Obby, economía de Ciudad Kiani, reglas de Granja Mochi y Mochi Tycoon, más **55 comprobaciones de Mochi Heist**.
- [CI Android 50616362194](https://github.com/Edam-glitch/Kiani/actions/runs/50616362194) aprobó **288/288 JVM/Robolectric en 76 suites**, 6/6 OpenMAIC, Firestore y los dos recorridos aislados de registro/Auth.
- Esto valida reglas y persistencia en ejecución real de Godot sin interfaz; no equivale a jugabilidad visual, rendimiento ni controles físicos en Android. Continúan pendientes construir los cinco paquetes desde fuentes fijadas, comprobarlos dentro de una APK privada y probarlos en un dispositivo.


## 20/12/2026 · Cinco juegos construidos dentro de Android
- Código [f0081364](https://github.com/Edam-glitch/Kiani/commit/f008136444a6c0de18a87414f9d94cbd45ab84b8). Se habilitó en la rama maestra el flujo aislado que reconstruye fuentes fijadas, ensambla, prueba y exporta Mochi Obby, Ciudad Kiani, Granja Mochi, Mochi Tycoon y Mochi Heist.
- Se corrigió la liberación de audio al cerrar Obby. La etapa que antes fallaba por `walking.wav` retenido terminó sin errores ni recursos filtrados. Los cinco paquetes pasaron su ciclo de carga/cierre; Mochi Heist aprobó 55 comprobaciones.
- [CI arcade 50622913497](https://github.com/Edam-glitch/Kiani/actions/runs/50622913497) construyó Android con los cinco paquetes más Mochi Profesor y verificó byte a byte los seis `.pck` dentro del APK interno, con una sola biblioteca Godot para cada ABI `arm64-v8a` y `x86_64`.
- [CI principal 50622913451](https://github.com/Edam-glitch/Kiani/actions/runs/50622913451) quedó verde con **288/288 JVM/Robolectric en 76 suites**, 6/6 OpenMAIC, Firestore y ambos recorridos aislados de registro/Auth. [CI headless 50622913434](https://github.com/Edam-glitch/Kiani/actions/runs/50622913434) también quedó verde.
- Estado preciso: los cinco juegos están **ensamblados, ejecutados sin interfaz y compilados dentro de una construcción Android aislada**. Aún no están validados físicamente: faltan controles táctiles, apariencia, FPS, memoria, pausa/reanudación, inicio de sesión real y actualización con conservación de datos. El APK efímero de CI no se publicó ni se presentó como entrega.


## 20/12/2026 · Resolución de problemas cotidianos y bloqueo de APK privada
- Código [18e9602c](https://github.com/Edam-glitch/Kiani/commit/18e9602ca5ea12072d9c1324565e0b65f5cfd55e). El paso 10 añade «Resolución de problemas cotidianos» al catálogo nativo de KALE y ambos Mochi, con seis decisiones revisadas, explicación abierta local y proyecto ficticio.
- La secuencia se limita a explorar/comprender, formular, planificar/ejecutar y revisar/ajustar. No etiqueta capacidad, no usa el tiempo para calificar, no guarda texto libre ni concede recompensas. Fuente y límites: `docs/content-sources/problem-solving.md`, basada en el marco oficial PISA de la OECD.
- [CI principal 50629068705](https://github.com/Edam-glitch/Kiani/actions/runs/50629068705): **289/289 JVM/Robolectric en 76 suites**, 6/6 OpenMAIC, Firestore y ambos recorridos aislados de registro/Auth. La reconstrucción arcade redundante [50629068652](https://github.com/Edam-glitch/Kiani/actions/runs/50629068652) también aprobó los cinco juegos dentro de Android.
- El repositorio `Edam-glitch/Kiani-QA` fue verificado como privado y con permiso de escritura. Su preflight 47259667325 confirma que faltan los secretos existentes esperados `DEBUG_KEYSTORE_B64` y `GOOGLE_SERVICES_JSON_B64`; por ello no puede producirse una APK privada actualizable sin intervención del propietario. No se cambió la huella autorizada `c1233b470036d560250a6322d8ee0b9c3f8a3c`.
- [8781a3bd](https://github.com/Edam-glitch/Kiani/commit/8781a3bd5927fa0155790ae0ff0ffb7c6535353e) limita el CI pesado de arcade a archivos de juegos, evitando reconstruirlos al cambiar cursos.


## 20/12/2026 · Ahorro con una meta verificable
- Código [2275d65b](https://github.com/Edam-glitch/Kiani/commit/2275d65be72242af5a45798909d04b55dcaf14a7). El paso 10 añade «Ahorro con una meta» como décimo curso nativo conectado a KALE y ambos Mochi.
- Incluye seis ejercicios revisados, explicación abierta local y proyecto ficticio para definir meta, monto, plazo, aporte posible, avance y ajuste. No solicita cuentas ni saldos reales, no recomienda productos o crédito, no promete rendimientos y no concede recompensas por la reflexión.
- Fuentes y límites: `docs/content-sources/savings.md`, con recursos oficiales de BanRep Educa y la Superintendencia Financiera de Colombia.
- La primera tentativa del [CI 50647553814](https://github.com/Edam-glitch/Kiani/actions/runs/50647553814) no llegó a compilar por una descarga transitoria del complemento público Foojay. Se reejecutaron solo los trabajos fallidos, sin cambiar código ni pruebas: **290/290 JVM/Robolectric en 76 suites, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**.
- Estado: avance verificable del paso 10, no finalización. Pendientes otras habilidades cotidianas, integración adaptativa adicional, validación Android física y APK privada firmada. Próxima tarea ejecutable sin credenciales: conectar una política de presentación accesible y reversible a la práctica KALE, usando preferencias confirmadas sin fijar capacidades.


## 20/12/2026 · Presentación KALE adaptativa y reversible
- Código [64d4e8e2](https://github.com/Edam-glitch/Kiani/commit/64d4e8e2090dd447bca20f3469cff1bfa9d52b13). El paso 6 añade tres presentaciones reales a las prácticas KALE: clásica, enfocada y guiada.
- El modo automático usa la recomendación educativa vigente para ajustar espaciado y disponibilidad inicial de la regla/ejemplo. El estudiante puede elegir cualquiera de los tres modos o volver a Automática; la elección queda separada por titular y curso.
- La política no cambia escala tipográfica, alto contraste, calificación, recompensas, dificultad ni evidencia. Las preferencias de Accesibilidad continúan teniendo prioridad y ningún modo se presenta como capacidad o diagnóstico.
- [CI 50653920520](https://github.com/Edam-glitch/Kiani/actions/runs/50653920520): **294/294 JVM/Robolectric en 77 suites, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**. Incluye pruebas de los tres modos, reversibilidad y cambio visible con accesibilidad ampliada.
- Estado: avance verificable del paso 6, no finalización ni validación física. Próxima tarea ejecutable: comprobar que la preferencia de presentación se incluye sin colisiones en respaldo/restauración y ampliar la adaptación a ritmo/dificultad sin penalizar lentitud.


## 20/12/2026 · Respaldo de la presentación KALE por titular
- Código [31761bec](https://github.com/Edam-glitch/Kiani/commit/31761bec233ef6967533a0c394a805c3ad61ba63) y corrección de prueba [fd88ffb6](https://github.com/Edam-glitch/Kiani/commit/fd88ffb6c577e565c1735e5bdf678f34a594fe4e). La elección clásica, enfocada, guiada o automática ya viaja en el respaldo lógico automático y en la recuperación manual cifrada.
- La captura conserva únicamente la preferencia del titular activo y de cada curso permitido. La restauración rechaza valores desconocidos antes de escribir, no mezcla perfiles y en modo «rellenar faltantes» no reemplaza una elección actual.
- [CI 50661545794](https://github.com/Edam-glitch/Kiani/actions/runs/50661545794): el intento inicial de Android volvió a quedar bloqueado por la descarga pública transitoria de Foojay; el reintento terminó verde con **294/294 JVM/Robolectric en 77 suites, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**.
- Estado: respaldo/restauración automática y manual de esta preferencia implementados y probados automáticamente; no validados físicamente en Android. Próxima tarea ejecutable: adaptar ritmo y dificultad con controles reversibles, sin penalizar lentitud ni alterar evidencia.


## 20/12/2026 · Ritmo y dificultad KALE reversibles
- Código culminado en [b732ad73](https://github.com/Edam-glitch/Kiani/commit/b732ad73e79f4e672e34bdea19cba5d59af415d5). Se añadió una política de sesión real con ritmo automático, breve o completo y nivel automático, con apoyo, estándar o desafío.
- El modo breve evalúa dos retos revisados y el completo tres; cada resultado se calcula contra el total realmente presentado. No hay cronómetro, penalización por lentitud ni inferencia de capacidad. El nivel automático solo usa respuestas verificadas; los controles manuales son reversibles y reutilizan ejercicios ya revisados.
- Ritmo y nivel se guardan por titular y curso, entran en Android Auto Backup y en la recuperación manual cifrada, excluyen otros perfiles y rechazan valores manipulados antes de restaurar.
- [CI 50679278650](https://github.com/Edam-glitch/Kiani/actions/runs/50679278650): **299/299 JVM/Robolectric, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**. Incluye política, pantalla, sesión breve y respaldo/restauración.
- Estado: implementado, integrado, compilado y probado automáticamente; pendiente validación visual/física Android. Próxima tarea ejecutable: ampliar la regresión visual y de accesibilidad de estos controles en pantallas estrechas y texto grande, y corregir cualquier desbordamiento real.


## 20/12/2026 · Regresión visual accesible de controles KALE
- Código [23a60d4e](https://github.com/Edam-glitch/Kiani/commit/23a60d4ebb5ec9062c5ea704229a1b5218cb1c65) y prueba [8f111dc9](https://github.com/Edam-glitch/Kiani/commit/8f111dc95a0ebf6182de435e8ee47700537416e9). Los selectores de ritmo y nivel dejaron de competir en una fila horizontal: ahora ocupan líneas completas, conservan jerarquía y tienen objetivos táctiles mínimos de 48 dp.
- La regresión reproduce 320 dp de ancho, 568 dp de alto, texto al 135 % y alto contraste; abre ambos menús, cambia a sesión breve con apoyo y verifica que controles, resumen y botón de inicio siguen visibles y utilizables.
- [CI 50685663683](https://github.com/Edam-glitch/Kiani/actions/runs/50685663683): **300/300 JVM/Robolectric, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**.
- Estado: desbordamiento preventivo corregido y accesibilidad visual comprobada automáticamente; pendiente dispositivo Android físico. Próxima tarea ejecutable: revisar el recorrido Mochi Evaluador y completar la unión entre resultado tradicional, decisión adaptativa y próxima clase sin recompensas no verificadas.


## 20/12/2026 · Mochi Evaluador combina resultado y ruta adaptativa
- Código [2df5c9f0](https://github.com/Edam-glitch/Kiani/commit/2df5c9f0770b965f1b266c504d4b20b534ed98b3), interfaz [5cc80038](https://github.com/Edam-glitch/Kiani/commit/5cc80038b486cefec4f8c8e9bce5cf013de1f94e) y cobertura final [12473c95](https://github.com/Edam-glitch/Kiani/commit/12473c9531e8091b72f0adce7798de80338e63c3).
- La pantalla final muestra a Mochi Evaluador, porcentaje y conteo tradicional, estado de dominio, explicación adaptativa y próxima clase recomendada. El cálculo solo usa respuestas revisadas; no usa tiempo, velocidad ni borradores.
- Dominio propone siguiente objetivo con repaso espaciado; avance parcial conserva la habilidad con recuperación activa; resultado bajo vuelve al fundamento con aprendizaje por dominio. No concede Koins ni premios automáticamente: la evidencia debe guardarse primero.
- El primer intento del [CI 50692081639](https://github.com/Edam-glitch/Kiani/actions/runs/50692081639) quedó bloqueado por la descarga transitoria de Foojay. El reintento reveló tres pruebas visuales que aún exigían el texto anterior; se conservaron y actualizaron para comprobar la nueva salida completa. [CI 50692858642](https://github.com/Edam-glitch/Kiani/actions/runs/50692858642) verde: **304/304 JVM/Robolectric, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**.
- Estado: paso 8 avanzado con combinación tradicional/adaptativa real, compilada y probada automáticamente; pendiente validación física. Próxima tarea ejecutable: prueba integral desde resultado guardado hasta recomendación de la siguiente clase al reabrir el curso.


## 20/12/2026 · Reapertura adaptativa con evidencia aislada
- Prueba [9fe97f63](https://github.com/Edam-glitch/Kiani/commit/9fe97f63063d895756fce5182e5084f385b5b400) y corrección de expectativa [53641311](https://github.com/Edam-glitch/Kiani/commit/53641311ccce08aeeecf7414d9abd6ee4f958295).
- La prueba de interfaz abre porcentajes con la recomendación conectada, sale, incorpora un resultado verificado y vuelve a abrir el curso. Comprueba que Mochi cambia la práctica a aprendizaje por dominio y explica la adaptación.
- Se incluyen a propósito un resultado perfecto de otro titular y otro curso; ninguno altera la recomendación. Así se cubre el aislamiento visible por cuenta y tema, además de las pruebas de dominio y repositorio ya existentes.
- El primer [CI 50698640576](https://github.com/Edam-glitch/Kiani/actions/runs/50698640576) detectó una expectativa con el nombre interno «Recuperación activa» mientras la interfaz muestra correctamente «Práctica de recuperación». Se corrigió solo la expectativa, sin tocar lógica ni reducir cobertura. [CI 50699290878](https://github.com/Edam-glitch/Kiani/actions/runs/50699290878) verde: **305/305 JVM/Robolectric, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**.
- Estado: recorrido guardado → cierre → reapertura → adaptación implementado previamente y ahora comprobado extremo a extremo en interfaz; pendiente validación física Android. Próxima tarea ejecutable: comprobar restauración del curso tras recreación de proceso y que una evidencia nueva no deja un método guardado obsoleto.


## 20/12/2026 · Método KALE actualizado sin pisar la elección del estudiante
- Código y pruebas [1161082c](https://github.com/Edam-glitch/Kiani/commit/1161082cf89fad85eaab012292026b9c8686e231), importación corregida [6676ca66](https://github.com/Edam-glitch/Kiani/commit/6676ca66bc4a47932968264682e99ba2e83ab24a) y restauración explícita [00ff6d3b](https://github.com/Edam-glitch/Kiani/commit/00ff6d3bed497623483717a3af6cde04de5aa1ac).
- Si el método seguía en automático, una recomendación nueva basada en evidencia verificada reemplaza el valor anterior al volver a la pantalla, incluso después de restaurar el estado de Android. Si el estudiante eligió un método manualmente, su elección prevalece.
- El cambio solo ocurre antes de iniciar los retos. Una práctica en curso no cambia de método a mitad de respuesta ni altera retroactivamente la evidencia.
- [CI 50704239687](https://github.com/Edam-glitch/Kiani/actions/runs/50704239687) detectó que faltaba importar una aserción de la prueba; se corrigió sin tocar la lógica. [CI 50704603774](https://github.com/Edam-glitch/Kiani/actions/runs/50704603774) quedó verde con 307 pruebas. La cobertura de restauración se añadió después y [CI 50718441958](https://github.com/Edam-glitch/Kiani/actions/runs/50718441958) terminó verde con **308/308 JVM/Robolectric, 0 fallos, 0 errores y 0 omitidas; 6/6 OpenMAIC; Firestore y ambos recorridos aislados de registro/Auth aprobados**.
- Estado: adaptación automática y control voluntario integrados, compilados y probados con recomposición y restauración; pendiente validación física Android. Próxima tarea ejecutable: probar que una recomendación recibida durante un intento no cambia el método registrado y solo se aplica a la siguiente práctica.

## 20/12/2026 · Método de evidencia congelado por intento
- Rama: `chatgpt/kiani-master-integration`. Prueba: `0ebc656d0560f8ff633914330adba45d431742a6`; corrección de compilación: `decf8a40d9a82e39da25f930e63928b2304d3de5`.
- Modificado: `KaleVerifiedEvidenceUiTest.kt`.
- Resultado: una recomendación verificada que llega después de empezar no altera el método del intento activo ni el método guardado en su evidencia. Al comenzar el siguiente intento se aplica la recomendación nueva. La prueba también confirma que el guardado se ejecuta una sola vez.
- [CI 50725493773](https://github.com/Edam-glitch/Kiani/actions/runs/50725493773) reprodujo una importación de aserción ausente; no era un defecto de producto. [CI 50725519219](https://github.com/Edam-glitch/Kiani/actions/runs/50725519219) verde tras corregirla: 309/309 JVM/Robolectric en 80 suites, 6/6 OpenMAIC, 34/34 reglas Firestore y dos recorridos aislados de registro/Auth; 0 fallos, errores u omisiones.
- Estado: integrado, compilado y probado automáticamente; no validado físicamente. Próxima tarea sin credenciales: comprobar que reintentar el guardado fallido conserva tanto el identificador como el método del intento, incluso si llega una recomendación nueva. Sin APK nueva.

## 21/12/2026 · Reintento real de evidencia sin mutar el intento
- Prueba inicial: `64a7833f6ed6e489d7a107d04b008b6f934115b3`; diagnóstico de espera: `14a887beecbbd304091ab8e7275a2432927996a8`; corrección de producto: `37d1780be3f70b5a85f5c22e59e94ee4ac57de92`.
- Modificados: `VerifiedMathPractice.kt` y `KaleVerifiedEvidenceUiTest.kt`.
- La prueba simuló un fallo de red en la primera escritura y reveló que el botón visible no relanzaba el guardado. La ruta corregida ejecuta una corrutina única desde el botón, muestra estado de guardado y reutiliza el mismo UUID, curso, puntuación y método del intento. Una recomendación llegada durante la práctica no contamina la evidencia; solo se aplica al siguiente intento. El control desaparece mientras guarda para impedir clics repetidos.
- [CI 50731680251](https://github.com/Edam-glitch/Kiani/actions/runs/50731680251) y [CI 50732371827](https://github.com/Edam-glitch/Kiani/actions/runs/50732371827) reprodujeron el fallo antes de la corrección. [CI 50733667755](https://github.com/Edam-glitch/Kiani/actions/runs/50733667755) verde: 310/310 JVM/Robolectric en 80 suites, 6/6 OpenMAIC, 34/34 reglas Firestore y dos recorridos aislados de registro/Auth; 0 fallos, errores u omisiones.
- Estado: defecto corregido, integrado, compilado y probado automáticamente; no validado físicamente. Próxima tarea sin credenciales: restaurar el estado de error tras recreación de proceso y comprobar que el reintento conserva el UUID y método originales. Sin APK nueva.


### OpenMAIC · opciones equivalentes (base 0252789)
- tools/kale-openmaic/compile.mjs y compile.test.mjs comparan etiquetas con NFC y espacios unificados. Se mantienen distintos 10² y 102. Solo cambia la comparación.
- Regresión reproducida antes del ajuste. Después, node --test 8/8 y node compile.mjs --check conforme. Sin ejecutar Android, Firestore ni compile_applet localmente.
- 0252789 ya añade la prueba de restauración KALE. Verificarla en CI. Priorizar la entrada privada sin login sobre el flujo Google del plan anterior, con internet obligatorio y aislamiento del perfil.

### Entrada privada sin login · base cf50113
- MainActivity.kt y KianiOnlineGate.kt exigen internet validado sin condicionar la entrada a Firebase. PrivateEntry.kt reutiliza la ruta de LocalClassicEntryFixture.kt con Room, perfil P1 y panel clásico. Declaración de edad antes de abrir el perfil, sin verificación documental. Recuperación desactivada en el arranque privado. No migra cuentas Google.
- RegistrationUiTest.kt incorpora cobertura del acceso previo al perfil. Seis controles estáticos de ruta y git diff --check correctos. Sin Gradle ni SDK Android local, Robolectric pendiente. Sin APK.
- Siguiente: comprobar CI, recorrer alta y reentrada en Room, revisar textos de cuenta en ajustes y conectar persistencia de evidencias KALE al perfil local. No asumir paridad con Firestore.

### Evidencias KALE privadas · base 6c9b78c
- CI 50858675274 del acceso privado confirmada por API REST GitHub (3 trabajos correctos). Si el conector devuelve vacío, consultar actions/runs?head_sha=SHA.
- PrivateEntry.kt y LocalMentiViewModel.kt conectan el guardado y refresco del perfil. KianiEducationRepository.kt, KianiDatabase.kt y EducationalRecords.kt guardan intentos por UUID en Room bajo protección educativa, con secuencia independiente por perfil y sin recompensas. KianiDatabaseTest.kt añade regresión de reintentos, orden, aislamiento y saldo.
- SQLite en memoria comprobó consulta de conteo real, aislamiento, clave única y orden simulado. git diff --check correcto. Pendientes Robolectric y CI del cambio, sin prueba física. Siguiente: comprobar CI y revisar ajustes privados y reentrada. La evidencia queda en la instalación, fuera del respaldo de cuentas.

### Ajustes del perfil privado · base af74357
- CI 50860486688 correcta para la persistencia KALE. PrivateEntry.kt y MainActivity.kt comunican el modo privado a ProfileScreen.kt y excluyen el respaldo de cuenta. Se indica dónde se conserva el progreso y cómo volver a la bienvenida. LocalMentiViewModel.kt ya no pide recuperar una cuenta ante una identidad local ausente.
- IntegratedProfileTest.kt amplía el recorrido de salida y reentrada para comprobar identidad y resultado P1. Cinco comprobaciones estáticas y git diff --check correctos. Robolectric pendiente de CI. Sin APK.
- Siguiente: verificar la CI y probar el paso desde la confirmación de edad al perfil nuevo y existente en PrivateEntry, incluyendo la reconexión.

### Reconexión y perfil privado · base fed4210
- CI 50862206077 correcta para ajustes y reentrada. KianiOnlineGate.kt retira el contenido sin conexión y conserva el estado guardable de Compose al reconectar. PrivateEntry.kt solicita el modelo tras la declaración de edad.
- IntegratedProfileTest.kt cubre corte durante el alta, bloqueo, recuperación de apodo y nivel, alta y reapertura del mismo perfil en Room. Verificación estática comparada con la base y git diff --check correctos. Falta ejecución Robolectric por CI, sin APK.
- Siguiente: comprobar CI y verificar que KALE recibe la estrategia P1 en la ruta privada además de las evidencias recientes.

### P1 privado y KALE · base d6c5406
- CI 50864007816 correcta para reconexión. PrivateEntry.kt y ProfileNavigation.kt consultan la estrategia del curso con el perfil y nivel activos. ConfirmedPracticeMethod.kt comparte la proyección de ConnectedProfileStore.kt. LearnScreen.kt admite P1 sin exigir el diagnóstico clásico y mantiene la prioridad de evidencias recientes.
- Prueba local de la condición extraída de LearnScreen: 8/8 combinaciones frente a 7/8 antes. RoomProfileStoreTest.kt y KaleTopicPracticeUiTest.kt añaden cobertura del perfil privado, aislamiento y selección de método. Pendiente CI Android, sin APK.
- Siguiente: verificar CI y revisar el flujo de temas privados desde Inicio hasta las prácticas verificadas.

### Inicio privado y catálogo · base 2e719a3
- CI 50866149472 correcta para la proyección P1. HomeScreen.kt muestra las 10 prácticas de KALE y las 3 lecciones de biblioteca con filtro por tema y materia en la ruta privada. MainActivity.kt y LearnScreen.kt consumen la selección una vez, sin generar contenido remoto. La búsqueda privada sustituye al formulario múltiple anterior.
- IntegratedProfileTest.kt añade recorrido P1 → Inicio → Ecuaciones → Aprender. Simulación local sobre los 13 títulos del catálogo, tildes, espacios, materia y ausencia de resultados correcta. git diff --check correcto. Android pendiente de CI, sin APK.
- Siguiente: verificar CI y revisar el retorno desde Aprender a Inicio para retomar prácticas recientes por perfil.

### Última práctica en Inicio · base db7c6e2
- CI 50868029620 correcta para el buscador. HomeScreen.kt muestra el último resultado verificado del perfil privado y abre su curso para practicar de nuevo. KaleVerifiedEvidenceSnapshot.kt y KaleVerifiedPractice.kt comparten validación del titular y de los aciertos. No se presenta como reanudación de una respuesta a medias.
- KaleVerifiedEvidenceSnapshotTest.kt compilado con Kotlin 2.1.21 en /tmp/kiani-kt, JUnit 4.13.2 correcto 3/3. IntegratedProfileTest.kt amplía el recorrido con reapertura de Room y selección de Ciclo del agua. Pendiente CI Android. Sin APK.
- Siguiente: comprobar CI y revisar si Progreso distingue prácticas verificadas, resultados académicos y recompensas.

### Progreso y calificaciones · base 9050de4
- CI 50869898067 correcta para la última práctica. ProgressScreen.kt separa resultados KALE del promedio y del historial académico. KaleVerifiedEvidenceSnapshot.kt agrupa los intentos válidos por curso y perfil, conserva el resultado más reciente y excluye los identificadores reservados incluso si el curso es desconocido. Sin escrituras de saldo.
- KaleVerifiedEvidenceSnapshotTest.kt ejecutado con Kotlin 2.1.21 y JUnit 4.13.2 en /tmp/kiani-kt, 5/5 correctos. KianiNavigationAndStateTest.kt comprueba que una práctica con cero aciertos no reduzca un promedio de 4,6 y que no se cuenten datos de otro perfil. CI Android pendiente. Sin APK.
- Siguiente: confirmar CI y revisar las recomendaciones de Mochi Evaluador en las prácticas con respuestas abiertas y reintentos.

### Mochi Evaluador · base 854925c
- CI 50871833941 falló antes de compilar al resolver Foojay 1.0.0 (job 157020447102). Los otros dos trabajos pasaron. settings.gradle.kts deja de descargar ese complemento de aprovisionamiento de JDK. No hay toolchains declarados y CI ya instala Java 21. Pendiente verificar la compilación completa, incluido Progreso.
- VerifiedPracticeCatalog.kt compara conceptos completos, mantiene juntas las partes decimales y admite variantes explícitas del vocabulario. Sigue siendo una rúbrica de palabras clave. VerifiedPracticeCatalogTest.kt reproduce falsos positivos como 125 por 25 y metal por meta, y comprueba las explicaciones de los diez cursos.
- bash /tmp/kiani-kt/catalog.sh compila catálogo y tutor con las enumeraciones extraídas del código del proyecto. JUnit local 2 fallos de 12 antes, 12/12 después. git diff --check correcto. Sin APK.
- Siguiente: confirmar CI, revisar mensajes y método propuesto por Mochi tras reintentos con dominio seleccionado.

### Mochi Evaluador · método de reintento · base fb2636d
- CI 50873677363 correcta tras retirar Foojay, incluidas las pruebas de Progreso. KalePracticeEvaluator.kt y KaleAssessmentSummary.kt mantienen el apoyo paso a paso si se eligió dominio con aciertos parciales. VerifiedMathPractice.kt conserva el método aceptado al reintentar aunque se actualice la recomendación del perfil.
- MochiAssessmentTest.kt y KalePracticeEvaluatorTest.kt con bash /tmp/kiani-kt/assessment.sh: 2 fallos de 10 antes, 10/10 después, incluidas 3450 combinaciones de método y resultado. KaleVerifiedEvidenceUiTest.kt añade recorrido de 2/3 y cambio de recomendación al guardar. git diff --check correcto. Pendiente CI Android. Sin APK.
- Siguiente: verificar CI y revisar el indicador de mejor resultado de sesiones de distinta duración (actualmente muestra siempre de 3).

### Ritmos y variedad de retos · base 3c59f9d
- CI 50875391273 correcta para reintentos. KaleSessionPolicy.kt y VerifiedMathPractice.kt separan mejores resultados por perfil, curso y duración. Se conserva el máximo antiguo sin inferir la duración salvo con tres aciertos. Con apoyo y Desafío ya no presentan dos veces la misma pregunta.
- KaleSessionPolicyTest.kt reprodujo el duplicado en Porcentajes. Tras el cambio bash /tmp/kiani-kt/session.sh pasó 6/6 pruebas Kotlin, incluidas 320 combinaciones de ejercicios. VerifiedMathPracticeUiTest.kt cubre cambio de ritmo y persistencia. git diff --check correcto, CI Android pendiente. Sin APK.
- Siguiente: verificar CI y comprobar si Mochi distingue el fin de una sesión breve del tercer reto al emitir sus indicaciones.

### Mochi Profesor · cierre según duración · base 8b62d09
- CI 50877344016 correcta. KaleTeacherCue.kt y VerifiedMathPractice.kt usan la duración elegida para dar retroalimentación hasta el último reto. El resumen prevalece sobre una pausa restaurada y el reintento comienza sin pausa.
- KaleTeacherCueTest.kt reprodujo dos fallos y pasó 3/3 después con bash /tmp/kiani-kt/cues.sh (lógica Kotlin extraída sin Compose). JUnit combinado con sesiones y evaluación 19/19. VerifiedMathPracticeUiTest.kt cubre fin breve y pausa en el tercer reto. CI Android pendiente. Sin APK.
- Siguiente: revisar la continuidad de la narración y los controles de audio de Mochi al pausar, cambiar de reto o salir.

### Narración de Mochi · base 06b5565
- CI 50879376604 correcta. PracticeNarration.kt y VerifiedMathPractice.kt leen las opciones en orden, sin claves internas ni texto del estudiante, y solo ofrecen la explicación tras la comprobación. NarrationControl.kt conserva la velocidad durante la práctica, detiene la voz al pausar Android y sustituye la sesión al cambiar el texto o el ciclo de vida.
- PracticeNarrationTest.kt compilado con bash /tmp/kiani-kt/narration.sh. JUnit combinado de narración, catálogo y señales de Mochi 17/17. KaleTeacherPauseUiTest.kt comprueba velocidad y controles tras pausa, respuesta y avance. Pendientes CI Android y reproducción física. Sin APK.
- Siguiente: revisar narración de consignas matemáticas con símbolos y pronunciación de ecuaciones sin revelar soluciones.

### Control de velocidad · base 72a00a1
- CI 50881139442 falló en compileDebugKotlin por setValue en NarrationControl.kt:188. Cambio a lectura y escritura explícitas de MutableState<Float>. Los otros dos trabajos pasaron. Verificar en CI y continuar con la narración matemática.

### Narración matemática · base 74ac076
- CI 50882777876 del ajuste de velocidad todavía compilando o probando, otros dos trabajos correctos. PracticeNarration.kt y VerifiedMathPractice.kt verbalizan signos, coeficientes, porcentajes y comas decimales del material revisado. Se conserva el texto visual y la solución queda reservada hasta comprobar la respuesta.
- PracticeNarrationTest.kt reprodujo 2 fallos antes. bash /tmp/kiani-kt/narration.sh pasó 5/5 después, 20/20 junto con catálogo y señales de Mochi. git diff --check correcto. Sin validación de voz en dispositivo ni APK.
- Siguiente: confirmar los dos trabajos Android y avanzar en el acceso privado a los cinco juegos desde la interfaz principal.

### Cinco aventuras 3D · base 2baca7d
- CI 50882777876 y 50883191004 correctas. Arcade3DLauncher.kt verifica el estudiante local activo con KianiDatabase.kt, sin Google. Mantiene internet obligatorio, ámbito de guardado y controles de paquete y memoria. MochiArcadeSection.kt y PetWorldScreen.kt corrigen los mensajes. .github/workflows/arcade-modern-qa.yml prueba los paquetes y el host sin assembleDebug en esta rama.
- Godot 4.7.2 local sin interfaz pasó save_scope, obby_checkpoint, city_economy, farm_rules, tycoon_rules y Mochi Heist (55 comprobaciones). SQLite ejecutó la consulta real con seis verificaciones correctas. YAML y git diff --check correctos. KianiDatabaseTest.kt añade regresión Room. Sin APK ni prueba física.
- Siguiente: comprobar CI principal y arcade, revisar persistencia de partidas al salir de las aventuras privadas y volver al perfil.

### Migración de partidas · base d779feb
- CI 50884976757 y 50884976716 correctas. En tools/arcade/overlays/save_scope.gd, Obby, City, Farm y Tycoon verifican la copia temporal antes de renombrarla. Se conserva el original y se respeta el destino existente.
- save_scope_test.gd comprueba archivos vacíos, truncados, de tipo incorrecto y grandes, reintento con temporal incompleto y preservación de cambios. Godot 4.7.2 sin interfaz pasó save_scope, obby_checkpoint, city_economy, farm_rules y tycoon_rules.
- Siguiente paso pendiente en Mochi Heist: proteger migración de partida y respaldo. Verificar CI y posteriormente el retorno al perfil en Android. Sin APK.

### Mochi Heist · base c1f92b6
- CI anterior correcta en 50911242273, 50911242540 y 50911242289. tools/mochi-heist/storage.gd valida cada partida con las reglas del juego y verifica la copia temporal antes de publicarla. Un respaldo privado aislado prevalece sobre la partida antigua.
- tools/mochi-heist/tests/run.gd pasó 61 comprobaciones en Godot 4.7.2 sin interfaz, incluidas la copia interrumpida del respaldo, la recuperación privada y la partida truncada.
- Siguiente paso: verificar CI y comprobar el ciclo de salida y regreso al perfil privado en el host Android. Sin validación física ni APK.

### Pausa tras recuperación · base c1a6e6c
- CI anterior correcta en 50913073826, 50913073836 y 50913073970. En tools/mochi-heist/world.gd el primer guardado reparado conserva el respaldo y los siguientes vuelven a actualizarlo.
- tools/mochi-heist/tests/run.gd pasó 67 comprobaciones en Godot 4.7.2 sin interfaz. La escena recibió eventos simulados de pérdida de foco, pausa y Atrás. Se comprobó la rotación en disco y la cancelación del movimiento.
- Siguiente paso pendiente en ArcadeActivity: verificar liberación del bloqueo y reapertura desde el perfil Android. Sin dispositivo ni APK.

### Cierre del host · base 9fd0c74
- CI 50914980810 y 50914980789 correctas. 50914980807 falló con 134 durante la construcción de juegos, sin causa confirmada. tools/dev/build-arcade-android-packs.sh ahora identifica la etapa fallida. bash -n y simulación de salida 134 correctos.
- ArcadeActivity.kt usa ArcadeShutdown.kt para cerrar el motor incluso si falla el monitor de red y liberar después el bloqueo. ArcadeShutdownTest.kt pasó en Kotlin/JUnit local con bloqueo real y reapertura en tres casos (normal, error del monitor y error del motor).
- Siguiente paso: comprobar CI arcade y diagnosticar la etapa si reaparece 134. Sigue pendiente el ciclo completo en Android. Sin APK.

### Mochi Evaluador · primeros auxilios · base 56372cd
- CI principal 50916722975 y juegos 50916722828 correctas. No reapareció el código 134.
- VerifiedPracticeCatalog.kt pide protección, ayuda, ubicación y peligro y detecta negativas explícitas mediante frases normalizadas. El filtro es limitado y no interpreta todo el lenguaje natural.
- VerifiedPracticeCatalogTest.kt pasó 13 pruebas Kotlin/JUnit locales, incluidas omisiones, negaciones y una respuesta válida con «No entraría». Sin APK.
- Siguiente paso: comprobar CI y reforzar la respuesta abierta de seguridad digital ante instrucciones contradictorias.

### Mochi Evaluador · seguridad digital · base 7c85fff
- CI 50918454378 correcta. VerifiedPracticeCatalog.kt exige rechazar compartir el código e identificar un canal oficial o pedir ayuda. Detecta algunas contradicciones explícitas y marca como inválidas las respuestas con dígitos en esta actividad.
- VerifiedPracticeCatalogTest.kt pasó 14 pruebas locales Kotlin/JUnit, con negativas válidas, divulgación contradictoria y números agrupados. Reglas lingüísticas limitadas. Sin APK.
- Siguiente paso: revisar CI y comprobar que la interfaz explique cómo corregir una respuesta inválida sin repetir datos sensibles.

### Corrección privada de respuestas · base 65e4913
- CI 50920187559 falló en Gradle con salida 1, causa sin confirmar. kiani-master-tests.yml identifica casos JUnit fallidos por clase y nombre. YAML y sintaxis Python comprobados.
- VerifiedPracticeCatalog.kt, VerifiedMathPractice.kt y PracticeNarration.kt comparten indicaciones de corrección sin leer la respuesta. El borrador abierto queda en memoria y se pierde al recrear la actividad para evitar guardarlo en el estado Android.
- Kotlin/JUnit local pasó 14 pruebas del catálogo y 5 de PracticeNarrationTest.kt. Siguiente paso: verificar la nueva CI, resolver posibles fallos y probar el reintento en Compose. Sin APK.

### Reintento privado · base 1d3070c
- CI 50922153417 correcta. VerifiedMathPractice.kt avisa y borra el texto al comprobar si VerifiedPracticeCatalog.kt detecta correo, teléfono o dígitos en seguridad digital. Se conserva el borrador breve sin esos patrones.
- VerifiedPracticeCatalogTest.kt pasó 15 pruebas Kotlin/JUnit locales, incluidas cifras Unicode y teléfonos con separadores. KaleVerifiedEvidenceUiTest.kt incorpora reintento sin registrar evidencia previa, pendiente de CI Compose. Sin APK.
- Siguiente paso: verificar CI y evitar que el recorte automático de respuestas largas cambie la evaluación.

### Respuestas completas · base ae15f1b
- CI 50923820559 correcta. VerifiedMathPractice.kt conserva el texto completo, muestra un contador y bloquea la comprobación por botón y teclado si supera el límite de VerifiedPracticeCatalog.kt. El límite incluye espacios externos.
- VerifiedPracticeCatalogTest.kt pasó 16 pruebas locales y PracticeNarrationTest.kt pasó 5. KaleVerifiedEvidenceUiTest.kt comprueba que se conserva el final, se bloquea la evaluación y se admite corregir el borrador. Pendiente de CI Compose. Sin APK.
- Siguiente paso: verificar CI y revisar cómo se presenta la recomendación de KALE al volver de una práctica de conocimientos para la vida.

### Recomendación por curso · base e6f1f64
- CI 50925575157 falló sin resultados JUnit disponibles. kiani-master-tests.yml identifica tareas fallidas y errores Kotlin. YAML y diagnóstico con fallo simulado comprobados.
- KaleAssessmentSummary.kt y VerifiedMathPractice.kt vinculan la recomendación al curso y al resultado mediante refuerzo, pregunta de práctica u objetivo de repaso. MochiAssessmentTest.kt cubre las tres rutas en todo el catálogo. 11 pruebas locales de evaluación superadas.
- Siguiente paso: verificar CI y corregir cualquier fallo de compilación o Compose confirmado. Sin APK.

### Cierre narrado de KALE · base a8fa747
- CI 50927432823 correcta. KaleAssessmentSummary.kt y VerifiedMathPractice.kt permiten escuchar aciertos, porcentaje, nivel y siguiente actividad del curso a la velocidad elegida, sin incorporar el borrador.
- Pasaron 12 pruebas Kotlin/JUnit de evaluación y 5 de narración. MochiAssessmentTest.kt recorre ambos ritmos y todos los puntajes del catálogo. VerifiedMathPracticeUiTest.kt comprueba el control en Compose, pendiente de CI. Sin prueba de voz en dispositivo ni APK.
- Siguiente paso: comprobar CI y revisar que el regreso a Inicio conserve la recomendación de la última práctica.

### Regreso a Inicio · base 50cf169
- CI 50928944951 correcta. HomeScreen.kt y KaleVerifiedEvidenceSnapshot.kt reconstruyen la orientación de cierre a partir del resultado y estrategia guardados. Si falta estrategia o las metodologías compatibles discrepan, se omite el consejo.
- 17 pruebas Kotlin/JUnit locales superadas. KaleVerifiedEvidenceSnapshotTest.kt compara los 15 métodos con el cierre y descarta perfil ajeno, curso distinto, estrategia ausente y puntuación inválida.
- Siguiente paso: comprobar CI y distinguir en la interfaz la sugerencia del último intento de la recomendación basada en cinco prácticas. Sin APK ni validación física.

### Origen del método sugerido · base ed7b0ec
- CI 50930556193 correcta. KaleVerifiedPractice.kt cuenta hasta cinco resultados válidos del perfil y tema. LearnScreen.kt y VerifiedMathPractice.kt explican cuántos se usaron al sugerir el método y retiran el aviso al iniciar o elegir manualmente.
- Dos pruebas aisladas de KaleVerifiedPracticeTest.kt pasaron en Kotlin/JUnit tras priorizar la versión vigente de KaleVerifiedEvidenceSnapshot en la ruta de clases local. Pendiente CI Compose. Sin APK.
- Siguiente paso: verificar CI y comprobar cómo se recupera el método elegido al repetir una práctica desde Inicio.

### Reutilizar el método anterior · base 70cb723
- CI 50932390725 correcta. VerifiedMathPractice.kt guarda la clave exacta del método al completar la sesión por perfil y curso. Permite recuperarlo voluntariamente si difiere del actual. KaleMethod.kt descarta claves desconocidas y recursos no disponibles.
- KaleMethodTest.kt pasó 4 pruebas locales Kotlin/JUnit, incluidos los 15 métodos con y sin manga en cada curso. Pendiente CI Compose. Sin APK.
- Siguiente paso: comprobar CI y probar el recorrido de completar, salir y volver a elegir el método anterior en Compose.

### Reapertura y aislamiento · base 9e7a69d
- CI 50933987153 falló en Gradle tras 26 segundos sin resultados JUnit. Causa sin confirmar. kiani-master-tests.yml reintenta una vez ante señales de descarga transitoria antes de ejecutar pruebas. Cinco simulaciones Bash correctas, incluidas recuperación y conservación del código de fallo.
- VerifiedMathPracticeUiTest.kt añade el recorrido de completar, salir, comprobar otro perfil y recuperar voluntariamente Microaprendizaje al volver. Pendiente ejecución de Compose en CI, sin APK.
- Siguiente paso: revisar CI y avanzar en la integración de contenidos OpenMAIC con las actividades de KALE.

### OpenMAIC selectivo en porcentajes · base a5ac5a4
- CI 50935528141 correcta. VerifiedMathPractice.kt ofrece repaso opcional de fracciones equivalentes antes de porcentajes. OfflineLessonReader.kt reutiliza la escena validada, permite volver sin calificar ni crear un intento y elimina el aviso de acceso sin internet.
- Ocho pruebas Node de compile.test.mjs y fractions.test.mjs superadas. compile.mjs --check confirmó generación reproducible. OpenMaicFractionLessonUiTest.kt añade recorrido Compose pendiente de CI. Sin APK.
- Siguiente paso: verificar CI y revisar la narración de las fracciones y opciones del lector. Integración limitada a contenido validado mediante el SDK DSL.

### Narración del lector · base 1831eda
- CI 50937238603 correcta. OfflineLessonReader.kt conserva la velocidad entre clase y retos. LessonSpeech.kt numera opciones, verbaliza fracciones sin simplificarlas y ofrece la solución explicada después de comprobar.
- LessonSpeechTest.kt pasó dos pruebas Kotlin/JUnit locales con contenido generado de OpenMAIC y el catálogo del lector. Sin síntesis física ni APK.
- Siguiente paso: comprobar CI y revisar el acceso a la explicación narrada en Compose tras una respuesta incorrecta.

### Acceso a la explicación · base 449a7de
- CI 50938894126 correcta. OfflineLessonReader.kt muestra al principio el resultado, el control de voz y la explicación tras comprobar. Reinicia el desplazamiento al cambiar de reto y anuncia el resultado mediante una región accesible.
- Dos pruebas locales LessonSpeechTest y ocho Node de OpenMAIC correctas. Generación reproducible confirmada. OpenMaicFractionLessonUiTest.kt añade un error en la última opción y verifica visibilidad sin desplazamiento manual. Pendiente de CI Compose, sin APK.
- Siguiente paso: verificar CI y revisar si el repaso conserva el avance al recrear la actividad y al volver al curso.

### Reanudar fracciones durante la práctica · base 19ca66f
- CI 50940428583 correcta. VerifiedMathPractice.kt conserva el estado del repaso al volver a porcentajes dentro de la sesión. OfflineLessonReader.kt distingue salida parcial y finalización, incluido Atrás. Al salir del resultado final se descarta el estado para repetir desde cero.
- OpenMaicFractionLessonUiTest.kt incluye restauración dentro y fuera del lector, puntuación y reinicio. Pendiente Compose en CI. Ocho pruebas Node correctas y generación reproducible. Sin APK.
- Siguiente paso: verificar CI y conectar el repaso de idea principal con la práctica de comprensión lectora.

### Idea principal antes de comprensión lectora · base 2546f08
- CI 50941999465 correcta. PracticeReview.kt y VerifiedMathPractice.kt enlazan lectura con la lección existente de idea principal y mantienen fracciones para porcentajes. El repaso opcional conserva el avance por sesión y no registra calificaciones.
- PracticeReviewTest.kt y LessonSpeechTest.kt pasaron tres pruebas locales Kotlin/JUnit. VerifiedMathPracticeUiTest.kt incorpora salida y reanudación en lectura, pendiente de CI Compose. Sin APK.
- Siguiente paso: comprobar CI y revisar que el lector permita consultar el ejemplo del barrio durante los retos que dependen de él.

### Texto de referencia en lectura · base 4c7f6e3
- CI 50943687060 correcta. OfflineLearningLibrary.kt separa el relato del barrio de su interpretación. OfflineLessonReader.kt y LessonSpeech.kt muestran y narran el relato en los dos retos que lo requieren, sin adelantar la explicación.
- Cuatro pruebas Kotlin/JUnit de LessonSpeechTest.kt y PracticeReviewTest.kt y ocho Node de OpenMAIC correctas. Generación reproducible confirmada. VerifiedMathPracticeUiTest.kt comprueba el acceso al relato, pendiente CI Compose.
- Siguiente paso: verificar CI y revisar la conexión entre el ejemplo del ecosistema y los retos de ciencias. Sin APK.

### Ecosistema en lectura y expedición · base 5e2c0b9
- CI 50945147065 correcta. OfflineLearningLibrary.kt precisa la fotosíntesis y comparte el ejemplo del jardín en los dos retos que lo requieren. LessonSpeech.kt verbaliza la cadena alimentaria. MochiExpeditionArcade.kt ofrece narración del reto y explicación tras elegir, con reintento gratuito.
- Cinco pruebas locales Kotlin/JUnit de LessonSpeechTest.kt y PracticeReviewTest.kt correctas. Pendiente CI Compose y escucha en Android. Sin APK.
- Siguiente paso: comprobar CI y probar el recorrido de recuperación de vidas en la expedición, incluida la pausa al salir.

### Pausa de la expedición · base f0c1485
- CI 50946809085 correcta. MochiArcadeSection.kt y MochiExpeditionArcade.kt mantienen la partida y el reto de vidas al cerrar el diálogo dentro de la sala. PetWorldScreen.kt delimita la sesión por perfil. Salir de la sala descarta la partida.
- MochiExpeditionRulesTest.kt pasó tres pruebas locales Kotlin/JUnit, incluida la victoria tras recuperar vidas sin recoger otra vez la primera estrella. ExpeditionPauseUiTest.kt añade pausa, reapertura y corrección, pendiente CI Compose. Sin APK.
- Siguiente paso: comprobar CI y revisar el acceso al catálogo de la tienda desde el perfil privado.

### Tienda por perfil · base 1011046
- CI 50948252517 correcta. PetWorldScreen.kt separa diálogos por perfil, filtra movimientos y espera que Mochi pertenezca al estudiante activo. ShopStock.kt unifica las cantidades de catálogo, filtros y confirmación por propietario, artículo y categoría.
- ShopStockTest.kt pasó una prueba Kotlin/JUnit sobre todo ShopCatalog con filas ajenas, vacías y de categoría distinta. Prueba aislada con InventoryItem sin campos ni anotaciones Firebase, pendiente CI Android. Sin APK.
- Siguiente paso: comprobar CI y verificar que la cartera privada asigne el propietario correcto a movimientos e inventario tras una compra.

### Cartera privada · base 3561a42
- CI 50949817164 correcta. OfflineWallet.kt rechaza identificadores de compra repetidos en el historial retenido y valida recompensas antes de modificar el saldo para conservar el formato de lectura.
- OfflineWalletTest.kt pasó dos pruebas JVM aisladas con org.json 20240303 y modelos sin campos Firebase. Se verificaron compra, recarga, propietario, saldo, movimientos y rechazo sin mutación. KianiRoomSyncTest.kt añade comprobaciones de propietario y último gasto pendientes de CI Android. Sin APK.
- Siguiente paso: comprobar CI y revisar cómo se evita procesar dos veces un toque repetido en la confirmación de compra.

### Confirmación única de compra · base f312a63
- CI 50951431700 correcta. PetWorldScreen.kt presenta el saldo previsto o el motivo de bloqueo. ShopConfirmation.kt permite un solo envío por diálogo, incluso si la cartera termina antes del segundo toque. Una confirmación pendiente se descarta al recrear la pantalla.
- ShopConfirmationTest.kt pasó dos pruebas Kotlin/JUnit locales con el catálogo real, incluidos toques repetidos y reentrantes, cancelación, bloqueo y una segunda compra deliberada. Pendiente CI Android. Sin APK.
- Siguiente paso: verificar CI y probar el diálogo en Compose con saldo insuficiente y cancelación.

### Saldo y cancelación en tienda · base d3a540d
- CI 50953018286 correcta. EduCoinLedgerGuard.kt informa del importe faltante y bloquea valores negativos. PetWorldScreen.kt separa el diálogo para probar la actualización del saldo durante la confirmación.
- Tres pruebas Kotlin/JUnit de ShopConfirmationTest.kt correctas. ShopConfirmationUiTest.kt comprueba bloqueo al reducir saldo, cancelación e invalidación de la solicitud. Pendiente CI Compose, sin APK.
- Siguiente paso: comprobar CI y revisar si el filtro «A mi alcance» refleja los límites de compra y artículos únicos ya adquiridos.

### Disponibilidad real en tienda · base f20b7d3
- CI 50954493526 correcta. PetWorldScreen.kt y ShopStock.kt aplican las reglas de compra a «A mi alcance» y al detalle. El objetivo indica si el objeto único ya se adquirió, si falta saldo o si el inventario está lleno.
- Cinco pruebas JVM de ShopStockTest.kt y ShopConfirmationTest.kt correctas sobre el catálogo real con InventoryItem sin campos Firebase. Pendiente CI Android. Sin APK.
- Siguiente paso: comprobar CI y revisar la persistencia del objetivo de tienda por perfil al cambiar de sala.

### Objetivo de tienda por estudiante · base 304ffa5
- CI 50956033716 correcta. PetWorldScreen.kt y ShopGoal.kt guardan en preferencias locales el identificador del artículo por perfil. Permiten sustituirlo o quitarlo y omiten artículos retirados. No se modifica la cartera.
- Cinco pruebas JVM de ShopGoalTest.kt y ShopConfirmationTest.kt correctas con catálogo real y almacenamiento en memoria. Pendiente CI Android. Sin APK.
- Siguiente paso: verificar CI y probar reapertura con SharedPreferences reales de Robolectric al cambiar de sala.

### Reapertura de objetivos de tienda · base c0ddafc
- CI 50957538388 correcta. PetWorldScreen.kt usa ShopGoalPreferences.kt para ignorar valores de tipo incorrecto y borrar solo la clave del perfil activo.
- Adaptador compilado contra android.jar y cinco pruebas JVM de ShopGoal y ShopConfirmation correctas. ShopGoalPreferencesTest.kt añade dos pruebas Robolectric pendientes de CI. Sin APK.
- Siguiente paso: confirmar esas pruebas en CI y comprobar el recorrido de compra del artículo marcado cuando ya se alcanza el límite de inventario.

### Objetivo con inventario lleno · base 17cbab1
- CI 50959227905 correcta. PetWorldScreen.kt abre la ficha desde el objetivo aunque haya filtros. ShopStock.kt oculta el ahorro cuando el artículo ya no admite compras.
- ShopStockTest.kt comprueba el cambio de 998 a 999 durante la confirmación y la vuelta a 998. Ocho pruebas JVM correctas con InventoryItem extraído sin anotaciones ni fechas Firebase. Falta CI Android.
- Siguiente paso: verificar CI y probar en Compose el acceso al objetivo con filtros activos y compra deshabilitada. Sin APK.

### Recuperar el catálogo sin perder el objetivo · base 79cf290
- CI 50960584095 correcta. PetWorldScreen.kt permite limpiar búsqueda, categoría, página y filtros cuando no hay resultados. ShopGoalUiTest.kt abre el objetivo excluido por filtros, comprueba el bloqueo con 999 unidades y conserva el objetivo al limpiar.
- Ocho pruebas JVM correctas con InventoryItem sin anotaciones ni fechas Firebase. Compose pendiente de CI por falta de Gradle local. Sin APK.
- Siguiente tarea: revisar el resultado de Compose y retomar la integración de evidencias KALE con el perfil educativo para elegir el siguiente refuerzo sin repetir prácticas dominadas.

### Repaso personalizado de KALE · base c228b18
- CI 50962071170 correcta. LearnScreen.kt permite abrir con un toque el repaso que sugiere KaleVerifiedEvidenceSnapshot.kt. Compara el último intento válido de cada curso del perfil por porcentaje, prioriza el más reciente en empates y omite los resultados perfectos. Mantiene el selector de métodos y el catálogo completo.
- Nueve pruebas JVM de KaleVerifiedEvidenceSnapshotTest.kt correctas con catálogo y evaluación locales. Confirmado el orden descendente de Room en KianiEducationRepository.kt. Compose pendiente de CI. Sin APK.
- Siguiente tarea: verificar en Compose que la sugerencia abre el curso previsto y se actualiza al guardar un intento perfecto.

### Aciertos en el repaso de KALE · base 74f2e8d
- CI 50964444085 falló sin resultados JUnit ni causa en las anotaciones. Registro HTTP 403.
- KaleVerifiedEvidenceSnapshot.kt y LearnScreen.kt muestran la puntuación del intento que motivó el repaso. KaleTopicPracticeUiTest.kt simula la llegada de resultados perfectos al panel, comprueba apertura, cambio de tema y retirada de la sugerencia.
- Nueve pruebas JVM de KaleVerifiedEvidenceSnapshotTest.kt correctas. Compose pendiente de CI. Sin APK.
- Siguiente tarea: comprobar la nueva CI y verificar el flujo de guardado real desde la práctica hasta el panel de Aprender.

### Consejo de Mochi al repasar en Aprender · base 5666dab
- CI 50965184266 correcta. KaleEvaluation.kt conserva la estrategia de cada intento en HomeScreen, LearnScreen y ProgressScreen. KaleVerifiedEvidenceSnapshot devuelve el consejo del intento seleccionado solo cuando la estrategia permite deducirlo sin ambigüedad.
- Diez pruebas JVM de KaleVerifiedEvidenceSnapshotTest correctas. KianiDatabaseTest amplía la prueba Room de registro y reapertura para comprobar perfil, estrategia y retirada del repaso tras el acierto perfecto. Pendiente CI Android.
- Siguiente tarea: verificar CI y probar el guardado desde VerifiedMathPractice ante interrupción y reintento sin duplicar evidencias. Sin APK.

### Reintentos de guardado de KALE · base 6ed6dee
- CI 50966647701 correcta. VerifiedMathPractice.kt usa el mismo efecto para guardar y reintentar, conserva el identificador y bloquea Practicar de nuevo hasta confirmar el guardado cuando hay registrador. Se puede salir sin confirmación.
- Dos pruebas JVM de KaleEvidenceSaveTest.kt correctas para fallos y cancelación en KaleEvidenceSave.kt. KaleVerifiedEvidenceUiTest.kt simula recreación durante la escritura y tras la confirmación. Pendiente CI Android.
- Siguiente tarea: verificar CI y proteger la salida voluntaria con resultado pendiente en Volver, Terminar y el botón atrás de Android. Sin APK.

### Salida con evidencia pendiente en KALE · base 425240d
- CI 50968094036 señaló failedSaveRetryKeepsAttemptIdAndMethodUntilEvidenceIsStored. VerifiedMathPractice.kt inicia el reintento directamente desde el botón, reutiliza la escritura inicial y descarta respuestas de otro intento. Volver, Terminar y Atrás requieren confirmación mientras el resultado esté pendiente.
- Tres pruebas JVM correctas de KaleEvidenceSaveTest.kt y KaleEvidenceSave.kt. KaleVerifiedEvidenceUiTest.kt comprueba cancelar la salida desde ambos botones antes de restaurar la sesión. Corrección del reintento pendiente de confirmar en CI Android. Sin APK.
- Siguiente tarea: revisar CI, comprobar Atrás de Android y la salida explícita sin guardar, y pasar al seguimiento de clases OpenMAIC.

### Repaso narrado de errores en la biblioteca · base d2c67f3
- CI 50969604261 correcta, incluido el reintento de KALE. OfflineLessonReader.kt conserva los índices de errores en el estado de la sesión y ofrece explicación y narración por reto fallado, sin modificar notas ni Koins.
- Ocho pruebas Node de OpenMAIC y generación reproducible correctas. Cinco pruebas JVM de LessonSpeechTest y PracticeReviewTest correctas. Pendientes de CI OpenMaicFractionLessonUiTest (restauración y selección de errores) y KaleVerifiedEvidenceUiTest (Atrás y salida explícita).
- Siguiente tarea: comprobar CI e integrar una segunda escena de autoría OpenMAIC aprovechando las preguntas existentes de idea principal y su texto compartido. Sin APK.

### Autoría OpenMAIC de lenguaje y ciencias · base b00c6dd
- compile.mjs valida main-idea.scene.json y ecosystem.scene.json con el SDK, conserva el pasaje compartido en las dos primeras preguntas y genera OpenMaicVerifiedMainIdea.kt y OpenMaicVerifiedEcosystem.kt para OfflineLearningLibrary.kt.
- Diez pruebas Node correctas, generación reproducible y cinco pruebas JVM de narración y repaso correctas. Comparación JVM de las tres lecciones con b00c6dd idéntica en todos los campos.
- CI 50971125439 señaló systemBackRequiresExplicitExitAfterFailure. KaleVerifiedEvidenceUiTest.kt aísla perfil y despachador de Atrás. Pendiente confirmar en CI Android. Sin APK.
- Siguiente tarea: verificar CI y enlazar el repaso de ecosistemas con una práctica de ciencias compatible de KALE.

### Energía solar y ciclo del agua en KALE · base c83d3af
- PracticeReview.kt conecta la práctica del ciclo del agua con la clase OpenMAIC de ecosistemas sin calificación. PracticeReviewTest.kt comprueba la cobertura de la biblioteca y VerifiedMathPracticeUiTest.kt prueba abrir el pasaje y volver.
- CI 50972597625 volvió a señalar systemBackRequiresExplicitExitAfterFailure. VerifiedMathPractice.kt separa el manejo de Atrás del evaluador con resultado pendiente. KaleVerifiedEvidenceUiTest.kt usa el despachador de ComponentActivity y comprueba el diálogo antes de confirmar la salida.
- Ocho pruebas JVM correctas de narración, repaso y guardado. Pendiente CI de Compose. Sin APK.
- Siguiente tarea: verificar la prueba de Atrás y el regreso desde ecosistemas. Revisar cómo se conserva el avance al alternar manga y repaso en ciencias.

### Reanudar el reto del manga de ciencias · base dfd9b0c
- CI 50974064391 correcta, incluidas la salida con Atrás y la clase de ecosistemas. ComicBookmark.kt y DiagnosticBankLab.kt conservan por perfil y versión la posición del reto sin persistir la opción elegida. MangaDiagnosticReader.kt permite revisar las viñetas en práctica libre.
- Dos pruebas JVM de ComicBookmarkTest correctas para posiciones anteriores, reto y datos inválidos. KianiNavigationAndStateTest amplía el recorrido entre el manga y el repaso de ecosistemas. Pendiente CI Android.
- Siguiente tarea: verificar CI y comprobar que completar el reto quita el marcador solo del perfil activo y permite releer desde el inicio. Sin APK.

### Lectura y respuesta por perfil en ciencias · base f7b6031
- CI 50975604844 correcta. DiagnosticBankLab.kt separa el estado de la biblioteca al cambiar de estudiante y evita guardar marcadores con perfil vacío. ComicBookmark.kt tolera indicadores de lectura dañados y prioriza el avance de la relectura.
- Tres pruebas JVM de ComicBookmarkTest.kt correctas. ComicCompletionUiTest.kt comprueba en Compose la eliminación del marcador activo al responder, el avance del segundo perfil y el regreso a la primera viñeta. Pendiente CI Android.
- Siguiente tarea: verificar CI y revisar la integración del diagnóstico educativo con la selección de recursos multimedia de KALE. Sin APK.

### Formato multimedia desde el perfil confirmado
- CI 50976963393 correcta. ConfirmedPracticeMethod, ProfileNavigation y ConnectedProfileStore proyectan método y formato en una sola lectura. PrivateEntry, MainActivity y LearnScreen transmiten la sugerencia sin respuestas individuales. VerifiedMathPractice prioriza la voz antes del texto cuando corresponde y respeta el cambio manual de método.
- Cuatro pruebas JVM de KaleMediaPlannerTest correctas, incluidos los diez cursos y los conflictos entre preferencias. KaleTopicPracticeUiTest comprueba pasar de audio a lectura manual. Pendiente CI Android.
- Siguiente tarea: revisar CI y comprobar la proyección desde un diagnóstico confirmado de Room, incluidos borradores y perfiles distintos. Sin APK.

### Ejemplo práctico desde el diagnóstico · base 7bcc1f7
- CI 50978666829 correcta. KaleMediaPlanner y VerifiedMathPractice priorizan el ejemplo antes de la regla en pantalla y narración cuando el perfil lo recomienda. Se conserva la recuperación previa y la elección manual de método.
- Cinco pruebas JVM de KaleMediaPlannerTest correctas, incluida la proyección de un diagnóstico completo y el rechazo de uno incompleto. RoomProfileStoreTest añade aislamiento por perfil y nivel, reapertura con borrador y cambio de manga a voz al confirmar. VerifiedMathPracticeUiTest comprueba el ejemplo y el cambio manual. Pendiente CI Android.
- Siguiente tarea: revisar CI y verificar que las preferencias de ejemplo y audio seleccionadas juntas se complementen sin alterar el método. Sin APK.

### Ejemplo narrado con preferencias combinadas · base 2d3fab9
- CI 50980102865 correcta. KaleMediaPlanner y VerifiedMathPractice combinan audio y ejemplo en un único control. La narración y el texto presentan primero el ejemplo y luego la regla. Se conserva el método y la posibilidad de cambiarlo.
- Seis pruebas JVM de KaleMediaPlannerTest correctas, con diagnóstico multiselección y comprobación del guion en los diez cursos. VerifiedMathPracticeUiTest comprueba el control único y el texto visible. Pendiente CI Android.
- Siguiente tarea: comprobar CI y revisar la recuperación de la narración cuando el dispositivo no tiene voz en español, con acceso al texto de cada recurso. Sin APK.

### Alternativa de lectura cuando falla la voz · base 47ff900
- CI 50981460524 correcta. NarrationControl y LocalVoiceSelection prueban las voces locales elegibles de mayor a menor prioridad. Si falla el inicio o pasan diez segundos sin respuesta, ofrecen el guion desplazable. Cambiar de recurso cierra el texto anterior.
- Siete pruebas JVM correctas de LocalVoiceSelectionTest y PracticeNarrationTest. NarrationFallbackUiTest pendiente de CI. No se probó un motor de voz físico.
- Siguiente tarea: confirmar CI y probar el ciclo de inicio, pausa y respuesta tardía del motor en Android. Sin APK.

### Inicio y cancelación de la narración · base f213629
- CI 50983051674 correcta. NarrationStartup y NarrationControl descartan respuestas tardías tras pausa, sustitución o vencimiento. Los fallos de configuración y reproducción liberan el motor para el siguiente intento y ofrecen el guion.
- Diez pruebas JVM correctas de NarrationStartupTest, LocalVoiceSelectionTest y PracticeNarrationTest. NarrationStartupAndroidTest usa el reloj de Robolectric y respuestas simuladas, pendiente de CI. Sin prueba física ni APK.
- Siguiente tarea: verificar CI y comprobar que solo se reproduzca una narración a la vez cuando coincidan varios controles de repaso.

### Una narración activa entre controles · base d2fda5a
- CI 50984640170 correcta. NarrationControl usa NarrationCoordinator para detener la reproducción o preparación anterior al iniciar otro recurso. Los eventos tardíos de un control antiguo no liberan la sesión nueva.
- Trece pruebas JVM correctas de NarrationCoordinatorTest, NarrationStartupTest, LocalVoiceSelectionTest y PracticeNarrationTest. Sin motor físico ni APK.
- Siguiente tarea: comprobar CI y revisar el recorrido educativo completo de una clase KALE con Mochi Evaluador, desde la práctica hasta la siguiente recomendación en el perfil privado.

### Repaso recomendado desde Inicio · base 2988781
- CI 50986059557 correcta. HomeScreen y KaleVerifiedEvidenceSnapshot conservan la última práctica y ofrecen el repaso de Aprender cuando corresponde a otro curso. Se usa el último resultado válido por tema del perfil activo.
- Once pruebas JVM de KaleVerifiedEvidenceSnapshotTest correctas. IntegratedProfileTest guarda dos resultados mediante el repositorio y comprueba ambas opciones tras reabrir Room. Pendiente CI Android.
- Siguiente tarea: completar una práctica desde la interfaz privada con Mochi Evaluador y verificar que se actualiza Inicio sin reabrir Room ni insertar datos manualmente. Sin APK.

### Del evaluador al repaso en Inicio · base c13f7f9
- CI 50987616691 correcta. HomeScreen identifica el tema en el botón cuando la práctica reciente requiere repaso y no hay otra prioritaria. VerifiedMathPractice expone Terminar a la prueba de navegación.
- IntegratedProfileTest completa el diagnóstico y una práctica breve de porcentajes mediante la interfaz, comprueba un único registro en Room y la recomendación al volver sin reiniciar. Ejecución pendiente de CI Android.
- Seis pruebas JVM de KaleSessionPolicyTest y once de KaleVerifiedEvidenceSnapshotTest correctas. Siguiente tarea: revisar CI y comprobar la evolución de la recomendación tras resolver el repaso en la misma sesión. Sin APK.

### Comparación tras el repaso de Mochi · base a71fe2b
- CI 50989299200 correcta, incluido el primer intento desde el diagnóstico hasta Inicio. HomeScreen y KaleVerifiedEvidenceSnapshot muestran el resultado anterior del mismo perfil y tema junto al más reciente.
- Doce pruebas JVM de KaleVerifiedEvidenceSnapshotTest correctas. IntegratedProfileTest extiende la sesión con un segundo intento perfecto, comprueba dos registros distintos y la retirada de la sugerencia de refuerzo. Pendiente CI Android.
- Siguiente tarea: comprobar CI y revisar la coherencia entre el próximo repaso programado y la recomendación de Inicio después de un resultado perfecto. Sin APK.

### Fecha de repaso compartida · base b2edb70
- CI 50990943000 correcta, incluido el segundo intento perfecto. PracticeSchedule conserva las claves y días UTC existentes. HomeScreen muestra el próximo repaso de la última práctica perfecta y VerifiedMathPractice usa el mismo aviso antes y después de los retos.
- Ocho pruebas JVM de PracticeScheduleTest y VerifiedMathTutorTest correctas. IntegratedProfileTest compara el aviso de Mochi con Inicio. Pendiente CI Android.
- Siguiente tarea: recuperar los repasos vencidos de otros cursos aunque ya no sean la última práctica, sin duplicar el refuerzo inmediato. Sin APK.

### Repasos pendientes en Inicio · base 3d61c61
- CI 50992460059 correcta. PracticeSchedule recupera los cursos del perfil con fecha vencida o de hoy, desde el más antiguo. HomeScreen permite abrirlos sin repetir la última práctica ni el refuerzo de Mochi.
- 21 pruebas JVM correctas de PracticeScheduleTest, VerifiedMathTutorTest y KaleVerifiedEvidenceSnapshotTest. IntegratedProfileTest comprueba la aparición de primeros auxilios al reabrir. Pendiente CI Android.
- Siguiente tarea: actualizar la agenda al reanudar Inicio tras un cambio de día UTC. Sin APK.

### Repasos al reanudar Android · base ae428f6
- CI 50994289035 correcta. Inicio y VerifiedMathPractice actualizan el día UTC al reanudar. Mochi consulta el día al comenzar y calificar, incluso si la sesión cruza medianoche.
- 21 pruebas JVM correctas de PracticeScheduleTest, VerifiedMathTutorTest y KaleVerifiedEvidenceSnapshotTest. Nueva prueba Compose de pausa y reanudación con cambio de día en IntegratedProfileTest pendiente de CI.
- Siguiente tarea: comprobar de extremo a extremo que al completar un repaso vencido desde Inicio se reprograma y desaparece de pendientes al regresar. Sin APK.

### Reprogramación desde Inicio · base 9fbde3d
- CI 50995579272 correcta. PracticeSchedule y VerifiedMathPractice recuperan el nivel inicial ante tipos o valores inválidos para evitar errores al abrir el repaso.
- 22 pruebas JVM correctas de PracticeScheduleTest, VerifiedMathTutorTest y KaleVerifiedEvidenceSnapshotTest. Se comprobó la reprogramación a 3 y 7 días sin retirar otros cursos. IntegratedProfileTest añade el recorrido desde Inicio con nivel dañado, dos aciertos, retorno y reapertura. Pendiente CI Android.
- Siguiente tarea: verificar el recorrido Android en CI y comprobar que una evaluación incompleta de un repaso vencido devuelve el nivel a cero y mantiene disponible el refuerzo inmediato. Sin APK.

### Refuerzo inmediato tras errores · base fab2320
- CI 50997428083 correcta, incluida la reapertura tras el repaso perfecto. Inicio muestra también la fecha tras errores y aclara que el estudiante puede practicar de inmediato.
- 23 pruebas JVM correctas de PracticeScheduleTest, VerifiedMathTutorTest y KaleVerifiedEvidenceSnapshotTest. El nivel 2 vuelve a 0 y un acierto perfecto inmediato conserva la cita del día siguiente. IntegratedProfileTest amplía el caso de recuperación con fecha y nivel guardados. Pendiente CI Android.
- Siguiente tarea: verificar CI y conectar las recomendaciones de refuerzo de KALE con recursos multimedia del tema cuando estén disponibles. Sin APK.

### Refuerzo multimedia de Mochi Evaluador · base 462010e
- CI 51009284002 correcta. VerifiedMathPractice permite alternar el resultado con la regla y el ejemplo del curso cuando KALE recomienda práctica o refuerzo. Reutiliza KaleMediaPlanner y NarrationControl con velocidad compartida.
- Comprobación JVM local de 300 combinaciones de curso, método y preferencia (automática o ejemplo narrado), todas con regla y ejemplo. IntegratedProfileTest comprueba apertura y cierre. Pendientes CI Android y reproducción en dispositivo.
- Siguiente tarea: conectar el manga del ciclo del agua al refuerzo conservando el resultado al volver. Sin APK.

### Manga desde el refuerzo de Ciencias · base ee75bee
- CI 51011138674 correcta. Mochi Evaluador ofrece El viaje de una gota al recomendar práctica o refuerzo del ciclo del agua. Usa el lector y el estado guardado de LearnScreen. Mientras falte confirmar el guardado, el acceso queda deshabilitado.
- 28 pruebas JVM de catálogo, evaluación y decisiones correctas con los módulos compilados locales. IntegratedProfileTest abre la segunda viñeta y comprueba al volver la puntuación, el ejemplo expandido y el identificador único del intento. Pendiente CI Android.
- Siguiente tarea: verificar el recorrido en CI y enlazar desde el refuerzo otras lecciones interactivas compatibles del catálogo de práctica. Sin APK.

### Lecciones interactivas de refuerzo · base 3b69279
- CI 51013141882 correcta, incluido el regreso del manga sin duplicar evidencia. Mochi Evaluador permite abrir las lecciones OpenMAIC de fracciones, idea principal y ecosistema desde los resultados que requieren práctica o refuerzo. Respeta el guardado y conserva el ejemplo expandido.
- Tres pruebas JVM correctas de PracticeReviewTest y OfflineLearningLibraryTest. IntegratedProfileTest añade el regreso del lector antes del manga con comprobación de puntuación e intento. Pendiente CI Android.
- Siguiente tarea: ampliar el catálogo OpenMAIC con una lección revisada de ecuaciones y conectarla al refuerzo. Sin APK.

### Ecuaciones de primer grado · base 1543d17
- CI 51014902536 correcta. Nueva escena OpenMAIC de ecuaciones con ejemplo de entradas y tres preguntas explicadas. Integrada en la biblioteca y en el refuerzo de Mochi sin calificación.
- Cuatro escenas reproducibles con node compile.mjs --check. Diez pruebas Node y tres JVM (PracticeReviewTest y OfflineLearningLibraryTest) correctas. IntegratedProfileTest añade apertura desde la búsqueda y retorno a Mochi. Pendiente CI Android.
- Siguiente tarea: verificar CI y adaptar la lectura en voz de los símbolos algebraicos sin revelar respuestas. Sin APK.

### Narración algebraica y catálogo de Matemáticas · base 15ea8b1
- CI 51016799289 falló en KianiDatabaseTest y KianiRoomSyncTest. Ambas pruebas suponían un único tema de Matemáticas. Ahora comprueban los identificadores de ambos temas, intentos separados y ocultación individual.
- OfflineLessonReader usa el guion hablado en la introducción y el ejemplo. PracticeNarration y LessonSpeech verbalizan la resta y los paréntesis del ejercicio. Pasaron 12 pruebas JVM de PracticeNarrationTest, LessonSpeechTest y OfflineLearningLibraryTest, incluida la ocultación de la solución.
- Siguiente tarea: verificar Room en CI y ampliar el catálogo de conocimientos para la vida con presupuesto personal. Pendiente escuchar la voz en dispositivo. Sin APK.

### Presupuesto mensual · base 8e275ac
- CI 51018728139 correcta, incluidas ambas pruebas de Room. Nueva lección OpenMAIC en Finanzas para la vida y refuerzo de Mochi. Tres decisiones con explicaciones sobre crédito, saldo y gastos imprevistos.
- Cinco escenas reproducibles, diez pruebas Node y trece JVM correctas de catálogo, refuerzo y narración. VerifiedMathPracticeUiTest añade entrada y regreso desde presupuesto. Pendiente CI Android.
- Siguiente tarea: verificar CI y ampliar el refuerzo de ahorro con metas y plazos realistas. Sin APK.

### Plan de ahorro · base bb3c0c0
- CI 51020725781 correcta. Nueva lección OpenMAIC en Finanzas para la vida y refuerzo de Mochi con cálculo del importe pendiente, semanas completas y ajuste del plazo ante un gasto necesario.
- Seis escenas reproducibles, diez pruebas Node y trece JVM correctas de catálogo, refuerzo y narración. VerifiedMathPracticeUiTest comparte el recorrido de entrada y regreso de ambas lecciones financieras. Pendiente CI Android.
- Siguiente tarea: verificar CI e integrar una lección de seguridad digital sobre cómo reconocer y reportar mensajes engañosos. Sin APK.

### Protección de cuentas · base 568f4e3
- CI 51022710295 correcta. Nueva lección de seguridad digital en OpenMAIC, biblioteca y refuerzo de Mochi. Tres situaciones sobre solicitudes de códigos, verificación independiente y reporte de fraude sin difundir datos privados.
- Siete escenas reproducibles, diez pruebas Node y trece JVM correctas de catálogo, refuerzo y narración. VerifiedMathPracticeUiTest incluye apertura y regreso sin registrar un intento. Pendiente CI Android.
- Siguiente tarea: verificar CI y conectar la práctica de ciudadanía con una lección sobre participación responsable. Sin APK.

### Refuerzo para los diez cursos · base bfb622f
- CI 51024723582 correcta. Integradas tres lecciones OpenMAIC sobre participación comunitaria, seguridad al pedir ayuda en emergencias y decisiones de transporte con límites de tiempo y costo. Nueve preguntas nuevas con explicaciones.
- Diez escenas reproducibles. Pasaron diez pruebas Node y trece JVM de catálogo, refuerzo y narración. PracticeReviewTest exige cobertura de todos los cursos. Pendiente CI Android para los tres recorridos de entrada y regreso.
- Siguiente tarea: verificar CI e integrar el acceso a la lección de refuerzo desde la recomendación de Inicio sin perder el contexto del curso. Sin APK.

### Refuerzo directo desde Inicio · base 872c191
- CI 51026718237 correcta. HomeScreen abre el lector sin calificación sobre Inicio desde el último intento con errores o la recomendación adicional. Separa el estado por perfil y curso y lo descarta al salir tras completar el repaso.
- 15 pruebas JVM correctas de catálogo, asociación de lecciones y evidencia KALE. IntegratedProfileTest añade el regreso desde ecuaciones y la reapertura en la primera pregunta. Pendiente CI Android.
- Siguiente tarea: verificar CI y ofrecer el acceso a práctica con Mochi desde el cierre del refuerzo de Inicio, conservando el curso. Sin APK.

### De la lección de Inicio a la práctica de Mochi · base d811599
- CI 51028540730 correcta, incluida la reanudación del lector. Al completar el refuerzo desde Inicio se puede practicar con Mochi en el curso original o volver a Inicio. El lector descarta la sesión completada en ambos casos.
- 15 pruebas JVM correctas de catálogo, asociación de lecciones y evidencia KALE. IntegratedProfileTest amplía el recorrido de ecuaciones para comprobar que la acción aparece al terminar y no duplica el intento. Pendiente CI Android.
- Siguiente tarea: verificar CI y conectar las recomendaciones de repaso con la práctica del curso desde la biblioteca general cuando exista correspondencia. Sin APK.

### De la biblioteca de Aprender a Mochi · base 7b30899
- CI 51030535035 correcta, incluido el recorrido desde Inicio. Al finalizar una lección en la biblioteca de Aprender, el lector ofrece practicar con Mochi si existe una correspondencia única. Reutiliza las asociaciones de refuerzo y la selección de curso de LearnScreen.
- 15 pruebas JVM correctas de catálogo, asociaciones y evidencia KALE, incluidas las diez correspondencias y el rechazo de identificadores desconocidos. IntegratedProfileTest añade fracciones a porcentajes. Pendiente CI Android.
- Siguiente tarea: comprobar CI y añadir el acceso equivalente a práctica tras completar el manga del ciclo del agua desde la biblioteca de Aprender. Sin APK.

### Del manga de la biblioteca a Ciencias · base 97febb3
- CI 51032705395 falló en Gradle y en el resumen, sin casos JUnit en las anotaciones. Registro completo inaccesible por HTTP 403. OpenMAIC y ambos trabajos de emulador correctos. Causa pendiente de confirmar.
- DiagnosticBankLab permite practicar el ciclo del agua tras responder al reto del manga desde la biblioteca. Si se entró desde Ciencias mantiene el regreso a la sesión abierta. Seis pruebas JVM correctas de marcador, catálogo y asociaciones. ComicCompletionUiTest cubre ambas rutas en CI.
- Siguiente tarea: verificar la nueva CI para los recorridos de biblioteca y manga. Si persiste el fallo sin diagnóstico, mejorar las anotaciones de Gradle sin publicar datos sensibles. Sin APK.

### Recomendación de KALE en la biblioteca · base c095b2e
- CI 51034576183 correcta para biblioteca y manga. El fallo anterior de Gradle no se reprodujo. Aprender comparte con la biblioteca el identificador de la lección recomendada a partir de los intentos del perfil activo. La tarjeta aparece primero y conserva el resto del catálogo.
- 16 pruebas JVM correctas de catálogo, asociaciones y evidencia KALE, incluidas las diez prioridades y la ausencia de recomendación. IntegratedProfileTest comprueba la tarjeta de ecuaciones tras volver de la práctica. Pendiente CI Android.
- Siguiente tarea: comprobar CI y adaptar la biblioteca a las preferencias de lectura y audio del perfil educativo. Sin APK.

### Lectura y audio adaptados en la biblioteca · base 2213d73
- CI 51036488271 correcta. Aprender consulta la preferencia de KALE para la lección abierta. El lector prioriza el texto o el control de voz y ordena concepto y ejemplo igual en pantalla y narración. Sin reproducción automática. Conserva el orden original si falla la consulta.
- 15 pruebas JVM correctas de narración, catálogo y refuerzo, incluido el orden de las diez lecciones. Pendiente CI Android y reproducción en dispositivo.
- Siguiente tarea: extender la preferencia al lector de refuerzo dentro de la práctica y probar el orden en Compose. Sin APK.

### Formato y velocidad compartidos con el refuerzo · base 54f8fc6
- CI 51038591530 correcta. VerifiedMathPractice pasa el formato activo de KALE y la velocidad de voz al lector de refuerzo. Se respeta la elección manual y la velocidad se conserva en ambos sentidos.
- 15 pruebas JVM correctas de narración, catálogo y refuerzo. VerifiedMathPracticeUiTest verifica en Compose el orden de ejemplo narrado y lectura manual y el cambio de velocidad al volver. Pendiente ejecutar en CI Android.
- Siguiente tarea: revisar CI y extender la adaptación de formato al refuerzo directo de Inicio. Sin APK.

### Preferencias de KALE desde Inicio · base e1d64b6
- CI 51040440390 correcta, incluido el orden y velocidad del refuerzo. Inicio y biblioteca comparten la consulta de formato por curso. Inicio separa la sesión por perfil, nivel y lección. La preferencia consultada no se persiste.
- 15 pruebas JVM correctas de narración, catálogo y refuerzo. OpenMaicFractionLessonUiTest comprueba el retorno al orden predeterminado si falla la consulta tras cambiar de curso. Pendiente CI Android.
- Siguiente tarea: verificar CI y permitir cambiar manualmente el orden de lectura dentro del lector sin modificar el perfil. Sin APK.

### Orden manual de lectura · base cfa3603
- CI 51042400307 correcta. El lector permite comenzar por el concepto o el ejemplo. Texto y narración comparten la elección local de la lección sin escribir en el perfil.
- 16 pruebas JVM correctas de catálogo, refuerzo y narración. OpenMaicFractionLessonUiTest añade restauración y reversión del orden. Pendiente CI Android.
- Siguiente tarea: verificar CI y habilitar la revisión del concepto durante los retos sin perder respuestas ni revelar la solución. Sin APK.

### Consulta del concepto durante un reto · base cfa3603
- CI 51044431052 correcta. OfflineLessonReader permite leer y escuchar el concepto antes de comprobar la respuesta. La consulta no cambia la selección y se cierra al comprobar.
- 17 pruebas JVM correctas. En las diez lecciones el guion del concepto es independiente de la clave, la explicación y el ejemplo. OpenMaicFractionLessonUiTest comprueba restauración con consulta abierta, selección y explicación oculta. Pendiente CI Android.
- Siguiente tarea: verificar CI e incorporar la repetición de los retos fallados al finalizar la lección sin registrar calificaciones. Sin APK.

### Repetición selectiva en las diez lecciones · base 7c5d365
- CI 51046179282 correcta. El lector permite repetir solo las preguntas falladas. Cada ronda conserva los índices originales, reinicia su marcador y ofrece otro repaso si quedan errores. Sin notas ni Koins.
- Cinco pruebas JVM correctas de catálogo y asociaciones. OpenMaicFractionLessonUiTest añade restauración entre las dos preguntas repetidas y comprueba el resultado perfecto sin botón de reintento. Pendiente CI Android.
- Siguiente tarea: comprobar CI y permitir revisar el progreso entre rondas sin alterar el historial de evaluaciones. Sin APK.

### Progreso acumulado en el repaso · base 79ab224
- CI 51048235393 correcta. El lector identifica el reto original y muestra el total resuelto desde el inicio junto con los números de los retos corregidos. Guarda el conjunto inicial de errores en la sesión sin modificar evaluaciones ni Koins.
- Seis pruebas JVM correctas, incluida la progresión sin mejoras, parcial y completa en las diez lecciones. OpenMaicFractionLessonUiTest comprueba el resumen tras restaurar la pantalla. Pendiente CI Android.
- Siguiente tarea: incorporar narración accesible del resultado y del avance acumulado sin leer soluciones de otros retos. Sin APK.

### Resultado y progreso narrados · base 3ebe957
- CI 51050106429 correcta. Las diez lecciones ofrecen escuchar el resultado de la ronda, el avance acumulado y los retos pendientes sin incluir soluciones. Se conserva la velocidad elegida y la reproducción es voluntaria.
- 20 pruebas JVM correctas de catálogo, asociaciones y narración, con guiones exactos de primera ronda, mejora parcial y finalización. Pendiente validar el control restaurado en CI y la voz en dispositivo.
- Siguiente tarea: verificar CI e integrar la navegación desde los resultados de Mochi a las actividades de juego que correspondan al tema practicado, sin premios automáticos. Sin APK.

### Descanso opcional tras la evaluación · base e25e061
- CI 51051987075 correcta. LearnScreen usa los mismos umbrales de clases y nivel que el arcade. Tras confirmar el guardado, Mochi ofrece patrones en porcentajes y ecuaciones, lógica en problemas cotidianos y expedición en ciclo del agua. Reutiliza el diálogo de juego sin premios ni notas.
- Siete pruebas JVM de MochiArcadeTest y MochiExpeditionRulesTest correctas. VerifiedMathPracticeUiTest abre patrones y comprueba el resultado al salir. Pendiente CI Android.
- Siguiente tarea: comprobar CI y validar la pausa y reanudación de Expedición desde el resultado de Ciencias sin crear otro intento. Sin APK.

### Expedición pausada durante el refuerzo de Ciencias · base 9478c39
- CI 51053887616 correcta. VerifiedMathPractice conserva la partida en memoria durante la consulta de la lección del mismo intento. Ofrece reanudar si hubo movimiento, cambio de mapa, estrellas o vidas perdidas.
- Ocho pruebas JVM correctas de arcade y Expedición. ExpeditionPauseUiTest añade una pausa con dos vidas, consulta del ecosistema y regreso a la misma posición sin duplicar el intento. Pendiente CI Android.
- Siguiente tarea: conservar la partida de Expedición al abrir el manga de Ciencias y al recrear la pantalla dentro del mismo intento. Sin APK.

### Restauración de Expedición en Ciencias · base c67d5b0
- CI 51055891955 correcta. La práctica conserva el mapa, posición, vidas, estrellas y reto de recuperación en el estado restaurable de Compose por perfil, curso e intento. Descarta datos inválidos.
- Nueve pruebas JVM de arcade y Expedición correctas. ExpeditionPauseUiTest añade el regreso desde el manga y la recreación antes de consultar la lección. Pendiente CI Android.
- Siguiente tarea: verificar CI y extender la restauración de Expedición al arcade de la mascota con aislamiento entre perfiles. Sin APK.

### Expedición por perfil en la sala de juegos · base 999938f
- CI 51057930979 correcta, incluido el regreso del manga en Ciencias. PetWorldScreen conserva el estado restaurable del arcade por perfil al cambiar de sala. MochiArcadeSection ofrece reanudar Expedición respetando el desbloqueo.
- Nueve pruebas JVM correctas de arcade y Expedición. ExpeditionPauseUiTest añade cambio de sala, recreación, aislamiento entre perfiles y recuperación del reto de vidas. Pendiente CI Android.
- Siguiente tarea: verificar CI y extender la pausa y reanudación al Taller cromático con validación del tablero y aislamiento entre perfiles. Sin APK.

### Pausa del Taller cromático · base 59a77bd
- CI 51060009422 correcta para Expedición. El Taller conserva nivel, tubos, movimientos y hasta 30 acciones para deshacer por perfil en el arcade y por intento en la práctica. Al restaurar comprueba capacidad, pigmentos y transiciones del historial.
- DiscoveryAndColorSortTest pasó 5 pruebas JVM, incluidas restauración en tres niveles y partidas dañadas. Se agregó una prueba Compose de recreación, cambio de perfil y deshacer, pendiente de CI Android.
- Siguiente tarea: revisar CI y probar la restauración del Taller al consultar la lección desde la práctica. Sin APK.

### Descanso cromático en Ciencias del agua · base 2c06e7a
- CI 51061843508 correcta. El selector de práctica aún no ofrecía el Taller. Ahora lo ofrece desde dos clases o nivel 2 hasta desbloquear Expedición, que mantiene prioridad.
- Pasaron 9 pruebas JVM de MochiArcadeTest y DiscoveryAndColorSortTest. Se añadió el recorrido Compose por manga, recreación, lección y deshacer con un solo intento registrado. Pendiente CI Android.
- Siguiente tarea: comprobar CI y conservar el tablero de Parejas de Mochi al pausar y cambiar de sala. Sin APK.

### Parejas de Mochi por perfil · base 9609ed7
- CI 51069822153 correcta para el Taller en Ciencias. Parejas conserva el orden, las parejas encontradas y las fichas visibles al pausar o salir de la sala. Se validan mazo, índices y coincidencias al restaurar.
- MochiArcadeTest pasó 6 pruebas JVM. Se añadió prueba Compose de cambio de sala, recreación y separación entre perfiles, pendiente de CI Android.
- Siguiente tarea: verificar CI y extender la pausa a Laboratorio de patrones y Misión ingenio sin perder la explicación de la respuesta. Sin APK.

### Pausa de patrones e ingenio · base 8e301c6
- CI 51072025708 correcta para Parejas. Laboratorio de patrones y Misión ingenio conservan por separado la selección, la explicación y las respuestas anteriores por perfil en la sala y por intento en la práctica. La puntuación se calcula a partir de las respuestas confirmadas.
- MochiArcadeTest pasó 7 pruebas JVM. Pendiente CI de los recorridos Compose de recreación con dos juegos y regreso al resultado de Matemáticas.
- Siguiente tarea: verificar CI y añadir reanudación de la partida desde la pantalla de resultados tras consultar una lección de Matemáticas, comprobando que un intento nuevo empieza sin respuestas previas. Sin APK.

### Retorno al juego tras repasar fracciones · base d238762
- CI 51074061787 correcta. En resultados, Patrones e Ingenio indican el reto pendiente, su explicación o el resultado final. El diálogo se vincula al intento actual.
- MochiArcadeTest pasó 8 pruebas JVM. KaleVerifiedEvidenceUiTest añade repaso de fracciones, recreación, regreso a la explicación y segundo intento sin selección previa, con dos registros distintos. Pendiente CI Android.
- Siguiente tarea: verificar CI y priorizar la integración educativa pendiente de KALE y OpenMAIC según el plan rector. Sin APK.

### Repaso OpenMAIC según evaluación KALE · base a9ea0d9
- CI 51076312977 correcta. El lector de lecciones revisadas abre primero el ejemplo disponible cuando la evaluación recomienda dominio. Conserva la narración y respeta la lectura explícita, el manga y el cambio manual del orden.
- KaleReviewFormatTest pasó 2 pruebas JVM con el catálogo local y el enum Preference extraído del código. Pendiente CI de la comprobación Compose del orden al repasar fracciones.
- Siguiente tarea: verificar CI y adaptar el repaso de recuperación activa para permitir recordar la regla antes de revelar el ejemplo en el lector. Sin APK.

### Recuperación activa en el lector OpenMAIC · base 474af7d
- CI 51078591935 correcta. Cuando KALE recomienda recuperar la regla tras un resultado parcial, el lector ofrece una pregunta narrable antes de mostrar concepto y ejemplo. No recoge respuesta ni cambia la nota. El estado queda separado por intento.
- KaleReviewFormatTest pasó 3 pruebas JVM con el catálogo local y Preference extraído del código. ExpeditionPauseUiTest añade al recorrido de Ciencias la revelación del ejemplo y la recreación del lector. Pendiente CI Android.
- Siguiente tarea: verificar CI y personalizar la pregunta de recuperación con una pista específica por lección revisada, sin revelar la respuesta. Sin APK.

### Recuperación específica para diez lecciones · base 985d132
- CI 51080577571 correcta. El repaso de KALE en el lector OpenMAIC presenta una situación propia de cada lección. La pista es opcional y la narración la incluye solo mientras está visible.
- LessonRecallTest pasó 2 pruebas JVM contra el catálogo local. ExpeditionPauseUiTest añade mostrar y ocultar la pista de energía antes de revelar el ejemplo. Pendiente CI Android.
- Siguiente tarea: verificar CI y vincular las preguntas a las lecciones en las pruebas del catálogo para detectar cambios de correspondencia entre curso y recurso. Sin APK.

### Preguntas vinculadas a la fuente OpenMAIC · base 12496b6
- CI 51082749579 correcta. Cada una de las diez fuentes revisadas incluye su pregunta y pista en los metadatos de autoría. El compilador valida texto y longitud y genera la tarjeta que usa el lector, sin una segunda tabla de preguntas por curso.
- node compile.mjs --check reprodujo 10 lecciones. Pasaron 11 pruebas Node y 4 JVM de LessonRecallTest y PracticeReviewTest con las tarjetas regeneradas y el catálogo local. Pendiente CI Android.
- Siguiente tarea: verificar CI y usar el repaso activo de las tarjetas en las sesiones de repetición espaciada que ya vencieron. Sin APK.

### Recuperación al vencer el repaso de KALE · base eef4596
- CI 51085059260 correcta. En la fecha programada o después, la práctica ofrece recordar con la tarjeta OpenMAIC antes de mostrar regla y ejemplo. Se puede consultar la explicación o comenzar directamente. La lectura conserva la pista por perfil, curso y vencimiento hasta iniciar la práctica.
- PracticeScheduleTest pasó 7 pruebas JVM. Pendiente CI del recorrido Compose de fracciones que comprueba la conservación de fecha y contador al consultar la pista e iniciar la práctica.
- Siguiente tarea: verificar CI e integrar el acceso al repaso activo desde los recordatorios de Aprende, conservando el curso elegido. Sin APK.

### Repasos pendientes desde Aprende · base ed2691b
- CI 51087295650 correcta. Aprende usa PracticeSchedule para ordenar por vencimiento los cursos del perfil. El acceso directo vuelve a comprobar la fecha, abre la pregunta de la lección y permite regresar a la práctica elegida. El acceso normal sigue disponible.
- PracticeScheduleTest pasó 7 pruebas JVM. Pendiente CI Android de KaleTopicPracticeUiTest con dos cursos vencidos, selección de Ciencias, retorno y conservación de la fecha.
- Siguiente tarea: comprobar CI y conectar los recordatorios de Inicio con la misma ruta de recuperación, manteniendo separados los accesos de progreso y repaso. Sin APK.

### Repaso activo desde Inicio · base 930d47f
- CI 51089754953 correcta. Inicio distingue el recordatorio vencido del acceso ordinario y transmite a Aprende la intención de abrir la pregunta del curso. La práctica comprueba la fecha al abrir y permite volver al curso seleccionado.
- Pasaron 11 pruebas JVM de PracticeScheduleTest, PracticeReviewTest y LessonRecallTest. IntegratedProfileTest añade pregunta, pista, regreso sin alterar la fecha y repetición ordinaria tras reabrir. Pendiente CI Android.
- Siguiente tarea: revisar CI y permitir abrir el repaso activo desde la tarjeta de progreso reciente cuando su curso vence y queda excluido de la lista de pendientes para evitar duplicados. Sin APK.

### Repasos vencidos en las tarjetas de Inicio · base 9644a76
- CI 51091885125 correcta. La última práctica y el tema recomendado ofrecen recuperación activa cuando vence el plazo. Los otros pendientes conservan el orden por fecha. El acceso ordinario queda separado.
- PracticeScheduleTest pasó 8 pruebas JVM, incluida la redistribución sin duplicados. IntegratedProfileTest añade dos tarjetas vencidas y un pendiente independiente, con apertura ordinaria y activa de Ciencias. Pendiente CI Android.
- Siguiente tarea: verificar CI y conectar el repaso espaciado de los temas escolares ya vinculados a prácticas verificadas con la ruta nativa de KALE, sin generar clases remotas duplicadas. Sin APK.

### Repaso manual de temas vinculados · base c92882f
- CI 51094180986 correcta. En Aprende, Repaso con Mochi abre la tarjeta local de recuperación del curso verificado aunque aún no venza. Se conserva la ruta anterior para temas sin correspondencia y la validación de fecha para recordatorios.
- PracticeScheduleTest pasó 9 pruebas JVM. Pendiente CI de KaleTopicPracticeUiTest con repaso de agua, retorno y práctica ordinaria sin solicitudes remotas.
- Siguiente tarea: verificar CI y revisar la ruta de examen de los temas vinculados para reutilizar los ejercicios verificados sin confundir la práctica voluntaria con una evaluación oficial. Sin APK.

### Simulacro voluntario en temas verificados · base 29be01d
- CI 51096423085 correcta. Aprende ofrece un simulacro junto al examen de tema. Reutiliza tres ejercicios de KALE por curso, muestra aciertos y explicaciones al terminar y no escribe notas, Koins ni evidencias. El examen original conserva su ruta.
- PracticeMockExamTest pasó 2 pruebas JVM con los diez cursos, validación numérica y cierre de la secuencia. Pendiente CI Android del recorrido de Ciencias sin solicitudes remotas.
- Siguiente tarea: verificar CI y añadir al simulacro revisión dirigida de errores y narración accesible sin anticipar soluciones. Sin APK.

### Corrección dirigida y narración del simulacro · base e05784d
- CI 51098838696 correcta. Los diez cursos permiten repetir solo los errores y distinguir los aciertos iniciales del progreso posterior. El control de narración comparte velocidad entre preguntas y reserva las explicaciones hasta completar la ronda.
- Pasaron 9 pruebas JVM de PracticeMockExamTest y PracticeNarrationTest. Pendiente CI Compose de Ciencias con 1 de 3 inicial y dos correcciones. No se probó la reproducción en dispositivo.
- Siguiente tarea: comprobar CI y validar la recreación del simulacro durante el repaso, incluida la entrada numérica y el aislamiento por perfil. Sin APK.

### Restauración de simulacros por perfil y grado · base 615b85c
- CI 51101109430 correcta. El simulacro conserva el resultado inicial, la ronda y la opción o borrador numérico al recrear la pantalla. Descarta texto libre y estados incompatibles. El curso abierto se valida por perfil y grado.
- Pasaron 11 pruebas JVM de PracticeMockExamTest y PracticeNarrationTest. Pendiente CI de KaleTopicPracticeUiTest con recreación en el repaso de ecuaciones y cambio de perfil.
- Siguiente tarea: comprobar CI y conectar las explicaciones del simulacro con la lección revisada de OpenMAIC conservando el resultado al volver. Sin APK.

### Repaso desde el resultado del simulacro · base 8251f3a
- CI 51103258526 registró 6 fallos de 468 pruebas. El registro de unit-tests muestra OutOfMemoryError en HashBiMap seguido de cinco ArrayIndexOutOfBoundsException. e01187b configura 2 GiB por JVM, un proceso simultáneo y renovación cada 40 clases. CI 51105510166 en curso, sin confirmar la resolución.
- Al finalizar la ronda se puede abrir la lección OpenMAIC vinculada, conservar la velocidad y regresar al resultado para repetir errores. Se conserva la posición del lector mientras el simulacro siga abierto.
- Pasaron 15 pruebas JVM de PracticeMockExamTest, PracticeNarrationTest, PracticeReviewTest y LessonRecallTest. Pendiente CI Compose de recreación dentro del lector, retorno y corrección de ecuaciones.
- Siguiente tarea: comprobar las dos revisiones en CI y resolver cualquier fallo residual antes de avanzar en la integración. Sin APK.

### Entrada numérica del simulacro · base 66b8c81
- CI 51105510166 y 51105772847 sin agotamiento de memoria. Ambas registraron un fallo de 468 pruebas, AppNotIdleException en KaleTopicPracticeUiTest.kt:61 al introducir respuestas. El flujo de juegos 51105510203 mostró el mismo fallo.
- Simulacro y lector pasan a ocupar Aprende sin un diálogo sobre la lista. Se respeta el espacio del teclado, se libera el foco al avanzar y Atrás vuelve del lector o cierra el simulacro. La prueba introduce y verifica cada respuesta antes de continuar.
- Pasaron 15 pruebas JVM de simulacro, narración, catálogo y recuperación. Pendiente verificar el recorrido Compose en CI. Si persiste, revisar la línea exacta en el registro de unit-tests antes de continuar con la integración. Sin APK.

### Mochi Evaluador · correcciones por reto · base f0170a8
- CI 51107977818 correcta con 468 pruebas sin omisiones y ambos trabajos de emuladores aprobados.
- «Revisar mis errores» muestra el enunciado y la explicación de cada fallo con su número original. Reutiliza la selección adaptativa de la sesión sin almacenar respuestas ni cambiar la puntuación.
- Pasaron 13 pruebas JVM de MochiAssessmentTest y KalePracticeEvaluatorTest, incluidas las 12 combinaciones de resultados. Se amplió KaleVerifiedEvidenceUiTest para abrir y cerrar las correcciones antes de reintentar.
- Siguiente tarea pendiente de CI Android. Verificar ese recorrido y añadir lectura en voz alta de las correcciones. Sin APK.

### Mochi Evaluador · lectura de correcciones · base 9bbfb49
- CI 51110498062 aprobó unit-tests y los dos trabajos de emuladores.
- Al desplegar los errores, el control de voz lee en orden los enunciados y explicaciones del catálogo con operadores en español. Conserva la velocidad elegida y alterna entre correcciones, ejemplo y resultado sin leer respuestas del estudiante.
- Pasaron 19 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se amplió KaleVerifiedEvidenceUiTest para verificar el cambio de etiqueta en Android.
- Siguiente tarea pendiente de CI. Verificar la transición de vuelta al resumen y la restauración de la revisión tras rotación. Sin APK ni prueba de audio físico.

### Mochi Evaluador · restauración de la revisión · base 8672845
- CI 51112564119 aprobó unit-tests y los dos trabajos de emuladores.
- Un único estado guardable selecciona resumen, correcciones o ejemplo. El reintento vuelve al resumen. KaleVerifiedEvidenceUiTest ahora simula restauración con correcciones abiertas, comprueba velocidad, retorno al resumen y una sola escritura.
- Pasaron 20 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Falta ejecutar la ampliación Compose en CI. No se probó rotación física ni salida de audio.
- Siguiente tarea tras verificar CI. Revisar el paso de la recomendación de Mochi Evaluador a la siguiente clase KALE y probar su continuidad entre sesiones. Sin APK.

### Continuidad entre Mochi Evaluador y KALE · base c801295
- CI 51114631152 aprobada. Al terminar se guarda la clave del método recomendado por perfil y curso. Al volver se puede seleccionarlo sin reemplazar la propuesta del perfil ni duplicar el botón del método anterior.
- Pasaron 21 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se amplió VerifiedMathPracticeUiTest para cambiar de perfil y recuperar la repetición espaciada al volver.
- Siguiente tarea. Confirmar la prueba Compose en CI y comprobar que una nueva práctica de refuerzo sustituya la recomendación anterior sin alterar otros cursos. Sin APK.

### Motivo de la recomendación de Mochi · base f1e54dd
- CI 51116834574 aprobada. KALE explica el repaso espaciado, la recuperación o el refuerzo al ofrecer el método guardado. Se conserva la clave de almacenamiento por curso y perfil.
- Pasaron 22 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se comprobó en memoria la sustitución de una recomendación sin cambiar otros cursos. La nueva prueba Compose completa dos sesiones de porcentajes y visita presupuesto entre ambas.
- Siguiente tarea. Confirmar en CI la persistencia real de ese recorrido y conectar la explicación con la narración de inicio de clase. Sin APK.

### Narración de la recomendación al iniciar KALE · base 4834023
- CI 51119349575 aprobada. El control de voz presenta el método sugerido y su motivo junto con el contenido visible. En recuperación activa omite la regla y el ejemplo ocultos.
- Pasaron 23 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se amplió VerifiedMathPracticeUiTest para comprobar la etiqueta al volver al curso.
- Siguiente tarea. Verificar Compose en CI y comprobar el recorrido de recuperación activa al revelar el ejemplo. Sin prueba física de audio ni APK.

### Recuperación activa después de consultar el ejemplo · base 1e81205
- CI 51136509375 aprobada. En una apertura de recuperación se puede ocultar de nuevo la regla y el ejemplo. La narración vuelve a limitarse a la recomendación disponible.
- Pasaron 24 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se amplió la prueba Compose de repaso programado para revelar, ocultar y comenzar sin cambiar la fecha ni el contador.
- Siguiente tarea. Confirmar el recorrido en CI y verificar la transición desde la práctica a la evaluación en los cursos de conocimientos para la vida. Sin prueba física de audio ni APK.

### Aplicación cotidiana tras la evaluación · base c963b36
- CI 51138928694 aprobada. Mochi ofrece seis casos sin nota sobre presupuesto, ahorro, seguridad digital, ciudadanía, primeros auxilios y resolución de problemas. La solución solo se muestra y se incluye en la narración al pedirla.
- Pasaron 25 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. La nueva prueba Compose resuelve dos retos de presupuesto, abre y oculta la solución y comprueba la nota.
- Siguiente tarea. Confirmar CI y probar la narración del caso antes y después de revelar la solución. Sin APK.

### Lectura de casos cotidianos · base 0e6f32c
- CI 51141121558 aprobada. El resumen anuncia que el caso no tiene nota. Al consultar la solución, el control lee solo el caso y la explicación. Al ocultarla vuelve al resumen sin solución.
- Pasaron 26 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se comprobaron los textos de todos los cursos con resultados de 0 a 3 aciertos. Se ampliaron las comprobaciones de etiqueta en VerifiedMathPracticeUiTest.
- Siguiente tarea. Confirmar CI y revisar el enlace desde los casos de finanzas hacia las prácticas de presupuesto y ahorro. Sin prueba de altavoz ni APK.

### Prácticas relacionadas de finanzas · base f8a751e
- CI 51143106521 aprobada. Desde el caso final de presupuesto se puede abrir ahorro y viceversa. Aprende reinicia la práctica para el curso elegido. Cuando hay registro de evidencia se exige guardado confirmado antes de cambiar.
- Pasaron 27 pruebas JVM de PracticeNarrationTest, MochiAssessmentTest y KalePracticeEvaluatorTest. Se amplió VerifiedMathPracticeUiTest para abrir ahorro desde presupuesto y comprobar el inicio del nuevo curso.
- Siguiente tarea. Verificar CI y cubrir el bloqueo y reintento ante un fallo de guardado en esta transición. Sin APK.

### Guardado antes de pasar a ahorro · base 08c52e6
- CI 51145364547 aprobada. El enlace financiero se muestra junto al estado del guardado. Usa la misma condición de confirmación que repetir la práctica y la advertencia al salir.
- Pasaron las cuatro pruebas JVM de KaleEvidenceSaveTest con Kotlin y JUnit. VerifiedMathPracticeUiTest simula un fallo inicial, exige el mismo identificador al reintentar y comprueba el desbloqueo del enlace a ahorro tras la confirmación.
- Siguiente tarea. Confirmar en CI el recorrido Compose y revisar cómo Aprende presenta el siguiente repaso de finanzas después de completar ambos cursos. Sin APK.

### Próximo repaso en Aprende · base 7fb43ee
- CI 51147394437 aprobada. Aprende muestra la fecha futura más cercana y todos los cursos del perfil previstos para ese día. Los repasos vencidos conservan prioridad.
- Pasaron 10 pruebas JVM de PracticeScheduleTest, incluida la transición conjunta de presupuesto y ahorro a pendientes, el avance a la fecha siguiente y el aislamiento por perfil.
- Siguiente tarea. Comprobar CI y verificar en Compose que la fecha se actualiza al volver de una práctica. Sin APK.

### Calendario de repasos por curso · base 2958292
- CI 51149690998 aprobada. Aprende muestra las fechas posteriores junto a los cursos sin duplicar la fecha más próxima ni incluir repasos vencidos.
- Pasaron 10 pruebas JVM de PracticeScheduleTest. La nueva prueba Compose termina presupuesto, vuelve a Aprende y compara la fecha del resultado con la próxima fecha y el aviso posterior de ahorro.
- Siguiente tarea. Confirmar el recorrido en CI y revisar el acceso al repaso desde Inicio al cambiar de día. Sin APK.

### Repasos al cambiar de día · base b5155ed
- CI 51151915342 aprobada. Inicio, Aprende y la práctica comparten la actualización de fecha al reanudar y a medianoche UTC con la pantalla abierta. La espera se cancela al salir del estado activo.
- Pasaron 11 pruebas JVM de PracticeScheduleTest, incluidos los límites de medianoche y la distribución de repasos entre tarjetas y pendientes. IntegratedProfileTest incorpora un cambio de día con reloj virtual sin reanudar la pantalla.
- Siguiente tarea. Verificar CI de Compose y comprobar la continuidad de las prácticas iniciadas antes del cambio de día. Sin APK.

### Continuidad de prácticas al cambiar de día · base b41e603
- CI 51153979384 aprobada. El cierre consulta el nivel de repaso capturado al comenzar. Una práctica normal que cruza la fecha de un repaso conserva su fecha y nivel, incluso si se retoma días después. Un repaso iniciado como tal calcula el siguiente intervalo desde el cierre.
- Pasaron 13 pruebas JVM de PracticeScheduleTest. Cubren los tres niveles, aciertos y errores, permanencia en Inicio y primer intento sin fecha previa.
- Siguiente tarea. Confirmar CI y comprobar en Compose la restauración de una práctica que cruza medianoche con un reloj controlado. Sin APK.

### Restauración entre días en presupuesto · base 428a79d
- CI 51155905825 aprobada. La pantalla, la selección inicial del nivel y el cierre de práctica usan la misma fuente de fecha UTC, sustituible en pruebas.
- Pasaron las 13 pruebas JVM de PracticeScheduleTest. VerifiedMathPracticeUiTest simula restaurar entre retos al cambiar de día y otra vez al terminar. Comprueba puntuación, aviso, fecha, nivel y contador sin duplicados. Pendiente de CI Compose.
- Siguiente tarea. Verificar CI y retomar la integración de OpenMAIC con la ruta de repaso de KALE según el plan rector. Sin APK.

### Recuperación de KALE en el lector de escenas OpenMAIC · base 7a72909
- CI 51158071499 aprobada. El lector respeta la recuperación de la metodología cuando el ejemplo está oculto. El estado de las pistas se separa de la lectura normal y del repaso programado.
- En tools/kale-openmaic, node compile.mjs --check reprodujo 10 escenas y node --test *.test.mjs aprobó 11 pruebas sin omisiones. Es integración selectiva del DSL. Sin servidor ni inferencia nueva.
- Siguiente tarea. Confirmar en CI el recorrido Compose de presupuesto con pista, ejemplo y retorno. Revisar la cobertura de escenas para los cursos restantes de KALE. Sin APK.

### Retorno del lector y cobertura OpenMAIC · base c0e09c0
- CI 51160196923 registró 1 fallo entre 489 pruebas en VerifiedMathPracticeUiTest.kt:172. Los dos trabajos de emuladores pasaron. La prueba aplicaba performScrollTo al botón fijo de la cabecera. Ahora verifica su visibilidad y pulsa directamente en ambos retornos.
- Pasaron 4 pruebas JVM de PracticeReviewTest y LessonRecallTest y 11 pruebas Node. El compilador reprodujo las 10 escenas. Los 10 cursos tienen correspondencia y se actualizó el README.
- Siguiente tarea. Confirmar en CI el recorrido Compose corregido antes de cerrar el fallo. Revisar el paso de la lección al simulacro de KALE. Sin APK.

### Simulacro desde la biblioteca de Aprende · base f49e8a7
- CI 51162356762 aprobada tras corregir el retorno fijo. Al completar una escena de la biblioteca de Aprende se puede iniciar el simulacro sin nota del curso asociado. No se habilita en el lector interno del simulacro.
- Pasaron 10 pruebas JVM de PracticeReviewTest, LessonRecallTest y PracticeMockExamTest. La nueva prueba Compose completa fracciones, abre porcentajes en la primera pregunta y vuelve a Aprende.
- Siguiente tarea. Confirmar el recorrido en CI y verificar la restauración al pasar de la biblioteca al simulacro. Sin APK.

### Biblioteca durante la carga del banco · base 3ed40f3
- CI 51164524048 registró 1 fallo de 490 en KaleTopicPracticeUiTest.kt:107 al buscar en la lista. Ambos trabajos de emuladores pasaron. El catálogo incluido ahora se muestra durante la lectura asíncrona del banco. Se mantiene la espera para restaurar formatos y actividades dependientes de ese banco.
- La prueba espera cada lista y simula restaurar el borrador numérico en el simulacro abierto desde fracciones. Pasaron 10 pruebas JVM de PracticeReviewTest, LessonRecallTest y PracticeMockExamTest.
- Siguiente tarea. Confirmar en CI el recorrido Compose y revisar el registro si persiste el fallo. Sin APK.

### Repaso selectivo del simulacro · base 0698022
- CI 51166472328 aprobada en los tres trabajos, incluido el recorrido desde biblioteca con restauración del borrador.
- El resumen permite mostrar y escuchar solo los errores sin iniciar un reintento. La narración conserva el número y lee el enunciado antes de explicar. No se ofrecen correcciones en intentos incompletos.
- Pasaron 12 pruebas JVM de PracticeMockExamTest y PracticeNarrationTest. Siguiente tarea. Confirmar el filtro y su reinicio tras corregir en CI Compose. Revisar continuidad del filtro al consultar el lector. Sin APK.

### Continuidad del resumen al abrir el lector · base 3305daf
- CI 51168555732 aprobada. El filtro y la posición de desplazamiento se conservan fuera de la vista que el lector reemplaza. El filtro cambia con el intento y la posición se reinicia al cambiar de pregunta.
- Pasaron 12 pruebas JVM de PracticeMockExamTest y PracticeNarrationTest. La prueba Compose activa el filtro antes de abrir la lectura, restaura la pantalla y verifica las explicaciones tras volver dos veces.
- Siguiente tarea. Confirmar en CI el retorno al resumen y revisar la integración de la recomendación de Mochi al finalizar el simulacro sin modificar notas ni recompensas. Sin APK.

### Orientación de Mochi al cerrar el simulacro · base 3b69798
- CI 51170727569 aprobada. El resumen visual y narrado usa KALE para recomendar una metodología según las respuestas actuales al completar cada intento, sin alterar notas ni recompensas.
- Pasaron 21 pruebas JVM de PracticeMockExamTest, PracticeNarrationTest y KalePracticeEvaluatorTest. Se añadieron comprobaciones Compose para el cambio de recuperación a repetición espaciada.
- Siguiente tarea. Verificar Compose en CI y facilitar la apertura de la práctica recomendada desde el resumen conservando el resultado. Sin APK.

### Práctica desde el resultado del simulacro · base d6ddbe3
- CI 51172844849 aprobada. El botón del resumen abre VerifiedMathPractice con el método de Mochi y el mismo perfil y curso. El simulacro mantiene su estado mientras se practica. Solo la práctica verificada usa el registro habitual de evidencias.
- Pasaron 21 pruebas JVM de PracticeMockExamTest, PracticeNarrationTest y KalePracticeEvaluatorTest. Prueba Compose ampliada para abrir repetición espaciada y volver a ambos resultados.
- Siguiente tarea. Confirmar la navegación en CI y probar restauración durante la práctica y retorno al filtro de errores. Sin APK.

### Restauración del repaso recomendado · base ebde859
- CI 51175019614 aprobada. La práctica explica cómo volver al resultado. MockProgress rechaza reintentos con errores respondidos después de una posición aún pendiente.
- Pasaron 22 pruebas JVM de PracticeMockExamTest, PracticeNarrationTest y KalePracticeEvaluatorTest. Se amplió Compose para restaurar la práctica y comprobar el filtro y las explicaciones al regresar.
- Siguiente tarea. Confirmar la CI de restauración y comprobar el registro de evidencias al completar una práctica desde el simulacro. Sin APK.

### Registro separado de la práctica recomendada · base bb72e61
- CI 51176877592 aprobada. La pantalla aclara que el simulacro no afecta la nota y la práctica se evalúa por separado.
- Pasaron 10 pruebas JVM de KaleEvidenceSaveTest y KaleSessionPolicyTest. La prueba Compose usa un registrador de prueba y exige cero escrituras del simulacro y una sola de la práctica tras restaurar, con curso, método, tres retos e identificador.
- Siguiente tarea. Verificar en CI el recorrido ampliado y cubrir el reintento de guardado desde el simulacro ante un fallo de conexión. Sin APK.

### Reintento de guardado desde el simulacro · base 71a4dfd
- CI 51179048827 aprobada. Ante IOException se sugiere revisar internet y guardar de nuevo sin repetir la práctica. Se conserva la confirmación de salida y se propaga la cancelación.
- Pasaron 5 pruebas JVM de KaleEvidenceSaveTest. Compose simula un tiempo de espera agotado y exige dos llamadas idénticas con el mismo intento y puntuación, sin otra escritura tras restaurar.
- Siguiente tarea. Confirmar CI y comprobar cómo el repositorio transmite errores de conectividad al evaluador, distinguiendo fallos locales de red. Sin APK.

### Guardado local y avisos de conectividad · base 41b7d7f
- CI 51180888650 aprobada. PrivateEntry usa LocalMentiViewModel y recordVerified escribe en una transacción local. SQLiteFullException al registrar la práctica activa el aviso de espacio. Una IOException genérica ya no activa el consejo de revisar internet.
- Pasaron 6 pruebas JVM de KaleEvidenceSaveTest. Compose simula falta de espacio y comprueba el reintento con el mismo identificador.
- Siguiente tarea. Confirmar CI y revisar la recuperación si falla la actualización del perfil después de confirmar la transacción local. Sin APK.

### Confirmación de práctica independiente de la recarga · base 01ad998
- CI 51183001167 aprobada. LocalMentiViewModel conserva el éxito de la transacción si falla la lectura posterior y avisa únicamente al perfil correspondiente. Un fallo de escritura conserva su causa y permite reintentar.
- Pasaron 10 pruebas JVM de LocalPracticeCommitTest y KaleEvidenceSaveTest, incluidas cancelación en ambas fases, lectura fallida sin segunda escritura y éxito sin aviso.
- Siguiente tarea. Verificar CI y ofrecer recarga del perfil desde el aviso sin reiniciar la aplicación ni repetir la escritura. Sin APK.

### Actualizar el perfil desde el aviso · base b497902
- CI 51185002152 aprobada. Tras guardar la práctica, si falla la recarga se puede elegir Actualizar o cerrar el aviso. Cada acción consume una solicitud del perfil y grado actuales. El reintento llama a refresh sin volver a registrar la práctica.
- Pasaron 13 pruebas JVM de LocalPracticeCommitTest y KaleEvidenceSaveTest, incluidas cancelación, cambio de perfil y segunda lectura fallida.
- Siguiente tarea. Confirmar CI y probar en Compose la acción Actualizar y el cierre del aviso. Sin APK.

### Aviso de recarga del perfil en Compose · base f120340
- CI 51186855645 aprobada. PrivateEntry usa PracticeReloadNotice y reinicia el efecto al cambiar el anfitrión del aviso, la solicitud, la cuenta o el grado.
- Pasaron 7 pruebas JVM de LocalPracticeCommitTest. Se añadieron tres casos Compose en PracticeReloadNoticeTest para actualizar una vez, cerrar sin recargar y retirar la acción al cambiar de grado. Pendientes de CI.
- Siguiente tarea. Verificar estos casos en CI y retomar el plan rector para priorizar la siguiente integración pendiente de KALE y OpenMAIC. Sin APK.

### Validación de preguntas de OpenMAIC para KALE · base c3380b5
- CI 51188873899 aprobada. El compilador de escenas rechaza enunciados duplicados con identificadores distintos, controles invisibles y alteraciones de dirección. Conserva la distinción entre exponentes y dígitos.
- En tools/kale-openmaic, node compile.mjs --check reprodujo las 10 escenas Kotlin y node --test *.test.mjs aprobó 13 pruebas sin omisiones. Se utilizó el DSL instalado, sin inferencia ni despliegue.
- Siguiente tarea. Extender a ecuaciones la comprobación matemática de las claves de respuesta que ya se aplica a fracciones. Sin APK.

### Claves matemáticas de ecuaciones en OpenMAIC · base 924d0cb
- CI 51199879603 aprobada. compileLesson valida las tres plantillas revisadas de ecuaciones antes de generar Kotlin. Comprueba el despeje en ambos lados, la sustitución decimal exacta y el coste de dos cuadernos con un solo envío. Otras redacciones requieren revisión.
- En tools/kale-openmaic, node compile.mjs --check reprodujo 10 escenas y node --test *.test.mjs aprobó 16 pruebas sin omisiones, incluidas claves incorrectas, soluciones equivalentes y opciones reordenadas.
- Siguiente tarea. Integrar las comprobaciones de fracciones en compileLesson y comprobar la coherencia de las explicaciones matemáticas con sus enunciados. Sin APK.

### Validación de fracciones al generar lecciones · base 4ee45a4
- CI 51201634054 aprobada. compileLesson verifica las claves y explicaciones de las tres plantillas revisadas de fracciones. Usa aritmética entera exacta y rechaza doble solución, denominador cero y factores incompatibles con la explicación.
- En tools/kale-openmaic, node compile.mjs --check reprodujo las 10 escenas y node --test *.test.mjs aprobó 18 pruebas sin omisiones. Las pruebas generales de superíndices usan ahora la escena de ahorro para aislarlas del validador de fracciones.
- Siguiente tarea. Verificar las explicaciones de ecuaciones y ajustar la prueba decimal para exigir coherencia de los pasos. Sin APK.

### Explicaciones matemáticas de ecuaciones · base d22806b
- CI 51203359596 aprobada. El flujo enumeraba solo las pruebas del compilador y fracciones. Ahora incluye todos los archivos *.test.mjs de tools/kale-openmaic.
- El compilador contrasta los pasos de las tres plantillas de ecuaciones con los datos y la solución, incluida la sustitución decimal. node --test *.test.mjs aprobó 19 pruebas y node compile.mjs --check reprodujo las 10 escenas.
- Siguiente tarea. Confirmar la ejecución de ecuaciones en CI y conectar la validación de los cálculos de ahorro con las escenas de conocimientos para la vida. Sin APK.

### Conocimientos para la vida en OpenMAIC · base 5cf04fc
- CI 51205241090 aprobada. El compilador verifica las seis plantillas de ahorro y presupuesto, sus claves, explicaciones y continuidad de importes. El plazo de cinco semanas corresponde a la redacción revisada.
- En tools/kale-openmaic pasaron 23 pruebas con node --test *.test.mjs y se reprodujeron 10 escenas con node compile.mjs --check. Se probaron aportes parciales, saldos incompatibles y dos compras asequibles.
- Siguiente tarea. Confirmar CI y conectar los ejercicios financieros de KALE con el repaso de los errores concretos de estas escenas. Sin APK.

### Repaso financiero según errores · base 392a1d5
- CI 51207088290 aprobada. El compilador vincula seis pistas a los identificadores de las preguntas de ahorro y presupuesto. El lector muestra y narra solo las correspondientes a errores pendientes, en orden y sin duplicados.
- node compile.mjs generó las dos lecciones actualizadas, --check reprodujo las 10 escenas y pasaron 23 pruebas Node y una JVM de FinanceReviewTest sobre el catálogo compilado.
- Siguiente tarea. Confirmar CI y probar en Compose que corregir un error retira su pista al volver al resumen financiero. Sin APK.

### Pistas durante el repaso financiero · base 8cfc09f
- CI 51208820970 aprobada. Consultar concepto durante el reintento muestra y narra la pista del reto original antes del concepto. La primera ronda conserva su presentación.
- Pasaron FinanceReviewTest en JVM y cuatro pruebas de finance.test.mjs. Se añadió un recorrido Compose de ahorro con dos errores, corrección parcial, restauración y corrección final, pendiente de CI.
- Siguiente tarea. Verificar el recorrido en CI y extender las pistas por error a las escenas de fracciones y ecuaciones. Sin APK.

### Pistas de repaso en las diez escenas · base 4cffec1
- CI 51210595466 aprobada. Se añadieron 24 pistas para cubrir los 30 retos de las diez escenas en el resumen y en Consultar concepto durante los reintentos. El compilador exige una pista de texto acotado por identificador.
- node compile.mjs --check reprodujo 10 escenas. Pasaron 24 pruebas Node y LessonReviewHintsTest en JVM para el catálogo completo. No se comprobó la reproducción física de voz.
- Siguiente tarea. Verificar CI y probar la continuidad del repaso en lectura con pasaje y ayuda narrada. Sin APK.

### Contexto del lector y recuperación de CI · base d50af05
- CI 51212384820 falló antes de las pruebas Android por HTTP 429 de Maven Central en ambos intentos de nativeruntime-dist-compat 1.0.18. El segundo intento ahora prioriza la réplica de Google solo para ese módulo ante 429. HEAD del POM y JAR respondió 200. YAML y bash -n correctos.
- Consultar concepto incluye el pasaje en la narración y reserva la pista para reintentos. Pasaron 2 pruebas JVM de LessonReviewHintsTest. Se amplió VerifiedMathPracticeUiTest. Sin prueba de voz física.
- Siguiente tarea. Verificar CI, incluida la descarga de Robolectric y el recorrido Compose del lector. Sin APK.

### Repaso narrado de errores · base cdbceea
- CI 51213963978 aprobada. El trabajo 158187275746 registró 508 pruebas Android y 24 Node sin fallos ni omisiones. No se observó otro 429 ni se confirmó el uso de la réplica.
- El audio del resumen por reto conserva pasaje, pregunta, respuesta correcta y explicación sin enumerar distractores. Durante la pregunta se siguen leyendo las opciones. Pasaron 3 pruebas JVM de LessonReviewHintsTest. Sin prueba física de voz.
- Siguiente tarea. Confirmar CI y comprobar la continuidad de la narración al pasar del resumen a un reintento. Sin APK.

### Orientación por voz al repetir errores · base f7f8016
- CI 51215750808 aprobada. En el repaso, la narración de pregunta, concepto y explicación identifica la posición actual y el número original. La pregunta conserva sus opciones sin anticipar la corrección.
- Pasaron 7 pruebas JVM de LessonReviewHintsTest y NarrationCoordinatorTest. Se amplió Compose para cambiar la velocidad en el resumen y comprobarla al reintentar y restaurar. Sin reproducción física.
- Siguiente tarea. Confirmar CI y verificar cómo se conserva el ritmo de voz entre el lector y Mochi Profesor al iniciar una práctica desde la biblioteca. Sin APK.

### Velocidad compartida en Aprender · base 2df74b1
- CI 51217372626 aprobada. Aprender conserva la velocidad de voz entre lector, simulacro y práctica de Mochi, con reinicio al cambiar de perfil o grado.
- Pasaron 9 pruebas JVM de coordinación, arranque y división del texto (chunks aislado de Voice de Android). KaleTopicPracticeUiTest ahora comprueba 1,15× al restaurar el simulacro desde la biblioteca y al practicar después del simulacro.
- Siguiente tarea. Verificar Compose en CI y probar el reinicio al cambiar de perfil. Sin SDK local ni APK.

### Restauración de voz por perfil y grado · base 8e8dfc7
- CI 51861212922 aprobada. Aprender ahora valida el perfil, el grado y la velocidad al recuperar la pantalla. Un valor antiguo sin contexto vuelve al ritmo normal.
- LearnNarrationTest pasó 2 pruebas JVM con los tres ritmos, cambios de estudiante y grado y datos inválidos. Se añadió una comprobación de ritmo normal en KaleTopicPracticeUiTest.
- Siguiente tarea. Confirmar CI y comprobar el retorno de la biblioteca tras cambiar de grado. Sin APK.

### Biblioteca de Aprender por grado · base 549bba4
- CI 51862208394 aprobada. Aprender transmite el grado a la biblioteca y valida perfil y grado antes de restaurar la biblioteca o el cómic.
- Pasaron 3 pruebas JVM de LearnNarrationTest. KaleTopicPracticeUiTest comprueba el cierre al cambiar de décimo a undécimo y el grado visible al regresar. Pendiente de CI.
- Siguiente tarea. Verificar CI y proteger también la restauración del curso seleccionado y el modo de entrada a la práctica. Sin APK.

### Apertura de prácticas al restaurar Aprender · base 9e5b5cf
- Mientras corre CI 51863427855, se extendió la validación de perfil y grado al curso y modo de entrada. Solo se recuperan identificadores del catálogo y modos conocidos.
- Pasaron 4 pruebas JVM de LearnNarrationTest sobre el filtro compartido. Queda comprobar la restauración Compose en CI y añadir un escenario de recreación con otro grado desde un recordatorio. Sin APK.

### Recordatorios al recrear Aprender · base f87fba1
- CI 51863517228 aprobada tras el fallo de descarga de Robolectric en 51863427855. Se aisló por perfil y grado la posición del catálogo y el estado de las prácticas.
- Pasaron 4 pruebas JVM de LearnNarrationTest. Se amplió KaleTopicPracticeUiTest para recrear el repaso de agua en el mismo grado y comprobar que al cambiar de grado vuelve al catálogo sin alterar la fecha de repaso. Compose pendiente de CI.
- Siguiente tarea. Confirmar CI y comprobar la ruta de recordatorios desde Inicio al cambiar de grado. Sin APK.

### Restauración segura en Inicio y Aprender · base fb147c6
- CI 51864484467 registró un fallo entre 514 pruebas, NullPointerException en la recreación de Aprender. Se mantienen las comprobaciones del recordatorio y se asignan valores predeterminados explícitos para voz, biblioteca, cómic y modo de entrada.
- Inicio valida el curso del repaso con el mismo filtro de perfil y grado que Aprender y separa el estado del lector. Pasaron 4 pruebas JVM de LearnNarrationTest.
- Siguiente tarea. Verificar la recreación en CI y añadir cobertura directa del lector de Inicio. Sin APK.

### Prueba directa de Inicio · base 016d709
- Durante CI 51865649689 se añadió homeReviewReopensOnlyInTheOriginalGrade. Abre el refuerzo de agua desde Inicio, comprueba la pregunta tras recrear en décimo y el cierre al pasar a undécimo. git diff --check limpio. Verificar ambas rutas en la CI de este cambio.

### Verificación de 18526c4
- CI 51865742159 aprobada con 515 pruebas JUnit, cero fallos, errores u omisiones. Incluye ambas recreaciones de Inicio y Aprender y la corrección de 016d709.
- Siguiente tarea. Revisar el paso del refuerzo de Inicio a la práctica de Mochi para evitar que el lector quede abierto al regresar. Sin APK.

### Paso de Inicio a Mochi · base 5fb1451
- CI 51865742159 aprobada. OfflineLessonReader ya cierra el refuerzo antes de navegar. Se añadieron comprobaciones al regresar a Inicio en IntegratedProfileTest.
- MainActivity guarda curso y modo juntos. Solo restaura solicitudes completas del mismo perfil y grado con curso vigente. Pasaron 6 pruebas JVM de PendingPracticeTest y LearnNarrationTest.
- Siguiente tarea. Confirmar CI y revisar la continuidad de la velocidad de voz al salir del refuerzo de Inicio hacia Mochi. Sin APK.

CI 51866710787 de 736b5c0 aprobada. Pasaron las 517 pruebas JUnit sin errores ni omisiones. Sigue pendiente la continuidad de voz entre Inicio y Mochi.

### Velocidad entre pestañas · base 8297eb1
- CI 51866710787 aprobada. La navegación comparte la velocidad del perfil y grado actuales entre Inicio, Aprender y la biblioteca de Perfil. El cambio de grado también cierra la biblioteca de Perfil.
- Pasaron 10 pruebas JVM de LearnNarrationTest, NarrationCoordinatorTest y NarrationStartupTest. IntegratedProfileTest sigue el ajuste de 1,15× desde el refuerzo de ecuaciones, pasando por Mochi, hasta la biblioteca.
- Siguiente tarea. Verificar CI y revisar la narración del contenido multimedia de ciencias. Sin APK.

### Narración del ciclo del agua · base 0920ecd
- Mientras avanza CI 51867920391, el cómic comparte el ritmo de voz de la biblioteca en las viñetas, el reto y la nueva explicación audible de la condensación tras responder.
- ComicCompletionUiTest comprueba que al cambiar de 1,15× a 0,8× se actualiza la preferencia compartida y se conserva en el resultado. git diff --check limpio. Siguiente tarea. Verificar ambas rutas en CI y revisar la accesibilidad del banco de actividades.

CI 51868007255 tuvo un tiempo de espera entre 517 pruebas. La biblioteca usa Volver en lugar de lesson_return. La prueba ahora comprueba el retorno al catálogo antes de cerrar la biblioteca. Pendiente de confirmar en CI.

CI 51868809048 de 375c075 aprobada al reintentar el trabajo afectado por la resolución de Compose. 517 pruebas JUnit, cero fallos, errores u omisiones. Próxima tarea. Extender la velocidad compartida al banco de actividades de práctica. Sin APK.

### Voz del banco de práctica · base fd19573
- CI anterior 51868809048 aprobada. La biblioteca comparte velocidad con las escenas, el manga y las preguntas del banco. Después de responder se puede escuchar el resultado y la explicación.
- Pasaron 10 pruebas JVM de LearnNarrationTest, NarrationCoordinatorTest y NarrationStartupTest. AdaptiveBankReaderTest comprueba la transición de escena a reto sin mostrar la explicación antes de responder.
- Siguiente tarea. Verificar CI y completar la narración de lectura inmersiva. Sin APK.

### Lectura inmersiva por secciones · base 1ab7fdd
- Durante CI 51870059971 se añadió narración de la sección actual con título, ejemplo y pausa, introducción en la primera sección y glosario solo al abrirlo. Se oculta el botón si no hay términos.
- Nueva prueba Compose de cambio de sección y apertura del glosario con ritmo compartido. Verificar en CI y continuar con la narración de los argumentos visibles del debate. Sin APK.

CI 51870059971 y 51870126005 aprobadas. En 4dd0d7a pasaron las 519 pruebas JUnit sin errores ni omisiones. Pendiente la narración del debate. No se comprobó audio físico.

### Debate narrado · base e70fced
- CI previa 51870126005 aprobada. Pantalla y voz comparten los argumentos revelados y las evidencias abiertas. Se narran las consignas sin incorporar los textos escritos por el estudiante. Ver siguiente argumento y Escuchar debate son acciones separadas.
- Pasaron 2 pruebas JVM de DebatePresentationTest. Se añadió una prueba Compose para revelar argumentos, abrir y cerrar evidencias y conservar la velocidad al ir al reto.
- Siguiente tarea. Verificar CI y extender la narración a casos prácticos. Sin APK.

### Casos prácticos · base da17003
- Durante CI 51871101667 se añadió voz para el papel del estudiante, la situación, las evidencias abiertas con su origen y la tarea. Prueba Compose de apertura y cierre independiente y velocidad compartida. Verificar CI y continuar con exploración visual.

CI 51871101667 y 51871154687 aprobadas. En 7402353 pasaron 523 pruebas JUnit sin fallos, errores ni omisiones. Pendiente narración de exploración visual y comprobación de audio en dispositivo físico. Sin APK.

### Exploración visual narrada · base 8fe2574
- CI anterior 51871154687 aprobada. Dibujo, texto y voz filtran las conexiones con ambos extremos visibles. Mochi lee el diagrama o el elemento elegido y expresa área y volumen en unidades cuadradas y cúbicas.
- Pasaron 2 pruebas JVM de VisualStudyPresentationTest. Nueva prueba Compose de selección, ocultación de capa y velocidad al abrir el reto. Siguiente tarea. Verificar CI y revisar narración de simulaciones. Sin APK.

### Simulaciones narradas · base cfdb211
- Durante CI 51872245804 se añadió lectura de los supuestos, consigna, parámetros actuales con unidades y salidas del modelo. Pasó la prueba JVM con org.json para dos valores de masa. Se configuró Robolectric para Android y se amplió la prueba Compose de velocidad. Verificar CI y continuar con juegos educativos.

CI 51872245804 y 51872351003 aprobadas. En c572ec4 pasaron 527 pruebas JUnit sin fallos, errores ni omisiones. Pendientes la narración de juegos educativos y la prueba de audio físico. Sin APK.

### Voz en las rondas de cartas · base a3dd7d6
- CI anterior 51872351003 aprobada. El banco narra la ronda, cartas, selección y pista visible sin consultar la solución. Reordenar borra la pista anterior. La velocidad se comparte hasta el reto.
- Pasaron 2 pruebas JVM de GameRoundSpeechTest. AdaptiveBankReaderTest comprueba el intento incorrecto, reinicio, bloqueo del reto y velocidad tras acertar.
- Siguiente tarea. Verificar CI y revisar la transición a la práctica desde los cinco juegos de la sala. Sin APK ni prueba física.

### Voz en Laboratorio de patrones y Misión ingenio · base ff2240a
- Durante CI 51873303783 se añadió voz para el enunciado, opciones, elección y resultado. Las figuras se nombran en español y la explicación se incluye después de comprobar. Pasaron las 3 pruebas JVM de GameRoundSpeechTest. Siguiente tarea. Confirmar CI y conservar la velocidad al pausar y reanudar ambos juegos.

CI 51873303783 y 51873439257 aprobadas. En fca3ca2 pasaron 530 pruebas JUnit sin fallos, errores ni omisiones. Pendiente comprobar audio físico y mantener el ritmo tras pausar. Sin APK.

### Voz al reanudar los juegos de razonamiento · base fa4b108
- CI previa 51873439257 aprobada. Laboratorio de patrones y Misión ingenio usan la velocidad del perfil y grado al abrirse desde la sala o desde la práctica de Mochi. La preferencia se conserva fuera del diálogo.
- Pasaron 7 pruebas JVM de GameRoundSpeechTest y LearnNarrationTest. ExpeditionPauseUiTest comprueba el cambio de ritmo entre juegos y tras recrear la pantalla sin mezclar los avances.
- Siguiente tarea. Confirmar CI y revisar accesibilidad de Parejas de Mochi sin descubrir cartas ocultas. Sin APK ni audio físico.

### Parejas de Mochi · base ebe9af5
- Durante CI 51874458832 se añadió narración del tablero, progreso y acción disponible. Solo se nombran las fichas visibles. Pasaron 2 pruebas JVM de MemoryBoardSpeechTest. Se amplió la prueba de recreación y aislamiento de perfil en Compose. Verificar CI y continuar con Taller cromático.

CI 51874568051 de 00e0117 aprobada con 532 pruebas JUnit sin fallos, errores ni omisiones. Incluye los cambios de ebe9af5 cuya CI 51874458832 no pudo resolver Compose. Pendientes Taller cromático y comprobación física de audio. Sin APK.

### Taller cromático · base 1ab1527
- CI previa 51874568051 aprobada. Voz y lector de pantalla describen los pigmentos de arriba abajo. Se narran selección, movimientos, avisos y final de nivel. La siguiente selección limpia avisos antiguos.
- Pasaron 2 pruebas JVM de ColorBoardSpeechTest. ExpeditionPauseUiTest comprueba la velocidad al restaurar el taller. Siguiente tarea. Confirmar CI y añadir orientación hablada a Expedición de Mochi. Sin APK ni prueba física.

### Expedición de Mochi · base 79bbc53
- Durante CI 51875580479 se añadió orientación por fila, columna, estrellas, portal y casillas vecinas. La voz deja de proponer movimientos al terminar o perder las vidas y comparte la velocidad con el reto de recuperación. Pasaron 3 pruebas JVM de ExpeditionSpeechTest. Verificar CI y revisar el paso entre tienda y equipamiento de Mochi. Sin APK.

CI 51875580479 y 51875701243 aprobadas. En 897d926 pasaron 537 pruebas JUnit sin fallos, errores ni omisiones. Los cinco juegos cuentan con controles de voz. Falta comprobar reproducción física y revisar tienda y equipamiento. Sin APK.

### Equipamiento desde la tienda · base 0ac6140
- CI previa 51875701243 aprobada. La ficha de artículos propios usa la acción del vestidor para equipar o quitar sin otra compra. Se comprueban perfil, categoría y cantidad.
- Añadidas pruebas ShopGoalUiTest y ShopStockTest, pendientes de CI. Siguiente tarea verificar persistencia al reabrir. Sin APK.

En paralelo con CI 51894893763 se añadió outfitAndWalletSurviveClosingAndReopeningRoom. Comprueba dos reaperturas de SQLite tras equipar y quitar ropa, con saldo e inventario de prueba. Pendiente de CI y de validación física.

CI 51894975630 aprobada en d6c78f6, que incluye 7214c0e. Pasaron 540 pruebas JUnit sin fallos, errores ni omisiones, incluidas la ficha de tienda, la propiedad del inventario y dos reaperturas de Room. Siguiente tarea comprobar el cambio visual de los cuatro tipos de equipamiento en Mochi y el vestidor. Pendiente validación física. Sin APK.

### Lámpara de constelaciones · base d3af839
CI anterior 51894975630 aprobada. La tienda, el vestidor y la habitación dibujan la lámpara con descripción accesible. Se unificó la vista previa de cuatro categorías. ShopGoalUiTest comprueba visibilidad, cancelación y conservación de capas. Pendiente CI y revisión física de la composición. Sin APK.

CI 51895862736 aprobada para ac5d0e1 con 541 pruebas JUnit sin fallos, errores ni omisiones. KALE/OpenMAIC pasó 24 pruebas Node y la CI verificó la generación reproducible. La prueba Compose verifica visibilidad semántica de la lámpara y los datos de las otras capas. Falta inspección visual física. Siguiente tarea comprobar que las acciones del vestidor siguen accesibles en pantallas pequeñas al probar artículos. Sin APK.

### Vestidor adaptable · base 64a3346
CI previa 51895862736 aprobada. Se colocaron los controles junto al artículo seleccionado con salto de línea automático. ShopGoalUiTest cubre 240 dp y texto al 160%, cancelación y bloqueo de artículos ajenos al inventario. Pendiente CI y revisión física. Sin APK.

CI 51896881451 detectó que FlowRow conservaba ambos botones en la misma fila. Se fija una columna por debajo de 320 dp o con escala superior a 1,2. Se conserva la prueba original para verificar la corrección.

CI 51897516898 aprobada en 4f9e802 con 542 pruebas JUnit, cero fallos, errores u omisiones. Pasó la misma prueba de controles a 240 dp y 160%. También pasaron 24 pruebas Node de KALE/OpenMAIC. Siguiente tarea revisar navegación y filtros de la tienda con texto ampliado. Pendiente revisión física. Sin APK.

### Tienda adaptable · base 2f63126
CI previa 51897516898 aprobada. Las tarjetas y la paginación pasan a una columna con menos de 320 dp o texto superior al 120%. Los filtros de propiedad y saldo pueden cambiar de línea. Pendiente validar ShopGoalUiTest a 240 dp y 160% en CI. Sin APK.

CI 51899014323 aprobada en cd2bcda. Pasaron 543 pruebas JUnit sin errores, fallos ni omisiones, incluida navegación y filtros a 240 dp y 160%. También pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Siguiente tarea comprobar desplazamiento del detalle y confirmación de compra con altura limitada. Pendiente validación física. Sin APK.

### Compra en horizontal · base c92ec19
CI previa 51899014323 aprobada. Título y cuerpo de ficha y confirmación se desplazan juntos con acciones separadas. Nueva prueba de lectura, cancelación y compra a 640 × 320 dp y 160%. Pendiente CI y verificación física. Sin APK.

CI 51899964129 aprobada en 1f2280a. Pasaron 544 pruebas JUnit sin fallos, errores ni omisiones, incluida la compra horizontal con cancelación y una única confirmación. También pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Siguiente tarea verificar el paso de una respuesta incorrecta de Mochi Evaluador al repaso guiado por Mochi Profesor. Pendiente validación física. Sin APK.

### Repaso tras un error · base 1b89e94
CI previa 51899964129 aprobada. Se puede consultar y escuchar el ejemplo KALE de Mochi Profesor tras fallar sin cambiar la respuesta evaluada. Nueva prueba de restauración y avance al refuerzo en presupuesto. Pendiente CI y audio físico. Sin APK.

CI 51901087832 aprobada en 0caaaf7. Pasaron 545 pruebas JUnit sin fallos, errores ni omisiones. Se verificaron restauración del ejemplo, etiqueta de narración y transición al refuerzo en presupuesto. Pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Siguiente tarea comprobar la puntuación final y el registro único de evidencia tras repasar en ejercicios numéricos. Falta reproducción física. Sin APK.

### Repaso numérico · base ca9f06e
CI previa 51901087832 aprobada. Las correcciones identifican los retos donde se consultó el ejemplo durante el intento y proponen explicar el primer paso. Nueva prueba de puntuación y registro único tras dos restauraciones. Pendiente CI. Sin APK.

CI 51902141638 aprobada en 71ac560 con 546 pruebas JUnit sin fallos, errores ni omisiones. La prueba Compose conservó 1 de 2 y una llamada al registro de evidencia tras restaurar la pantalla dos veces. Pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Siguiente tarea comprobar que el reintento con otro método conserva el historial y empieza sin marcas de repaso anteriores. Pendiente validación física. Sin APK.

### Comparación de reintentos · base e9441a9
CI previa 51902141638 aprobada. El botón anticipa el método recomendado y el resultado muestra los aciertos y el método del intento anterior en la misma sesión. Prueba de dos intentos con restauración pendiente de CI. Sin APK.

CI 51903137479 aprobada en f59bf55. Pasaron 547 pruebas JUnit sin fallos, errores ni omisiones. La prueba de microaprendizaje a dominio verificó dos identificadores distintos, resultados 0/2 y 1/2 y ausencia de marcas heredadas tras restaurar. Pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Siguiente tarea integrar esta comparación en la narración de resultados y comprobar ritmos de distinta longitud. Pendiente validación física. Sin APK.

### Comparación narrada · base 03d0bea
CI previa 51903137479 aprobada. Mochi anuncia método, aciertos, total y porcentaje de cada intento. Pruebas pendientes de CI para ritmos de dos y tres retos en ambos sentidos y narración independiente de soluciones. Sin APK.

CI 51904274259 aprobada en cddafc2. Pasaron 548 pruebas JUnit sin fallos, errores ni omisiones. Se verificaron textos de 1/2 y 2/3 en ambos órdenes para todos los cursos y el control de voz de Compose. Pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Pendiente audio físico. Siguiente tarea revisar que el repaso narrado de correcciones incluya la orientación de los retos consultados. Sin APK.

### Orientación en correcciones narradas · base 35800fc
CI anterior 51904274259 aprobada. Se comparte el aviso del repaso entre texto y voz. Solo se narra antes de corregir el reto fallado donde se abrió el ejemplo. Pendiente CI para comprobar orden, duplicados y marcas ajenas. Sin APK.

CI 51905172128 aprobada en b3fe4a7. Pasaron 549 pruebas JUnit sin fallos, errores ni omisiones y 24 pruebas Node. Diez escenas OpenMAIC reproducibles. Verificado el texto de voz, pendiente reproducción física. Siguiente tarea comprobar si el historial educativo conserva la metodología de cada reintento al reabrir Room. Sin APK.

### Método exacto en Progreso · base 585bad4
CI anterior 51905172128 aprobada. Room ya conservaba el método, pero la lectura perdía su clave. Progreso y orientación reciben ahora la clave local validada contra la estrategia. Se mantiene el comportamiento previo para registros antiguos. Prueba de reapertura con dos métodos de la misma estrategia pendiente de CI. Sin APK.

CI 51906328951 aprobada en 2509e10. Pasaron 550 pruebas JUnit sin fallos, errores ni omisiones. Tras reabrir SQLite se distinguieron Auditivo y Microaprendizaje, con sus respectivos totales y sin duplicar el primer intento. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea verificar en Compose la presentación del último método y la compatibilidad con registros históricos sin clave. Pendiente validación física. Sin APK.

### Historial en Progreso · base a6dadd3
CI anterior 51906328951 aprobada. Progreso muestra también el intento anterior con su propio total y solo identifica el método cuando está registrado y coincide con la estrategia. Prueba Compose con registro antiguo y otro perfil pendiente de CI. Sin APK.

CI 51907367865 aprobada en b29db77. Pasaron 550 pruebas JUnit sin errores, fallos ni omisiones, incluidas las comprobaciones de Progreso con 1/2 y 0/3, método antiguo ausente, exclusión de otro perfil y promedio intacto. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea conectar el historial con el repaso del curso indicado por Mochi. Pendiente validación física. Sin APK.

### Repaso desde Progreso · base 2a8a2dd
CI anterior 51907367865 aprobada. El perfil privado comparte la navegación de Inicio para abrir el curso con menor proporción de aciertos recientes. Integración con Room y Compose pendiente de CI. Sin APK.

CI 51908452625 aprobada en 5037d8a. Pasaron 550 pruebas JUnit sin fallos, errores ni omisiones. IntegratedProfileTest abrió Ecuaciones (1/3) desde Progreso frente a Agua (2/3) sin crear otro intento al salir. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea verificar que la recomendación cambia al completar el refuerzo y desaparece cuando todos los últimos resultados son perfectos. Pendiente validación física. Sin APK.

### Repaso dinámico · base e0fc9c8
CI anterior 51908452625 aprobada. Progreso indica qué resultado motivó el repaso y reconoce los últimos intentos perfectos. Prueba Compose pendiente de CI para cambio de curso, cierre y reaparición del refuerzo. Sin APK.

CI 51909437848 aprobada en da0b3d9. Pasaron 551 pruebas JUnit sin errores, fallos ni omisiones. Compose verificó con datos simulados la transición Ecuaciones → Agua → últimos intentos perfectos → Ecuaciones. También pasaron 24 pruebas Node y se reprodujeron diez escenas OpenMAIC. Siguiente tarea verificar que la entrega real de evidencia en Room actualiza Progreso sin reabrir la aplicación. Pendiente validación física. Sin APK.

### Progreso después de guardar · base 34bf67a
CI previa 51909437848 aprobada. Se identifica el paso de un resultado parcial a todos los aciertos en un curso. IntegratedProfileTest consulta Progreso después de cada guardado de Porcentajes en Room sin reiniciar. Pendiente CI. Sin APK.

CI 51910467078 aprobada en e71e24d. Pasaron 551 pruebas JUnit sin fallos, errores ni omisiones. Room y Compose verificaron 1/2 → 2/2 en Porcentajes, dos intentos distintos, método de recuperación y retirada del refuerzo sin reinicio. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea comprobar el acceso al repaso programado tras resolver los errores del curso. Pendiente validación física. Sin APK.

### Repaso programado desde Progreso · base e4b851a
CI previa 51910467078 aprobada. Progreso comparte calendario y navegación de Inicio. Se muestra la fecha aunque el resultado sea perfecto y se habilita el acceso al vencer. Pendiente CI con fecha simulada y dos intentos Room. Sin APK.

CI 51911532924 aprobada en 2b064a9. Pasaron 551 pruebas JUnit sin fallos, errores ni omisiones. IntegratedProfileTest verificó fecha futura, acceso con fecha vencida simulada y salida sin alterar fecha ni dos intentos de Porcentajes en Room. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea verificar reprogramación al completar el repaso vencido y coherencia entre Inicio y Progreso. Pendiente validación física. Sin APK.

### Reprogramación de Porcentajes · base 83009e7
CI previa 51911532924 aprobada. Mochi confirma el repaso vencido completado con todos los aciertos. Se amplió IntegratedProfileTest para comprobar el intervalo de tres días, la fecha en tres pantallas y el registro de un único intento adicional. Pendiente CI. Sin APK.

CI 51912502448 aprobada en 9fae500. Pasaron 551 pruebas JUnit sin fallos, errores ni omisiones. Con vencimiento simulado se comprobó el avance al nivel 1, tres días de intervalo, fecha idéntica en resultado, Inicio y Progreso y tres registros distintos en Room con los dos anteriores intactos. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea verificar el intervalo de siete días y el retorno al día siguiente tras un error. Pendiente validación física. Sin APK.

### Refuerzo tras el repaso semanal · base 1a8f081
CI anterior 51912502448 aprobada. Mochi indica cuándo volver tras un error en un repaso vencido. Nueva prueba Compose con días simulados para el intervalo semanal y el retorno al nivel inicial. Pendiente CI. Sin APK.

CI 51913640351 aprobada en 11d4885. Pasaron 552 pruebas JUnit sin errores, fallos ni omisiones. Con días simulados, Porcentajes avanzó del nivel 1 al 2 por siete días y volvió al nivel 0 con refuerzo al día siguiente tras un error. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea comprobar que la narración del resultado comunique la próxima fecha de repaso sin revelar soluciones. Pendiente validación física. Sin APK.

### Calendario narrado · base c797c2d
CI anterior 51913640351 aprobada. La narración del resultado anuncia el día en español de Colombia según el calendario UTC del curso. Se mantiene independiente la lectura de soluciones. Pendiente CI y audio físico. Sin APK.

CI 51914629165 aprobada en 10ff75b. Pasaron 553 pruebas JUnit sin errores, fallos ni omisiones. Se verificó el texto de la fecha antes del caso sin anticipar soluciones. Pasaron 24 pruebas Node y diez escenas OpenMAIC reproducibles. Siguiente tarea comprobar el acceso a la siguiente práctica desde el perfil educativo y su ajuste al diagnóstico. Pendiente validación de audio físico. Sin APK.

### Perfil y práctica · base d1c7254
CI previa 51914629165 aprobada. KALE busca estrategias válidas por asignatura antes de usar la general. Prueba de regresión para Álgebra y Porcentajes pendiente de CI. Siguiente tarea verificar navegación desde perfil. Sin APK.

CI 51928452894 aprobada en 5a7913a con 554 pruebas JUnit sin fallos, errores ni omisiones. Ecuaciones conserva recuperación activa y Porcentajes usa la estrategia general. Pasaron 24 pruebas Node y diez escenas reproducibles. MainActivity conecta Inicio y Progreso con la práctica. Siguiente tarea verificar el recorrido desde la confirmación del perfil hasta esa práctica. Sin APK.

### Perfil confirmado y primera práctica · base e98319c
CI anterior 51928452894 aprobada. LearnScreen espera la recomendación al cambiar las evidencias. Se amplió la prueba Room desde la confirmación del perfil privado hasta la selección del método en Porcentajes. Pendiente CI y navegación física. Sin APK.

CI 51929501052 aprobada en 6194a55. Pasaron 554 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Room y KALE confirman dominio para la primera práctica de Porcentajes del perfil probado. Falta probar la interfaz en Android. Siguiente tarea verificar el cambio de recomendación tras guardar el primer intento sin perder la preferencia multimedia. Sin APK.

### Adaptación tras el primer resultado · base c64f703
CI anterior 51929501052 aprobada. LearnScreen conserva la consulta del perfil durante la práctica y recalcula el método al cambiar resultados sin volver a la pantalla de carga. Prueba con evidencia simulada 3/3 y preferencia de voz pendiente de CI. Sin APK.

CI 51930519820 aprobada en 5847e9a. Pasaron 555 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Con 3/3 simulado KALE pasó de dominio a repetición espaciada conservando voz. Siguiente tarea probar persistencia y relectura del resultado desde Room. Pendientes interfaz y audio físicos. Sin APK.

### Persistencia del primer resultado · base accf4c7
CI previa 51930519820 aprobada. Nueva prueba de integración con cierre de Room, lectura antes del reintento y verificación de método, voz y ausencia de duplicados. Pendiente CI. Sin APK.

CI 51931556909 detectó un fallo en la nueva prueba al pedir otra pregunta tras la ruta adaptativa. Ahora se comprueba la pantalla final antes de confirmar. Pendiente nueva CI.

CI 51932286768 aprobada en 8dd4114. Pasaron 556 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Tras cerrar y reabrir Room se recuperó 3/3 en Porcentajes, repetición espaciada y voz. Reintentar el guardado no duplicó evidencia. Siguiente tarea verificar que al cambiar de grado se aíslen los resultados anteriores. Pendientes interfaz y audio físicos. Sin APK.

### Resultados por nivel · base 9c1a7ac
CI previa 51932286768 aprobada. Room registra y filtra el nivel en prácticas verificadas. Los intentos antiguos sin nivel se asocian al nivel activo antes del primer cambio porque no se conoce su origen. Pendiente CI de ida y vuelta entre primaria y secundaria. Sin APK.

CI 51933760880 detectó que la copia rechazaba el nuevo campo del perfil. Se incluye en la lista permitida con validación de nivel. Pendiente CI.

CI 51934415295 aprobada en e191316 con 557 pruebas JUnit sin fallos, errores ni omisiones. Room recuperó por separado 3/3 en primaria y 1/3 en secundaria. Restauración del perfil aprobada. Pasaron 24 pruebas Node y diez escenas reproducibles. Siguiente tarea probar registros antiguos sin nivel y reintentos entre niveles. Sin APK.

### Reintentos por nivel · base 7fe3015
CI previa 51934415295 aprobada. Room contrasta el nivel del modelo de vista dentro de la transacción y rechaza reintentos de otro nivel. Prueba con registro antiguo sin nivel y dos cambios pendiente de CI. Sin APK.

CI 51935945537 aprobada en bae3016. Pasaron 558 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. El registro antiguo 2/3 se recuperó una sola vez al volver a primaria. Secundaria y décimo rechazaron sus reintentos. Siguiente tarea verificar que un cambio de nivel durante una práctica descarte la sesión anterior en la interfaz. Sin APK.

### Cambio de nivel con práctica abierta · base fa66f34
CI anterior 51935945537 aprobada. El guardado privado conserva el perfil y nivel de la pantalla original y rechaza una sesión distinta. Se amplían dos pruebas Compose para comprobar el cierre al pasar a décimo y volver a secundaria. Pendiente CI. Sin APK.

CI 51936976577 aprobada en 48bea69. Pasaron 558 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Compose volvió al catálogo al cambiar de nivel y no reabrió la práctica al regresar. Siguiente tarea probar directamente un guardado tardío del modelo de vista tras cambiar de nivel. Pendiente validación física. Sin APK.

### Guardado tardío en el modelo de vista · base 693a742
CI previa 51936976577 aprobada. Se serializan las recargas del panel y se prueba un guardado tardío de primaria desde secundaria con Room y LocalMentiViewModel. Pendiente CI y validación física. Sin APK.

CI 51938027950 aprobada en 4606724 tras reintentar la resolución del complemento Compose. Pasaron 559 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. El modelo rechazó el guardado tardío y ambos historiales permanecieron vacíos. Siguiente tarea comprobar el guardado válido del nivel nuevo y su reflejo en Progreso. Sin APK.

### Progreso tras cambiar de nivel · base 0134b24
CI anterior 51938027950 aprobada. Progreso reinicia la posición de lectura al cambiar de perfil o nivel. Prueba ampliada con guardado válido en secundaria, cambio a primaria y regreso a secundaria. Pendiente CI. Sin APK.

CI 51939130568 aprobada en cf3ac22. Pasaron 559 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Progreso mostró 2 de 3 en un intento en secundaria, lo ocultó en primaria y lo recuperó al volver. Siguiente tarea comprobar el aislamiento de las fechas de repaso entre niveles. Pendiente validación física. Sin APK.

### Calendario por nivel · base 652ef6c
CI previa 51939130568 aprobada. Inicio, Aprender, Progreso y prácticas usan el mismo calendario por nivel. El primer nivel consultado conserva las claves antiguas sin grado. La copia convierte claves locales a niveles explícitos. Pendiente CI con cambio de grado y restauración inversa. Sin APK.

CI 51940381264 aprobada en 50aff68. Pasaron 560 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. La prueba de restauración recuperó fechas independientes para primaria y secundaria con orden inicial inverso. Siguiente tarea validar la restauración en una instalación sin preferencias anteriores. Pendiente validación física. Sin APK.

### Restauración de calendarios sin preferencias previas · base 2533bd2
CI anterior 51940381264 aprobada. El vínculo de nivel y las fechas se escriben juntos bajo el mismo bloqueo que usa la primera consulta. Prueba de restauración, actualización local y reexportación pendiente de CI. Sin APK.

CI 51941356620 aprobada en 2558d7d. Pasaron 561 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric recuperó fechas independientes sin preferencias previas, dejó décimo vacío y conservó el cambio local al repetir la restauración y exportar. Siguiente tarea verificar en Inicio la apertura del repaso restaurado con el nivel correcto. Pendiente Android físico. Sin APK.

### Repasos restaurados desde Inicio · base 9590224
CI previa 51941356620 aprobada. Inicio indica nivel y cantidad de repasos en la sección. Nueva prueba con fechas vencidas en primaria y secundaria y apertura sin calificación. Pendiente CI. Sin APK.

CI 51942470452 aprobada en 251fdcb. Pasaron 562 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. En Robolectric, Inicio mostró un repaso de primaria, abrió Porcentajes sin registrar evaluación y excluyó Agua de secundaria. Siguiente tarea comprobar el acceso desde Progreso al calendario restaurado y su actualización al finalizar. Pendiente validación física. Sin APK.

### Calendario de Progreso sin historial · base e6e992e
CI previa 51942470452 aprobada. Progreso muestra fechas restauradas sin inventar intentos y reutiliza el mismo control de repaso con historial. Pendiente CI de apertura, práctica y actualización. Sin APK.

CI 51943580006 aprobada en b497bd4. Pasaron 563 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. En Robolectric, Progreso abrió Porcentajes sin historial ni calificación del repaso y mostró la próxima fecha a tres días tras dos aciertos. Siguiente tarea ordenar los repasos restaurados por vencimiento y verificar varios cursos simultáneos. Pendiente validación física. Sin APK.

### Orden del calendario restaurado · base 8569947
CI previa 51943580006 aprobada. Progreso ordena los cursos sin historial por fecha y usa el orden del catálogo para empates. Inicio y Aprender reutilizan el calendario. Pendiente CI de fechas simultáneas, exclusiones y datos inválidos. Sin APK.

CI 51944572888 aprobada en 9b408da. Pasaron 564 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. El calendario devolvió días 8, 10, 10 y 15, excluyendo el curso con historial, la fecha inválida y el otro nivel. Siguiente tarea verificar la selección de los dos cursos simultáneos desde Aprender. Pendiente validación física. Sin APK.

### Repasos simultáneos en Aprender · base 5aa0c26
CI previa 51944572888 aprobada. Aprender agrupa por día y muestra la cantidad de repasos pendientes. Prueba de apertura de Agua y Porcentajes en orden inverso sin alterar las fechas pendiente de CI. Sin APK.

CI 51945661703 aprobada en 15f25d3. Pasaron 565 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Compose abrió Agua y Porcentajes del mismo día en orden inverso y conservó ambas fechas. Siguiente tarea comprobar que completar un curso reprograme solo ese curso y actualice el contador. Pendiente Android físico. Sin APK.

### Reprogramación individual · base edde8d6
CI previa 51945661703 aprobada. Se marcaron los días como encabezados accesibles y se amplió la prueba de Aprender para completar Porcentajes y conservar Agua. Pendiente CI. Sin APK.

CI 51946850015 aprobada en 1ff8fa9. Pasaron 565 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric confirmó que el contador baja de dos a uno, Agua conserva la fecha y Porcentajes se programa a tres días con una sola escritura de evidencia. Siguiente tarea comprobar la desaparición del encabezado tras completar el último repaso y la persistencia al reabrir. Pendiente Android físico. Sin APK.

### Último repaso · base 199f674
CI previa 51946850015 aprobada. Aprender indica que los repasos están al día solo con agenda futura y sin vencidos. Pruebas de restauración y de pendientes simultáneos en espera de CI. Sin APK.

CI 51947936427 aprobada en 98e3289. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Al restaurar Compose desaparece el día vencido, se mantiene la próxima fecha y se registra una sola evidencia. Con Agua pendiente no se anuncia que todo esté al día. Siguiente tarea verificar reapertura completa desde Inicio con Room y navegación a Aprender. Pendiente Android físico. Sin APK.

### Agenda entre pestañas · base 6293a02
CI anterior 51947936427 aprobada. Próxima fecha como encabezado accesible y prueba integrada de Inicio y Aprender antes y después de reabrir Room. Pendiente CI. Sin APK.

CI 51949053749 aprobada en f0c9180. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric confirmó la misma fecha para Porcentajes en Inicio y Aprender antes y después de desmontar la interfaz y reabrir Room. Siguiente tarea integrar la recomendación de Mochi Evaluador al volver a practicar un tema con errores y comprobar que respete su fecha de repaso. Pendiente Android físico. Sin APK.

### Mochi Evaluador al reintentar · base dd040c1
CI previa 51949053749 aprobada. Consejo del último intento válido del curso y perfil antes de iniciar si hubo errores. Pendiente verificar fecha y ocultación durante ejercicios en CI. Sin APK.

CI 51961361776 aprobada en 30b7d90. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric confirmó el consejo tras acertar una de dos preguntas, fecha intacta al consultarlo y ocultación al empezar. Siguiente tarea comprobar que el consejo anterior desaparezca al dominar el curso y reabrir Room. Pendiente Android físico. Sin APK.

### Recuperación con Mochi · base c5a59e2
CI previa 51961361776 aprobada. Tras pasar de errores a pleno se propone explicar el procedimiento. Pendiente verificar reapertura de Room y agenda en CI. Sin APK.

CI 51962542733 aprobada en 031232b. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric confirmó que al reabrir Room tras pasar de 1/2 a 2/2 aparece la propuesta de explicación, desaparece el consejo anterior y se conserva la fecha. Siguiente tarea conectar la propuesta con la actividad de respuesta abierta sin alterar la calificación. Pendiente Android físico. Sin APK.

### Explicación voluntaria · base 690a934
CI anterior 51962542733 aprobada. Actividad local con revisión de conceptos y ejemplo del curso, sin persistir el borrador. Pendiente verificar nota, intentos y agenda en CI. Sin APK.

CI 51963715101 aprobada en 6c76933 tras reintentar por fallo de descarga Maven de Robolectric. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. La explicación de Porcentajes mantuvo dos intentos con notas 2/2 y 1/2 y la misma fecha. Siguiente tarea probar borrado de datos personales y edición tras una explicación incompleta. Pendiente Android físico. Sin APK.

### Privacidad del borrador · base c2e8b1e
CI previa 51963715101 aprobada. Se explica el borrado preventivo al revisar. Prueba integrada de correo, teléfono, edición y reapertura pendiente de CI. Sin APK.

CI 51966077698 aprobada en 824a93f. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric confirmó el borrado de correo y teléfono de prueba, conservación del texto incompleto, retirada del comentario al editar y reapertura vacía sin cambios de nota, intentos ni fecha. Siguiente tarea conectar la narración de Mochi Profesor con la consigna y el ejemplo de esta actividad sin leer el borrador. Pendiente Android físico. Sin APK.

### Narración de recuperación · base edf5d02
CI previa 51966077698 aprobada. Se reutiliza NarrationControl con velocidad compartida y solo texto del catálogo. Pendiente CI para la transición entre consigna y ejemplo. Sin APK.

CI 51967218518 aprobada en abe867d. Pasaron 566 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. Robolectric confirmó las etiquetas de lectura tras datos privados, revisión, edición y reapertura. Siguiente tarea verificar con lector de prueba los textos emitidos y la interrupción al cerrar. Pendiente audio en Android físico. Sin APK.

### Lector de prueba · base 67527a6
CI previa 51967218518 aprobada. Reproductor sustituible en Compose para comprobar texto, velocidad y cierre al revisar y salir. Pendiente CI. Sin APK.

CI 51968401540 aprobada en 26a5d3b. Pasaron 567 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. El lector simulado recibió solo consigna y ejemplo a 0,8× y se cerró al revisar y salir. Pendiente audio en Android físico. Siguiente tarea comprobar la interrupción al pasar a segundo plano y evitar reinicio automático. Sin APK.

### Narración en segundo plano · base 163901a
CI previa 51968401540 aprobada. Se bloquea el inicio de voz fuera de RESUMED. Prueba de pausa, parada y regreso pendiente de CI. Sin APK.

CI 51969571941 aprobada en e1b95aa. Pasaron 568 pruebas JUnit sin fallos, errores ni omisiones, 24 pruebas Node y diez escenas reproducibles. El lector simulado se detuvo al pausar, ignoró clics en pausa y en segundo plano y exigió nueva pulsación al volver. Pendiente audio en Android físico. Siguiente tarea validar el cambio entre narración de una lección OpenMAIC y práctica KALE sin superposición. Sin APK.

### Voz entre KALE y OpenMAIC · base 9796d29
CI anterior 51969571941 aprobada. Prueba integrada en Presupuesto con lector simulado para comprobar interrupción en ambos sentidos, velocidad y entrada al ejercicio. Pendiente CI. Sin APK.

CI 51970738425 falló en el ayudante de desplazamiento. Se pulsa directamente el botón fijo de regreso del lector.

CI 51971566689 aprobada en d4ddccb al reintentar tras fallo intermitente de AsyncProfileExperienceTest línea 33. Pasaron 569 pruebas JUnit, 24 Node y diez escenas reproducibles. Lector simulado detenido en ambos cambios y al comenzar el ejercicio con velocidad 1,15×. Siguiente tarea sincronizar la prueba del perfil con la bienvenida visible. Pendiente audio físico. Sin APK.

### Perfil asíncrono · base c73ce05
CI anterior 51971566689 aprobada al reintentar. Se espera tanto el estado como el nodo de Compose en bienvenida, guardado, bloqueo y pregunta. Se mantienen las aserciones y el límite de cinco segundos. Pendiente CI. Sin APK.

CI 51974295426 aprobada en b190514 en el primer intento. Pasaron 569 pruebas JUnit sin fallos, errores ni omisiones, 24 Node y diez escenas reproducibles. Vigilar recurrencia en próximas ejecuciones. Siguiente tarea comprobar que el diagnóstico interrumpido durante el guardado se reanude sin duplicar respuestas tras reabrir Room. Pendiente Android físico. Sin APK.

### Diagnóstico interrumpido · base 553fa83
CI previa 51974295426 aprobada. Se inyecta fallo de E/S antes y después de escribir la segunda respuesta con Room. Pendiente CI para comprobar dos reaperturas y ausencia de duplicados. Sin APK.

CI 51975579591 aprobada en 8081233. Pasaron 571 pruebas JUnit sin fallos, errores ni omisiones, 24 Node y diez escenas reproducibles. Robolectric con SQLite nativo confirmó que solo se repite la pregunta no guardada. Tras dos reaperturas ambos casos conservan dos respuestas y revisión 3. Siguiente tarea verificar pérdida de confirmación al finalizar el diagnóstico y disponibilidad del perfil para KALE. Pendiente Android físico. Sin APK.

### Confirmación final y KALE · base e533883
CI anterior 51975579591 aprobada. Dos pruebas de interrupción antes y después del guardado final con doble reapertura y navegación a Inicio. Pendiente CI. Sin APK.

CI 51976796644 aprobada en 1511a6c. Pasaron 573 pruebas JUnit sin fallos, errores ni omisiones, 24 Node y diez escenas reproducibles. Robolectric y SQLite nativo confirmaron que el borrador no alimenta KALE, se recuperan las 12 respuestas y solo hay una confirmación. Tras reabrir, Inicio recupera dominio en Porcentajes y manga en Agua. Siguiente tarea comprobar el mismo fallo al reemplazar un perfil confirmado en una repetición voluntaria. Pendiente Android físico. Sin APK.

### Repetición voluntaria · base d88e71c
CI anterior 51976796644 aprobada. Dos casos nuevos de fallo al reemplazar un perfil con cambio de manga a voz en Agua. Pendiente CI. Sin APK.

CI 51977932562 aprobada en f8da55b. Pasaron 575 pruebas JUnit sin fallos, errores ni omisiones, 24 Node y diez escenas reproducibles. Robolectric con SQLite nativo confirmó que KALE conserva manga mientras el cambio está pendiente y ofrece voz tras confirmar, con una sola revisión y el perfil anterior intacto. Siguiente tarea comprobar que el cambio llegue al lector de Agua desde Inicio sin ajustes manuales. Pendiente Android físico. Sin APK.

### Formato de Agua desde Inicio · base 6b68354
CI previa 51977932562 aprobada. Prueba integrada de cambio de manga a voz y orden del lector OpenMAIC de ecosistema al repetir el perfil. Pendiente CI. Sin APK.

CI 51979115723 aprobada en a9d9f43. Pasaron 576 pruebas JUnit sin fallos, errores ni omisiones, 24 Node y diez escenas reproducibles. Robolectric confirmó que Agua cambia de manga a voz desde Inicio, muestra el control antes del concepto en Ecosistema y conserva voz al regresar. Siguiente tarea integrar una escena OpenMAIC específica del ciclo del agua y conservar Ecosistema como ampliación. Pendiente Android físico. Sin APK.

### Ciclo del agua · base dd6baa6
CI anterior 51979115723 aprobada. Escena integrada en biblioteca y práctica de Agua con tres preguntas, pistas y narración. Ecosistema permanece disponible. Pasaron 25 pruebas Node y once escenas reproducibles. Pendiente CI Android. Sin APK.

CI 51980525380 no resolvió el complemento de Compose. CI 51980781348 compiló y detectó que faltaba el enlace inverso de la nueva escena a Agua. Se añade y se comprueban las once correspondencias.

CI 51981540817 aprobada en a75f8bb. Pasaron 576 pruebas JUnit sin fallos, errores ni omisiones, 25 Node y once escenas reproducibles. Robolectric comprobó desde Agua el lector con voz prioritaria y el regreso para abrir Ecosistema. Siguiente tarea comprobar el recorrido de las tres preguntas desde la biblioteca, corrección y regreso a KALE sin calificación adicional. Pendiente Android físico. Sin APK.

### Biblioteca de repaso · base a21a016
CI previa 51981540817 aprobada. Se elimina la promesa de acceso sin conexión y se añade el recorrido de Agua con corrección de condensación y vuelta a KALE sin nota. Pendiente validar en CI y Android físico. Sin APK.

CI 51982902658 aprobada en 1919fc3. Pasaron 577 pruebas JUnit sin fallos, errores ni omisiones. En la nube pasaron 25 pruebas Node y se reprodujeron 11 escenas. Robolectric confirmó la corrección de un único error y el regreso a Agua sin crear nota. Siguiente tarea comprobar que una nota previa de Agua se conserva al repetir desde la biblioteca y reabrir Room. Pendiente Android físico. Sin APK.

### Refuerzo de Agua tras la evaluación · base 3a25dc1
CI anterior 51982902658 aprobada. Nuevo acceso desde el resultado al ciclo del agua con formato adaptado. Prueba ampliada para verificar el intento tras completar la biblioteca y reabrir Room. Pendiente CI y dispositivo físico. Sin APK.

CI 51984056136 falló al leer Room en la prueba. Tras reconectar la protección de la instancia de prueba, CI 51984991018 aprobada en 6a695f0 con 577 JUnit sin fallos, errores ni omisiones. Robolectric confirmó el regreso al resultado y el mismo intento 1/2 después de resolver los tres retos de biblioteca y reabrir Room. Pasaron 25 pruebas Node y se reprodujeron 11 escenas. Siguiente tarea integrar la recuperación activa de conocimientos en el repaso del ciclo del agua según la decisión de Mochi Evaluador. Pendiente Android físico. Sin APK.

### Recuperación activa de Agua · base 045caa2
CI previa 51984991018 aprobada. El lector compartido aplica la decisión de Mochi al resultado de Agua y conserva pistas por escena e intento. Prueba de salida, reanudación y revelación pendiente de CI. Sin APK.

CI 51986360412 aprobada en 5922caa. Pasaron 577 pruebas JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Robolectric confirmó pregunta antes del ejemplo, pista al reabrir, revelación voluntaria y nota original tras reabrir Room. Siguiente tarea adaptar el acceso al repaso programado de Agua desde Inicio para ofrecer la escena del ciclo junto a Ecosistema. Pendiente Android físico. Sin APK.

### Repaso programado desde Inicio · base b3e551a
CI previa 51986360412 aprobada. Inicio ofrece el ciclo del agua junto a Ecosistema en el mismo recordatorio. La pista se guarda por perfil, nivel, escena y fecha programada. Pendiente CI y Android físico. Sin APK.

CI 51987579387 aprobada en 0171be9. Pasaron 577 pruebas JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Robolectric confirmó la pregunta y la pista al reabrir desde Inicio y la presencia de Ecosistema. Siguiente tarea extender la selección de escena a los repasos pendientes en Aprender y comprobar que ambos accesos respeten la misma fecha. Pendiente Android físico. Sin APK.

### Repaso de Agua en Aprender · base 2a295f8
CI previa 51987579387 aprobada. Dos escenas comparten un único vencimiento y separan las pistas. Pruebas ampliadas para fechas y navegación desde Inicio y Aprender. Pendiente CI y Android físico. Sin APK.

CI 51988851817 aprobada en 6fbedfd. Pasaron 577 pruebas JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Robolectric confirmó que abrir Ecosistema desde Inicio y Ciclo del agua desde Aprender mantiene la fecha original de Agua. Siguiente tarea unificar los textos de los recordatorios y comprobar que al reprogramar desaparecen las dos opciones en ambas pantallas. Pendiente Android físico. Sin APK.

### Reprogramación de Agua · base a943df0
CI previa 51988851817 aprobada. Inicio y Aprender comparten los textos. Nueva prueba de reprogramación tras un acierto de dos. Pendiente CI y Android físico. Sin APK.

CI 51998428380 interrumpida por descargas de Maven. e7684e3 amplía el espejo al SDK de Robolectric durante el reintento, sin evidencia de activación en la nueva ejecución. CI 51998996616 aprobada con 578 JUnit sin fallos, errores ni omisiones. Robolectric verificó que 1/2 desplaza ambas escenas a mañana en Inicio y Aprender. Pasaron 25 Node y 11 escenas reproducibles. QA de juegos 51998996683 aprobada sin APK. Siguiente tarea comprobar el retorno desde los juegos a la práctica y la conservación del intento. Pendiente Android físico.

### Memoria tras comprensión lectora · base 55baf29
CI previa 51998996616 y QA 51998996683 aprobadas. Descanso voluntario desde una lección completada o nivel 2, con estado por intento. Pendiente verificar pausa, repaso y restauración en CI. Sin APK.

CI 52000823943 aprobada en 76c2def. Pasaron 579 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Robolectric confirmó que Memoria conserva la ficha tras pausar, consultar la idea principal y restaurar la interfaz con un único registro de evaluación. Siguiente tarea verificar que el reintento adaptativo de lectura comienza con tablero nuevo y conserva ambos resultados en el historial. Pendiente Android físico. Sin APK.

### Reintento de lectura y Memoria · base 4a892fd
CI anterior 52000823943 aprobada. Aviso de reinicio de partida con nota guardada y prueba ampliada con Room, dos intentos y doce fichas. Pendiente CI y Android físico. Sin APK.

CI 52002033583 agotó el tiempo esperando el segundo resultado. Con ritmo breve explícito en la prueba, CI 52002931415 aprobada en 596022b con 579 JUnit sin fallos, errores ni omisiones. Pasaron 25 Node y 11 escenas reproducibles. Robolectric confirmó las 12 fichas disponibles y ambos registros con sus aciertos y orden al reabrir Room. Siguiente tarea cubrir el reintento de lectura con el ritmo automático y el reto abierto de transferencia. Pendiente Android físico. Sin APK.

### Transferencia de lectura · base fdcc9c7
CI previa 52002931415 aprobada. Nueva guía para distinguir inferencia y suposición. Pruebas de reintento automático y breve con historial Room y Memoria. Pendiente CI y Android físico. Sin APK.

CI 52004429840 aprobada en e825699 con 580 JUnit sin fallos, errores ni omisiones. Pasaron 25 Node y 11 escenas reproducibles. Robolectric verificó la espera hasta el reto abierto, 3/3 automático y 2/2 breve, ambos intentos por recorrido en Room y las 12 fichas disponibles al repetir. Siguiente tarea mejorar la retroalimentación de lectura para respuestas que explican solo una de las dos ideas. Pendiente Android físico. Sin APK.

### Pistas de lectura · base ede7994
CI previa 52004429840 aprobada. Retroalimentación por concepto ausente en evaluación y recuperación, sin cambiar la nota. Pendiente CI y Android físico. Sin APK.

CI 52005569090 aprobada en f35fe50. Pasaron 581 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Prueba de dominio para ambas pistas por palabras clave y exclusión de respuestas completas, sin conceptos o con correo o teléfono detectado. Siguiente tarea verificar en Compose la corrección guiada del borrador sin alterar la nota guardada. Pendiente Android físico. Sin APK.

### Corrección guiada de lectura · base 669e329
CI previa 52005569090 aprobada. La narración usa la pista visible del catálogo en vez de adelantar el ejemplo completo. Prueba Compose con dos notas en Room pendiente de CI. Sin APK.

CI 52006740016 aprobada en fa692b4. Pasaron 582 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Compose con Robolectric verificó las dos pistas, los controles de narración y los identificadores y notas intactos en Room. Siguiente tarea comprobar mediante un narrador de prueba el texto enviado a voz y excluir borradores privados. Pendiente audio en Android físico. Sin APK.

### Privacidad del borrador · base dfde37d
CI anterior 52006740016 aprobada. Aviso de privacidad junto al borrador y narrador de prueba para registrar ambas pistas, ejemplo y consigna tras detectar un correo. Pendiente CI y audio físico. Sin APK.

CI 52007917253 aprobada en e49d799. Pasaron 583 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. El narrador simulado recibió solo dos pistas, ejemplo y consigna, sin borrador ni correo. Siguiente tarea comprobar que la transcripción alternativa sin motor de voz también excluye el borrador y descarta la pista anterior al editar. Pendiente audio en Android físico. Sin APK.

### Transcripción de lectura · base 6b99d9d
CI anterior 52007917253 aprobada. Etiqueta contextual para consigna, pista y ejemplo sin voz. Prueba con borradores privados y correo pendiente de CI. Sin APK.

CI 52009082996 aprobada en f5e8a73. Pasaron 584 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Robolectric con voz simulada no disponible verificó transcripciones exactas de consigna, ambas pistas y ejemplo, sin borrador ni correo y sin reproducción. Siguiente tarea extender pistas por concepto al reto abierto de presupuesto y probar ingresos y gastos por separado. Pendiente audio en Android físico. Sin APK.

### Pistas financieras · base fa80fa4
CI previa 52009082996 aprobada. Presupuesto y ahorro ofrecen una pista por vez según el primer concepto pendiente. Se conserva el criterio de nota. Pendiente CI y Android físico. Sin APK.

CI 52010192693 aprobada en 76b8ab0. Pasaron 586 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Se verificaron siete pistas por palabras clave y el paso de gastos a saldo con narrador simulado sin importes del borrador. Siguiente tarea integrar pistas de resolución de problemas para identificar el objetivo, comparar opciones y verificar resultados. Pendiente audio en Android físico. Sin APK.

### Decisiones cotidianas · base f606a8c
CI previa 52010192693 aprobada. Seis pistas de resolución de problemas y ciudadanía, con nuevas variantes de vocabulario. Pruebas de conceptos omitidos, datos privados y transcripción pendientes de CI. Sin APK.

CI 52011445463 aprobada en 3452544. Pasaron 588 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Pruebas de seis conceptos omitidos y exclusión de correos. Robolectric verificó que la pista visible y la transcripción cambian al añadir opciones al objetivo. Siguiente tarea mejorar el tratamiento de respuestas contradictorias en ciudadanía para evitar dar por válida una propuesta de ignorar derechos. Pendiente Android físico. Sin APK.

### Contradicciones de ciudadanía · base 1bf7b85
CI previa 52011445463 aprobada. Reglas locales para negativa a escuchar y propuestas de ignorar derechos. Pistas prioritarias, pruebas de negación y narración simulada pendientes de CI. Sin APK.

CI 52012631292 aprobada en 0c07325. Pasaron 590 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Se comprobaron negaciones, contradicciones mixtas, exclusión de correo y narración simulada tras corregir. Cobertura limitada a expresiones explícitas. Siguiente tarea revisar el reto de seguridad digital para orientar la verificación por canales oficiales sin solicitar ni narrar códigos. Pendiente Android físico. Sin APK.

### Seguridad digital · base ce21c4b
CI previa 52012631292 aprobada. Pistas de protección del código y verificación independiente. Pruebas de enlaces, negaciones y narración sin dígitos pendientes de CI. Sin APK.

CI 52014790624 aprobada en 42e46c4. Pasaron 592 JUnit sin fallos, errores ni omisiones, 25 Node y 11 escenas reproducibles. Se verificaron expresiones explícitas de divulgación y enlaces, negación y dígitos Unicode. El narrador simulado recibió la pista y la consigna sin el código. Siguiente tarea añadir pistas de transferencia en matemáticas para separar cálculo de descuento y precio final. Pendiente Android físico. Sin APK.

### Mochi Evaluador · base 303326f
CI previa 52014790624 aprobada. Pistas para porcentaje, ahorro y pago con pruebas de rúbrica y recuperación narrada. Pendiente CI y Android físico. Sin APK.

CI 52016103572 aprobada en 4e48010. Pasaron 593 pruebas JUnit sin fallos, errores ni omisiones. Se comprobó el botón de narración en Robolectric. En la nube pasaron 25 pruebas Node y se reprodujeron 11 escenas. Siguiente tarea detectar respuestas con ahorro y pago invertidos aunque contengan los tres números. Pendiente Android físico. Sin APK.

### Descuento · base 659b9d5 · CI previa 52016103572 aprobada
VerifiedPracticeCatalog.kt y VerifiedPracticeCatalogTest.kt incorporan detección de importes invertidos y pistas por fracción. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI y Android físico. Sin APK.

CI 52017193060 aprobada en 8e4f9e8 con 594 JUnit sin fallos, errores ni omisiones. En la nube pasaron 25 Node y se reprodujeron 11 escenas. La detección cubre expresiones explícitas. Siguiente tarea añadir pistas para ecuaciones que distingan la operación en ambos lados de la conservación de la igualdad. Pendiente Android físico. Sin APK.

### Ecuaciones · base b5e7941 · CI previa 52017193060 aprobada
VerifiedPracticeCatalog.kt distingue ambos miembros, operación común y conservación de la igualdad. VerifiedPracticeCatalogTest.kt y KaleTopicPracticeUiTest.kt comprueban pistas y negaciones. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI y Android físico. Sin APK.

CI 52018353765 aprobada en 7a728c3 con 595 JUnit sin fallos, errores ni omisiones. Robolectric comprobó la pista dentro de KALE. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea reconocer ejemplos concretos como «resto tres a ambos lados y mantengo la igualdad» sin exigir fórmulas verbales. Pendiente Android físico. Sin APK.

### Operaciones concretas · base 40c4e5d · CI previa 52018353765 aprobada
VerifiedPracticeCatalog.kt reconoce ejemplos de las cuatro operaciones y comparte criterios entre pistas y evaluación. VerifiedPracticeCatalogTest.kt y VerifiedMathPracticeUiTest.kt cubren respuestas y calificación. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI y Android físico. Sin APK.

CI 52019520584 aprobada en 7d225c0 con 596 JUnit sin fallos, errores ni omisiones. Robolectric confirmó 3 de 3 con la explicación de resta. Pasaron 25 Node y se reprodujeron 11 escenas. Reconocimiento por patrones limitados. Siguiente tarea priorizar la integración de los cinco videojuegos con el progreso educativo y la tienda según el estado registrado. Pendiente Android físico. Sin APK.

### Sala de juegos · base 4610e22 · CI previa 52019520584 aprobada
PetWorldScreen.kt enlaza el objetivo de tienda con lecciones y saldo de la sala compartida. ShopGoalUiTest.kt cubre cambio de perfil, saldo y categoría. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52020577669 aprobada en 1606487 con 597 JUnit sin fallos, errores ni omisiones. Robolectric verificó el componente, saldo, aislamiento y envío de categoría. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea probar el recorrido completo sala → tienda → sala y la conservación de la partida. Pendiente Android físico. Sin APK.

### Regreso a la sala · base b8bb4bc · CI previa 52020577669 aprobada
PetWorldScreen.kt incorpora regreso desde el objetivo con botón y Atrás. ShopGoalUiTest.kt conecta memoria, objetivo, tienda y retorno en un montaje de componentes con recreación. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52021709064 aprobada en 47dff83 con 598 JUnit sin fallos, errores ni omisiones. Robolectric verificó el retorno por botón y la ficha de memoria tras recreación en componentes. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea comprobar Atrás desde PetWorldScreen completo y continuidad en los demás juegos. Pendiente Android físico. Sin APK.

### Atrás en Mundo de Mochi · base b223e5b · CI previa 52021709064 aprobada
PetWorldScreen.kt unifica el regreso del sistema, cabecera y tienda fuera de la lista. ShopGoalUiTest.kt ejercita la pantalla completa. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52022827672 con un fallo entre 599 pruebas en el auxiliar de pulsación. ShopGoalUiTest.kt pulsa la cabecera fija sin solicitar desplazamiento. Pendiente revalidar.

CI 52023539052 aprobada en 28d08ce con 599 JUnit sin fallos, errores ni omisiones. Robolectric verificó en PetWorldScreen el retorno por Android y cabecera, la ficha de memoria y la salida posterior. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea verificar continuidad de Colores, Lógica, Patrones y Expedición al visitar la tienda. Pendiente Android físico. Sin APK.

### Continuidad de cuatro juegos · base 64791e8 · CI previa 52023539052 aprobada
MochiArcadeSection.kt comparte el criterio de reanudación entre contador y botones. ShopGoalUiTest.kt prueba cuatro partidas simultáneas pasando por la tienda en PetWorldScreen. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52025175925 aprobada en 3bb2b01 con 600 JUnit sin fallos, errores ni omisiones. Robolectric confirmó cuatro partidas al regresar de tienda, vidas en Expedición, selección en Patrones, avance en Lógica y deshacer en Colores. Memoria cubierta en CI 52023539052. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea comprobar que una compra desde la sala actualice inventario, saldo y objetivo sin perder partidas. Pendiente Android físico. Sin APK.

### Compra desde la sala · base d3bab1c · CI previa 52025175925 aprobada
PetWorldScreen.kt muestra el gasto del objetivo con inventario y movimiento del perfil. ShopGoalUiTest.kt usa OfflineWallet con recarga JSON en memoria. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52033998359 aprobada en 347e621 con 601 JUnit sin fallos, errores ni omisiones. Robolectric y OfflineWallet recargada en memoria confirmaron un cargo, una lámpara, saldo de 7 Koins, objetivo cumplido y ficha conservada. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea verificar persistencia de la compra mediante buyOffline y reapertura de Room. Pendiente Android físico. Sin APK.

### Compra persistente · base ba12dec · CI previa 52033998359 aprobada
OfflineWallet.kt reutiliza la validación de tienda. KianiRoomSyncTest.kt verifica recompensas, compra, reapertura, rechazo de duplicado con saldo suficiente y segunda reapertura. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52035036750 aprobada en 6401c0a con 602 JUnit sin fallos, errores ni omisiones. Room sobre archivo en Robolectric conservó saldo, lámpara y recibo tras dos reaperturas y rechazó la segunda compra. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea verificar compra y consumo de artículos apilables tras reinicio con aislamiento de perfiles. Pendiente Android físico. Sin APK.

### Despensa · base 963028e · CI previa 52035036750 aprobada
PetWorldScreen.kt filtra inventario por perfil y mascota. ShopGoalUiTest.kt prueba despensa mixta y KianiRoomSyncTest.kt dos compras y dos consumos con reaperturas. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52036138367 aprobada en 95f1ad8 con 604 JUnit sin fallos, errores ni omisiones. Robolectric confirmó despensa aislada y Room conservó dos cargos, saldo e inventario de 2 a 1 y 0 tras tres reaperturas. Rechazó perfil ajeno, acción incompatible y consumo sin existencias. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea verificar que las lecciones de otros perfiles no desbloqueen juegos ni alteren el contador. Pendiente Android físico. Sin APK.

### Lecciones por perfil · base 8ac15fa · CI previa 52036138367 aprobada
PetWorldScreen.kt filtra temas por perfil y mascota antes de deduplicar por identificador. ShopGoalUiTest.kt prueba contador, desbloqueo y selección de práctica. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52037192704 aprobada en 12eee62 con 605 JUnit sin fallos, errores ni omisiones. Robolectric confirmó una sola lección propia con datos mezclados, lanzamiento del tema correcto y desbloqueo de Colores al sumar otra propia. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea comprobar cómo distingue el repositorio los intentos fallidos de las lecciones completadas al alimentar los juegos. Pendiente Android físico. Sin APK.

### Lecciones aprobadas · base b412f38 · CI previa 52037192704 aprobada
KianiEducationRepository.kt cuenta cada tema con aprobación registrada una sola vez. KianiRoomSyncTest.kt prueba fallos, repetición, repaso y Koins. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52038275680 aprobada en d6f50b9 con 606 JUnit sin fallos, errores ni omisiones. Room en Robolectric confirmó cero lecciones y Koins tras dos fallos, una aprobación conservada al repasar sin duplicar recompensa y dos al aprobar el segundo tema. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea comprobar cómo se reflejan las prácticas verificadas de KALE en el progreso educativo sin duplicar temas. Pendiente Android físico. Sin APK.

### KALE y progreso · base 37d3556 · CI previa 52038275680 aprobada
KianiEducationRepository.kt aplica aprobaciones verificadas del nivel activo a temas habilitados por título y asignatura. KianiDatabaseTest.kt prueba cambio de nivel, reintento y aprobación local. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52039324847 aprobada en 2fd7905 con 607 JUnit sin fallos, errores ni omisiones. Verificados reintento, cambio de nivel y conteo único en ecuaciones. Pasaron 25 Node y 11 escenas. KaleVerifiedPractice.kt y KaleVerifiedPracticeTest.kt incorporan el título exacto de la escena de agua con control de asignatura. Pendiente CI.

CI 52040128309 aprobada en 658c20a con 607 JUnit sin fallos, errores ni omisiones. La ficha water_cycle se vincula en Ciencias naturales y se rechaza en Derecho. Siguiente tarea comprobar actualización inmediata del contador de Mochi tras guardar evidencia KALE desde la interfaz privada. Pendiente Android físico. Sin APK.

### Actualización en sala abierta · base 9badef7 · CI previa 52040128309 aprobada
MochiArcadeSection.kt informa los cambios del contador a servicios de accesibilidad. RegistrationUiTest.kt conecta Room, LocalMentiViewModel y PetWorldScreen con evidencias de ecuaciones y agua. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52041348373 aprobada en c28beb5 con 608 JUnit sin fallos, errores ni omisiones. Robolectric confirmó contador 0 → 1 → 1 → 2 y desbloqueo de Colores sin reiniciar ni acreditar Koins al guardar desde el modelo privado. Pasaron 25 Node y se reprodujeron 11 escenas. Siguiente tarea verificar que guardar desde la pantalla de práctica produce el mismo resultado al navegar a Mochi. Pendientes TalkBack y Android físico. Sin APK.

### Práctica a sala · base bc47f84 · CI previa 52041348373 aprobada
VerifiedMathPractice.kt comunica el guardado a accesibilidad. RegistrationUiTest.kt conecta dos pantallas con navegación de prueba, modelo privado y Room. Agua precargada, ecuaciones por interfaz. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Pendiente CI. Sin APK.

CI 52042491871 en 69bc850 aprobada al repetir solo unit-tests con 609 JUnit sin fallos, errores ni omisiones. Primer intento con IllegalArgumentException en KaleTopicPracticeUiTest.kt línea 182 al cambiar de grado, sin causa confirmada. Pasaron 25 Node y 11 escenas. Robolectric verificó respuestas en pantalla, guardado en Room y Colores disponible con dos lecciones y cero Koins mediante navegación de prueba. Siguiente tarea aislar el fallo intermitente de la biblioteca al cambiar de grado. Pendientes navegación real, TalkBack y Android físico. Sin APK.

### Cambio de grado · base 2018318 · CI previa 52042491871 aprobada al segundo intento
LearnScreen.kt delimita toda la sesión de aprendizaje por perfil y grado. KaleTopicPracticeUiTest.kt alterna tres veces entre grados antes de completar fracciones y restaurar el simulacro. Actualizados DEVELOPMENT_LOG.md y KIANI-MASTER-AUTOMATION-PROGRESS.md. Causa original sin confirmar. Pendiente CI. Sin APK.

CI 52044644607 aprobada en 143e952 con 609 JUnit sin fallos, errores ni omisiones. Robolectric completó 10 → 11 → 10 → 11, fracciones y restauración del simulacro. No se reprodujo el fallo previo. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea verificar cambio de perfil con biblioteca abierta y borrador de práctica sin exponer respuestas anteriores. Pendientes TalkBack y Android físico. Sin APK.

### Privacidad de práctica · base f663166
CI previa 52044644607 aprobada. VerifiedMathPractice.kt limita la restauración a números y opciones del ejercicio. KaleTopicPracticeUiTest.kt cubre texto pegado, número negativo y cambio de perfil en biblioteca y práctica. Pendiente validar en CI y Android físico. Sin APK.

CI 52045776882 tuvo un fallo entre 610 pruebas. KaleTopicPracticeUiTest.kt ahora completa la lección y abre la práctica desde Mochi antes de escribir. Pendiente nueva CI.

CI 52046551951 aprobada en 9bfa60b con 610 JUnit sin fallos, errores ni omisiones. Robolectric descartó texto pegado, conservó -4 al recrear y aisló biblioteca y práctica entre perfiles. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea revisar la persistencia del campo numérico del simulacro ante texto pegado. Pendientes TalkBack y Android físico. Sin APK.

### Límites de borradores · base a6e5d79
CI anterior 52046551951 aprobada. VerifiedPracticeCatalog, PracticeMockExam y VerifiedMathPractice comparten el filtro existente del simulacro. PracticeMockExamTest y KaleTopicPracticeUiTest cubren decimales, exceso de cifras y texto durante el reintento. Pendiente CI y prueba física. Sin APK.

CI 52047670967 aprobada en 7292873 con 611 JUnit sin fallos, errores ni omisiones. Robolectric conservó el reintento tras descartar texto y eliminó ocho cifras al recrear la práctica. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea mejorar la explicación de formatos numéricos inválidos en Mochi Evaluador y simulacros, incluyendo coma decimal. Pendientes TalkBack y Android físico. Sin APK.

### Corrección numérica · base 6102719
CI anterior 52047670967 aprobada. VerifiedMathPractice y TopicMockExam comparten avisos accesibles según el formato. KaleTopicPracticeUiTest corrige 4, y 4,000 con coma decimal en la misma pregunta. Pendiente CI y TalkBack físico. Sin APK.

CI 52048780071 aprobada en b27e81d con 611 JUnit sin fallos, errores ni omisiones. Robolectric confirmó la corrección de decimales en la misma pregunta. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea verificar la entrada de negativos en simulacros de ecuaciones con teclados sin signo menos. Pendientes TalkBack y Android físico. Sin APK.

### Ecuaciones con teclado decimal · base 5de14a3
CI previa 52048780071 aprobada. TopicMockExam y VerifiedMathPractice comparten el botón de signo sin recortar cifras. KaleTopicPracticeUiTest alterna el signo y recrea ambas pantallas. Pendiente CI y Android físico. Sin APK.

CI 52049820532 aprobada en d7f2e98 con 611 JUnit sin fallos, errores ni omisiones. Robolectric alternó el signo y restauró -3 en simulacro y -4 en práctica. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea integrar el repaso de errores del simulacro con la recomendación de KALE en inicio, comprobando primero la cobertura existente. Pendientes TalkBack y Android físico. Sin APK.

### Repaso opcional en Inicio · base 5cc4918
CI previa 52049820532 aprobada. TopicMockExam y LearnScreen permiten guardar solo curso y método por perfil y grado. HomeScreen y MainActivity abren la práctica evaluada aparte y permiten quitar el recordatorio. KaleTopicPracticeUiTest cubre el recorrido y la restauración. Pendiente CI. Sin APK.

CI 52050909767 aprobada en 81c0af1 con 612 JUnit sin fallos, errores ni omisiones. Robolectric abrió Práctica de recuperación desde Inicio, recreó la pantalla, cambió de perfil y eliminó el recordatorio. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar sustitución de un repaso guardado por otro tema y aislamiento al cambiar de grado. Pendientes Android físico y TalkBack. Sin APK.

### Sustitución del repaso · base e723a84
CI previa 52050909767 aprobada. HomeScreen observa el recordatorio y reinicia la práctica al cambiar de tema, perfil o grado. KaleTopicPracticeUiTest cubre 10 → 11 → 10, sustitución en preferencias y eliminación. Pendiente CI y Android físico. Sin APK.

CI 52051855341 aprobada en b185bb2 con 612 JUnit sin fallos, errores ni omisiones. Robolectric verificó cambio de grado, sustitución directa en preferencias de ecuaciones por porcentajes, campo vacío y eliminación. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea indicar desde el simulacro qué tema se sustituirá al guardar otro repaso y probar el cambio desde la interfaz. Pendientes Android físico y TalkBack. Sin APK.

### Sustitución explícita en simulacro · base 681034c
CI previa 52051855341 aprobada. HomeScreen, LearnScreen y TopicMockExam comparten la lectura del repaso. El botón identifica ambos temas o el cambio de método. KaleTopicPracticeUiTest comprueba el valor antes y después de pulsar y al recrear la pantalla. Pendiente CI. Sin APK.

CI 52052936406 aprobada en d6694fa con 612 JUnit sin fallos, errores ni omisiones. Robolectric confirmó que Porcentajes siguió guardado hasta pulsar el botón, se sustituyó por Ecuaciones y la confirmación sobrevivió a la recreación. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar si el repaso iniciado desde Inicio registra evidencia KALE una sola vez ante reconexión y restauración. Pendientes Android físico y TalkBack. Sin APK.

### Recuperación de evidencia desde Inicio · base dea65e0
CI previa 52052936406 aprobada. VerifiedMathPractice coordina los reintentos en un solo efecto. KaleTopicPracticeUiTest simula desconexión, pérdida de confirmación y dos restauraciones con almacenamiento de prueba. Pendiente CI. Sin APK.

CI 52053898040 tuvo 1 fallo de 613 por espera agotada en KaleVerifiedEvidenceUiTest:235. Pasó la prueba nueva de Inicio. VerifiedMathPractice recupera el reintento inmediato y protege el guardado concurrente con Mutex por intento. Pendiente repetir CI.

CI 52054747665 aprobada en 13172f4 con 613 JUnit sin fallos, errores ni omisiones. Robolectric con almacenamiento simulado confirmó tres solicitudes idénticas para un solo intento y ninguna nueva tras restaurar el éxito. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar la deduplicación del intento con el repositorio local real y la base de pruebas, revisando cobertura previa. Pendientes Android físico y TalkBack. Sin APK.

### Reintentos desde Inicio con Room · base c689078
CI anterior 52054747665 aprobada. KaleTopicPracticeUiTest usa KianiEducationRepository y una base Room en memoria en lugar del conjunto simulado. Se simulan la desconexión y la pérdida de confirmación. Pendiente CI. Sin APK.

CI 52055948201 aprobada en 7f8a762 con 613 JUnit sin fallos, errores ni omisiones. Robolectric y Room en memoria confirmaron cero filas tras desconexión simulada, una tras perder la confirmación y una idéntica tras dos restauraciones, sin Koins. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar el recorrido desde el resultado guardado en Room hasta la recomendación visible en Progreso. Pendientes Android físico y TalkBack. Sin APK.

### Evidencia de Room en Progreso · base 9384494
CI previa 52055948201 aprobada. ProgressScreen marca el encabezado de prácticas para accesibilidad. KaleTopicPracticeUiTest pasa las filas recuperadas tras reintentar a Progreso y comprueba puntaje, actividad, método, intento único y destino del botón. Pendiente CI. Sin APK.

CI 52056992779 aprobada en 4eaa270 con 613 JUnit sin fallos, errores ni omisiones. Robolectric mostró en Progreso la fila de Room en memoria tras reintentar, una sola vez, con método, actividad y solicitud de Ecuaciones. La prueba entrega los datos a la pantalla y captura el destino. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea verificar la navegación real desde Progreso a la práctica recomendada y su actualización al completarla. Pendientes Android físico y TalkBack. Sin APK.

### Cambio de recomendación en Progreso · base 7cff98f
CI previa 52056992779 aprobada. ProgressScreen explica el paso al siguiente tema al recuperar el último. IntegratedProfileTest navega desde Progreso, responde ecuaciones y vuelve a abrir la base para comprobar la siguiente práctica. Pendiente CI. Sin APK.

CI 52058065243 aprobada en a4d1436 con 614 JUnit sin fallos, errores ni omisiones. Robolectric y Room verificaron navegación desde Progreso, Ecuaciones de 1/3 a 2/2, historial de dos intentos y apertura de Ciclo del agua tras reabrir la base. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar que completar el segundo tema elimina la recomendación pendiente sin borrar repasos programados. Pendientes Android físico y TalkBack. Sin APK.

### Repasos tras completar dos temas · base 64bf284
CI previa 52058065243 aprobada. ProgressScreen cuenta los repasos futuros de prácticas completadas. IntegratedProfileTest completa Ciclo del agua y comprueba ambas fechas tras reabrir Room. Pendiente CI. Sin APK.

CI 52069120475 aprobada en 0891f15 con 614 JUnit sin fallos, errores ni omisiones. Robolectric confirmó que al resolver Ciclo del agua desaparece la recomendación y persisten ambos repasos con sus fechas tras reabrir Room. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar el paso de repaso futuro a vencido y su apertura desde Progreso. Pendientes Android físico y TalkBack. Sin APK.

### Repasos disponibles y futuros · base a4c6d6b
CI previa 52069120475 aprobada. ProgressScreen separa ambos recuentos. IntegratedProfileTest simula el vencimiento de Ciclo del agua en preferencias, abre la lectura y verifica ambas fechas. Pendiente CI. Sin APK.

CI 52070088436 aprobada en 17c33b6 con 614 JUnit sin fallos, errores ni omisiones. Robolectric confirmó un repaso disponible y otro futuro, apertura de Ciclo del agua desde Progreso y conservación de ambas fechas al volver de la lectura. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea verificar la actualización del calendario al terminar el repaso vencido y la recomendación ante un error nuevo. Pendientes Android físico y TalkBack. Sin APK.

### Error en repaso vencido · base 7715a8f
CI previa 52070088436 aprobada. ProgressScreen distingue práctica inmediata y repaso de mañana. IntegratedProfileTest verifica el tercer intento de agua y el calendario de ecuaciones. Pendiente CI. Sin APK.

CI 52071159660 falló en IntegratedProfileTest:744 al consultar el título antes de esperar el botón de inicio. Se invierte el orden manteniendo ambas comprobaciones. Pendiente repetir CI.

CI 52071841612 aprobada en 68bc352 tras reintentar la resolución del plugin Compose. 614 JUnit sin fallos, errores ni omisiones. Robolectric confirmó que 1/2 en agua reactiva el refuerzo, programa mañana y conserva la fecha de ecuaciones. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea comprobar el efecto del refuerzo anticipado en el calendario y el historial tras reiniciar. Pendientes Android físico y TalkBack. Sin APK.

### Refuerzo anticipado · base 78d90ba
CI previa 52071841612 aprobada. ProgressScreen aconseja practicar sin apuntes si el próximo repaso es mañana tras recuperar un tema. IntegratedProfileTest completa el cuarto intento de agua y reabre Room para comprobar historial y fechas. Pendiente CI. Sin APK.

CI 52073199471 aprobada en bb48f0f con 614 JUnit sin fallos, errores ni omisiones. Robolectric confirmó 4 intentos de agua, mejora de 1/2 a 2/2 y ambas fechas intactas tras reabrir Room. Pasaron 25 Node y 11 escenas reproducibles. Siguiente tarea retomar el plan rector y priorizar una brecha de integración de multimedia KALE con OpenMAIC tras revisar la cobertura específica. Pendientes Android físico y TalkBack. Sin APK.

### Presupuesto interactivo · base be165c0
CI previa 52073199471 aprobada. OfflineLessonReader añade dos barras y saldos accesibles al ejemplo OpenMAIC de presupuesto. OpenMaicBudgetUiTest verifica cambio, restauración y vuelta al reparto inicial. Pasaron 25 Node y compile.mjs --check. Pendiente CI Android. Sin APK.

CI 52074356428 aprobada en 839be2f con 615 JUnit sin fallos, errores ni omisiones. Robolectric verificó el reparto 70/150, la restauración de 120/100 y el regreso a 70/150. 11 escenas reproducibles. tools/kale-openmaic/README.md recoge la prueba pendiente en Android físico con TalkBack. Siguiente tarea vincular los importes del gráfico al JSON revisado para evitar divergencias al editar la narración. Sin APK.

### Presupuesto sincronizado · base d22d803
Tras CI 52074356428, finance.mjs y compile.mjs generan constantes de OpenMaicVerifiedBudget desde el ejemplo narrado. OfflineLessonReader calcula saldos y proporciones con ellas. README actualizado. Pasaron 27 pruebas Node, incluidas las mutaciones de finance.test.mjs, y 11 escenas reproducibles. Pendiente CI Android. Sin APK.

CI 52075326934 aprobada en 0439e42 con 615 JUnit sin fallos, errores ni omisiones. CI anterior 52075039766 también aprobada. Comprobación local adicional del saldo disponible antes del ajuste de 50 rechazó 49 y aceptó 50 y 51. Siguiente tarea integrar una visualización semanal de Ahorro desde savings.scene.json y comprobar su última aportación parcial. Pendiente TalkBack en dispositivo. Sin APK.

### Ahorro semanal · base 431cb23
CI previa 52075326934 aprobada. finance.mjs y compile.mjs generan los saldos de OpenMaicVerifiedSavings desde la narración. OfflineLessonReader permite avanzar hasta la meta y reiniciar. Pasaron 29 pruebas Node con finance.test.mjs y 11 escenas reproducibles. Pendiente CI de OpenMaicBudgetUiTest. Sin APK.

CI 52076341580 aprobada en d1bd840 con 616 JUnit sin fallos, errores ni omisiones. Robolectric verificó restauración en semana 4, aporte final de 10 y reinicio a 70. Comprobación local adicional del compilador con los 30 aportes finales posibles de 1 a 30 aprobada. Siguiente tarea integrar narración dinámica de los saldos de ahorro y presupuesto con NarrationControl. Pendientes Android físico y TalkBack. Sin APK.

### Narración de saldos · base 5ca5eeb
CI previa 52076341580 aprobada. OfflineLessonReader comparte la velocidad con los controles de reparto y ahorro. NarrationFallbackUiTest comprueba el texto y cierre de sesiones al cambiar importes con reproductor simulado. Pasaron 29 Node y 11 escenas reproducibles. Pendiente CI Android. Sin APK.

CI 52077364345 con 3 fallos de VerifiedMathPracticeUiTest por etiquetas ambiguas. NarrationControl separa los identificadores de saldo y clase. NarrationFallbackUiTest comprueba también la velocidad visible. Pendiente nueva CI.

CI 52078040323 aprobada en 2692de2 con 617 JUnit sin fallos, errores ni omisiones. Robolectric verificó textos, velocidad y cierre de sesiones simuladas. Siguiente tarea probar transcripciones de saldos sin voz disponible. docs/PRUEBA-AUDIO-FINANZAS.md recoge pruebas pendientes en dispositivo y TalkBack. Sin APK.

### Lectura directa de saldos · base 9fe930a
CI anterior 52078040323 aprobada. OfflineLessonReader habilita transcripciones de ahorro y reparto en NarrationControl sin exigir intento de voz tras cada cambio. NarrationFallbackUiTest cubre ambos estados del reproductor simulado. Pendiente CI. Sin APK.

CI 52079489773 aprobada en 0905570 con 619 JUnit sin fallos, errores ni omisiones. Robolectric verificó lectura de saldos actualizados sin reproducción con y sin aviso de voz no disponible. Pasaron 29 Node y 11 escenas reproducibles. Actualizada docs/PRUEBA-AUDIO-FINANZAS.md. Pendientes dispositivo y TalkBack. Siguiente tarea integrar representación visual de fracciones con el ejemplo revisado de OpenMAIC tras confirmar cobertura. Sin APK.

### Fracciones visuales · base 53b5c37
CI previa 52079489773 aprobada. OfflineLessonReader integra ArepaExample con cortes reversibles, narración y lectura. OpenMaicFractionLessonUiTest comprueba cambio, restauración y texto. compile.test.mjs fija el ejemplo revisado. Pasaron 30 Node y 11 escenas reproducibles. Pendiente CI. Sin APK.

CI 52080547630 aprobada en e20d727 con 620 JUnit sin fallos, errores ni omisiones. Robolectric verificó el cambio de 1/2 a 2/4, restauración, transcripción y regreso. docs/PRUEBA-FRACCIONES.md recoge verificaciones pendientes de geometría, contraste y audio en dispositivo con TalkBack. Siguiente tarea comprobar la cobertura de ecuaciones y representar visualmente las operaciones en ambos miembros del ejemplo OpenMAIC. Sin APK.

### Ecuación de entradas · base 2260b07
CI previa 52080547630 aprobada. equations.mjs y compile.mjs validan el ejemplo y generan importes en OpenMaicVerifiedEquations. OfflineLessonReader muestra operaciones, resultado, narración y comprobación. Pasaron 31 Node con equations.test.mjs y 11 escenas reproducibles. Pendiente CI de TicketEquationUiTest. Sin APK.

CI 52081689609 aprobada en 349a993 con 621 JUnit sin fallos, errores ni omisiones. Robolectric verificó resta, restauración, división, lectura, sustitución y reinicio. ticketConstants aceptó 100 variantes locales válidas con precios de 1 a 100. Siguiente tarea revisar integración de la escena del ciclo del agua con los recursos visuales existentes para evitar duplicación. Pendientes Android físico y TalkBack. Sin APK.

### Ciclo del agua · base 9ee8f05
CI previa 52081689609 aprobada. OfflineLessonReader enlaza el charco de OpenMAIC con el lago de WaterJourneyComic y reutiliza WaterJourneyArt sin activar el diagnóstico. WaterCycleExampleUiTest recorre las tres viñetas, restaura la segunda y comprueba descripciones y transcripciones. Pendiente CI. Sin APK.

CI 52082734500 aprobada en 0acae3f con 622 JUnit sin fallos, errores ni omisiones. Robolectric verificó las tres descripciones y transcripciones, restauración en condensación y reinicio. Pasaron 31 Node y 11 escenas reproducibles. Siguiente tarea representar el flujo de energía planta, oruga y ave de ecosystem.scene.json revisando la reutilización de VisualStudyPresentation. Pendientes Android físico y TalkBack. Sin APK.

### Cadena alimentaria · base 51c0a47
CI previa 52082734500 aprobada. OfflineLessonReader integra GardenChain con VisualStudyPresentation, narración y transcripción por organismo. compile.test.mjs comprueba el pasaje del jardín. Pasaron 32 Node y 11 escenas reproducibles. Pendiente CI de GardenChainUiTest. Sin APK.

CI 52083863287 aprobada en dabcf45 con 623 JUnit sin fallos, errores ni omisiones. Robolectric verificó transcripciones por organismo, ambas transferencias de la oruga y restauración de su selección. Siguiente tarea vincular evidencias del pasaje de main-idea.scene.json con su idea principal en el lector. Pendientes Android físico y TalkBack. Sin APK.

### Evidencias de lectura · base 99a584e
CI previa 52083863287 aprobada. OfflineLessonReader integra ReadingEvidence con selección múltiple, pistas y explicación narrada. compile.test.mjs coteja las acciones con el pasaje. Pasaron 33 Node y 11 escenas reproducibles. Pendiente CI de ReadingEvidenceUiTest. Sin APK.

CI 52084876948 aprobada en b165777 con 624 JUnit sin fallos, errores ni omisiones. Robolectric verificó suposición, pista, restauración, explicación, lectura y reinicio. Siguiente tarea integrar decisiones de participación ciudadana en el ejemplo de horarios de biblioteca de citizenship.scene.json. Pendientes Android físico y TalkBack. Sin APK.

### Decisiones guiadas · base 6e7ca82
CI previa 52084876948 aprobada. OfflineLessonReader integra DecisionPractice en ciudadanía y seguridad digital con cinco decisiones, corrección, narración y lectura. Pasaron 34 Node con compile.test.mjs y 11 escenas reproducibles. Pendiente CI de DecisionPracticeUiTest. Sin APK.

CI 52086114363 aprobada en d5f2216 con 626 JUnit sin fallos, errores ni omisiones. Robolectric verificó ambos recorridos, corrección, reinicio, lectura de pista y restauración del segundo paso de ciudadanía. Siguiente tarea comparar costos y márgenes de retraso en problem_solving.scene.json y reutilizar DecisionPractice en first_aid.scene.json. Pendientes Android físico y TalkBack. Sin APK.

### Rutas y primeros auxilios · base 08987a7
CI previa 52086114363 aprobada. OfflineLessonReader integra RouteComparison con cuatro retrasos. DecisionPractice añade dos decisiones sobre aviso seguro ante un cable caído. Pasaron 35 Node con compile.test.mjs y 11 escenas reproducibles. Pendiente CI de DecisionPracticeUiTest. Sin APK.

CI 52087207512 aprobada en 63aab5a con 628 JUnit sin fallos, errores ni omisiones. Robolectric verificó límite de las nueve, restauración y transcripción de rutas, aviso desde zona segura, ubicación y reinicio. Siguiente tarea revisar cobertura específica de MinigameScreen y GameRoundSpeech y abordar una brecha del paso 11 en descanso o recompensas. Pendientes Android físico y TalkBack. Sin APK.

### Pausa adaptativa · base 229341f
CI previa 52087207512 aprobada. MochiArcadeSection ya permite pausar. MinigameScreen añade pausa voluntaria al juego por tema con respuesta restaurable. MinigamePauseUiTest comprueba salida sin responder y reanudación sin cambiar el resultado. Pendiente CI. Sin APK.

CI 52088443200 aprobada en 4921f25 con 630 JUnit sin fallos, errores ni omisiones. Robolectric confirmó que salir en pausa sin responder no envía la ronda y que la respuesta incorrecta restaurada se envía una sola vez al finalizar. 35 Node y 11 escenas reproducibles. Siguiente tarea verificar protección ante eventos repetidos en MentiViewModel.advanceMinigameRound y el registro de recompensas. Pendientes Android físico y TalkBack. Sin APK.

### Envío único de ronda · base 39e28ab
CI previa 52088443200 aprobada. MainActivity captura la ronda y sesión de MinigameUiState. RoundSubmission usa compareAndSet en LocalMentiViewModel y MentiViewModel. MinigameScreen muestra errores de guardado. RoundSubmissionTest cubre doble toque, otra partida y cuatro finalizaciones concurrentes. Pendiente CI. Sin APK.

CI 52090644014 aprobada en 2ced8e9 con 632 JUnit. Solo una de cuatro finalizaciones simultáneas pasó el control de ronda. KianiDatabaseTest añade comprobación independiente de cuatro escrituras del mismo intento en Room. Pendiente CI de persistencia. Sin APK.

CI 52091378571 aprobada en 337859c con 633 JUnit sin fallos, errores ni omisiones. Room en memoria confirmó un intento, una acreditación de XP y saldo de 75 tras cuatro escrituras concurrentes. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea comprobar la misma brecha en LocalMentiViewModel.advanceLesson y el flujo de pistas. Pendientes Android físico y TalkBack. Sin APK.

### Intentos de lección · base 3ff8cfa
CI previa 52091378571 aprobada. PrivateEntry captura LessonSessionUiState por intento. LocalMentiViewModel y LessonActions validan pistas, ejemplos y respuestas con compareAndSet. LessonActionsTest cubre repeticiones y cambios de intento. Pendiente CI. Sin APK.

### Pistas y pasajes privados · base 99917be
CI 52092830089 aprobada. LocalMentiViewModel usa privateActivities de LessonActions para conservar pasajes y pistas por pregunta. LessonPlayerScreen incluye en la narración las ayudas visibles. LessonActionsTest recorre el catálogo. Pendiente CI. Sin APK.

CI 52102997896 aprobada en add86c7 con 637 JUnit sin fallos, errores ni omisiones. Verificados intentos repetidos, pistas y pasajes de las 11 clases. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea comprobar con reproductor simulado que LessonPlayerScreen omite ayudas ocultas y actualiza la voz al revelar pistas. Pendientes Android físico y TalkBack. Sin APK.

### Narración de ayudas · base 8c1644f
CI previa 52102997896 aprobada. LessonPlayerScreen desactiva la pista ya abierta e identifica el ejemplo en voz y en el botón para ocultarlo. NarrationFallbackUiTest compara cuatro guiones y el cierre de la voz anterior en la clase de idea principal. Pendiente CI. Sin APK.

CI 52104146729 aprobada en 545fabd con 638 JUnit sin fallos, errores ni omisiones. Robolectric y reproductor simulado verificaron cuatro guiones y tres cierres al revelar pista, mostrar y ocultar ejemplo. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea comprobar la recuperación de errores de guardado en la lección privada sin duplicar intentos. Pendientes Android físico y TalkBack. Sin APK.

### Reintento de práctica privada · base 738f941
CI previa 52104146729 aprobada. PrivateEntry, MainActivity y LessonPlayerScreen permiten reintentar desde la sesión abierta. LocalMentiViewModel y LessonActions reutilizan el resultado y el identificador original. LessonActionsTest cubre doble toque y cambio de intento. Pendiente CI. Sin APK.

CI 52105334000 aprobada en 33aa181 con 639 pruebas JUnit sin fallos, errores ni omisiones. Pasaron 35 pruebas Node y se comprobaron 11 escenas. Siguiente tarea simular un fallo de refresco tras confirmar la escritura en Room y comprobar desde la interfaz que el reintento mantiene una sola recompensa. Pendientes Android físico y recuperación tras cierre del proceso. Sin APK.

### Recuperación tras escritura confirmada · base 8262977
CI previa 52105334000 aprobada. LessonActions, MentiUiState y LocalMentiViewModel conservan la recompensa durante la sesión y repiten solo la lectura tras un fallo de actualización. LessonPlayerScreen ofrece Actualizar progreso. NarrationFallbackUiTest incorpora Room en memoria y pulsa el botón de recuperación. Pendiente CI. Sin APK.

CI 52106371352 aprobada en dbc5bc3 con 640 JUnit sin fallos, errores ni omisiones. Robolectric y Room en memoria comprobaron un resultado y 75 monedas tras pulsar Actualizar progreso sin segunda escritura. Pasaron 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea aplicar la recuperación tras escritura confirmada a los minijuegos privados. Pendientes cierre del proceso y Android físico. Sin APK.

### Recuperación de minijuegos privados · base d8f072d
CI previa 52106371352 aprobada. LocalMentiViewModel comparte el guardado con las lecciones. MinigameScreen permite recuperar el resultado final sin repetir ronda ni escritura confirmada. MinigamePauseUiTest simula fallo de lectura y doble reintento. Pendiente CI. Sin APK.

CI 52107532291 aprobada en 968ab07 con 641 JUnit sin fallos, errores ni omisiones. Compose y Robolectric comprobaron un acierto y una escritura simulada tras recuperar el progreso. Pasaron 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea probar el fallo previo a la confirmación del minijuego con Room y verificar el saldo tras reintentar. Pendientes cierre del proceso y Android físico. Sin APK.

### Minijuego y reversión de transacción · base 87e55e4
CI previa 52107532291 aprobada. LocalMentiViewModel y RoundSubmission usan el identificador de sesión para guardar y reintentar. MinigamePauseUiTest interrumpe una transacción Room, pulsa Reintentar guardado y repite el envío para comprobar el saldo. Pendiente CI. Sin APK.

CI 52108657345 aprobada en 6870c53 con 642 JUnit sin fallos, errores ni omisiones. Room en memoria y Compose comprobaron cero saldo y resultados tras revertir, un intento con nota 5 y saldo 75 tras recuperar y reenviar. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea recuperar el intento pendiente al recrear el proceso sin duplicar recompensas. Pendiente Android físico. Sin APK.

### Recuperación al reabrir · base 536cfad
CI previa 52108657345 aprobada. LocalMentiViewModel guarda resultados finales pendientes con EducationalRecords. KianiDatabase y KianiEducationRepository recuperan por perfil y eliminan el pendiente dentro de la transacción de recompensa. KianiDatabaseTest reabre Room en disco. Pendiente CI y Android físico. Sin APK.

CI 52109893312 aprobada en e5f4ff1 con 643 JUnit sin fallos, errores ni omisiones. Al reabrir Room en disco se recuperaron dos resultados y el saldo quedó en 75 incluso tras reenviar el minijuego. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea aislar registros pendientes ilegibles para que no bloqueen los siguientes. Falta verificar cierre real del proceso en Android físico. Sin APK.

### Recuperación parcial · base 2e39592
CI previa 52109893312 aprobada. EducationalRecords deja la lectura de pendientes ya protegidos a KianiEducationRepository. LocalMentiViewModel informa de recuperación parcial. KianiDatabaseTest añade JSON truncado y aciertos fraccionarios antes de un minijuego válido. Pendiente CI. Sin APK.

CI 52111098755 aprobada en 909b1db con 644 JUnit sin fallos, errores ni omisiones. Room conservó dos registros inválidos y recuperó un resultado válido con saldo de 75 tras dos lecturas. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea verificar recuperación parcial con almacenamiento protegido y perfil activo tras reapertura. Pendiente Android físico. Sin APK.

### Recuperación protegida al reabrir · base 08ae5a0
CI previa 52111098755 aprobada. KianiEducationRepository vuelve a comprobar el perfil y el registro dentro de la transacción. EducationBackupIntegrationTest reabre Room con el almacén de prueba y lanza dos recuperaciones con un pendiente ilegible y otro válido. Pendiente CI. Sin APK.

CI 52112238744 aprobada en be144fc con 645 JUnit sin fallos, errores ni omisiones. Room en disco con TestVault rechazó otro perfil y dos recuperaciones concurrentes sumaron un resultado, saldo 75 y un pendiente ilegible conservado. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea integrar la recomendación de repaso de Mochi Evaluador tras recuperar resultados de bajo dominio. Pendientes Android físico y Keystore real. Sin APK.

### Repaso de Mochi Evaluador · base a5cd964
CI previa 52112238744 aprobada. LocalLearningRecommendation y LocalMentiViewModel conectan el dominio actual con Reforzar este tema en Inicio. LessonActions añade preguntas guía sin cambiar respuestas ni pistas. KianiDatabaseTest y LessonActionsTest cubren recuperación, ocultación, aprobación y catálogo. Pendiente CI. Sin APK.

CI 52113421909 aprobada en af438d3 con 646 JUnit sin fallos, errores ni omisiones. Room verificó recomendación tras recuperar 0/3, retirada al ocultar, retorno al reactivar y retirada tras aprobar 3/3. El catálogo conserva textos, pistas y respuestas. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea probar el botón de Inicio y la apertura del repaso guiado en Compose. Pendiente Android físico. Sin APK.

### Repaso desde Inicio · base 3f3dbb9
CI previa 52113421909 aprobada. LocalMentiViewModel y KaleTopicPracticeUiTest usan la misma construcción de sesión en LessonActions. El repaso se identifica en el título y exige que el contenido corresponda al tema. Pendiente CI de Room y Compose. Sin APK.

CI 52114606696 aprobada en 216c181 con 647 JUnit sin fallos, errores ni omisiones. Room y Compose en Robolectric verificaron la apertura del minitest de fracciones desde Inicio tras recuperar 0/3 y la visibilidad de la primera guía. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea completar el repaso desde Compose y verificar el retorno a Inicio sin recomendación tras aprobar. Pendiente Android físico. Sin APK.

### Cierre del repaso guiado · base 2d510f4
CI previa 52114606696 aprobada. LessonPlayerScreen distingue Finalizar repaso. KaleTopicPracticeUiTest amplía el recorrido con tres respuestas, guardado en Room y retorno a Inicio. Pendiente CI. Sin APK.

CI 52115861664 aprobada en 59a602b con 647 JUnit sin fallos, errores ni omisiones. La prueba ampliada con Compose, Robolectric y Room en memoria pasó de 0/3 a 3/3, verificó 75 monedas y regresó a Inicio sin recomendación. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea adaptar el siguiente repaso a los errores concretos si el estudiante vuelve a fallar. Pendiente Android físico. Sin APK.

### Repaso según errores · base fe5711d
CI previa 52115861664 aprobada. Lecciones y minijuegos registran índices de errores en Room. El siguiente minitest prioriza esas preguntas y reutiliza las pistas disponibles. KianiDatabaseTest cubre recuperación, reordenación y aprobación. Pendiente CI. Sin APK.

CI 52117090995 detectó que IntArray no admite mapNotNull. LessonActions usa asList para seleccionar las pistas.

CI 52117459652 aprobada en a7bc60d con 648 JUnit sin fallos, errores ni omisiones. Room verificó prioridad de errores recuperados, identificación original tras cambiar el orden y retirada al aprobar. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea comprobar el paso desde los errores del minijuego hasta las pistas del repaso en Compose. Pendiente Android físico. Sin APK.

### Del minijuego al repaso · base fbf9d2f
CI previa 52117459652 aprobada. LocalMentiViewModel y RoundSubmission incluyen pistas junto a la explicación al fallar. KaleTopicPracticeUiTest juega tres rondas y verifica las pistas y el orden del repaso en Compose. Pendiente CI. Sin APK.

CI 52119335936 aprobada en 9bbabb3 con 649 JUnit sin fallos, errores ni omisiones. Compose, Robolectric y Room en memoria comprobaron 1/3 en fracciones, pistas de las rondas 2 y 3, orden 2-3-1 en el repaso, 3/3 y saldo 75 al volver a Inicio. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea conservar el pasaje de lectura en minijuegos de comprensión y verificarlo en Compose. Pendiente Android físico. Sin APK.

### Lectura en minijuegos · base 7ec0a19
CI previa 52119335936 aprobada. AiModels y RoundSubmission conservan el pasaje de cada pregunta. MinigameScreen lo presenta antes del enunciado y separa el desplazamiento por ronda. MinigamePauseUiTest comprueba pausa, reanudación y retirada del pasaje. Pendiente CI. Sin APK.

CI 52120620309 aprobada en 201a4ba con 650 JUnit sin fallos, errores ni omisiones. Compose y Robolectric verificaron el pasaje de La idea principal tras reanudar, dos aciertos y la tercera pregunta sin pasaje. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea integrar narración opcional del pasaje, enunciado y opciones del minijuego con parada al pausar o avanzar. Pendiente Android físico. Sin APK.

### Narración del minijuego · base f086948
CI previa 52120620309 aprobada. MinigameScreen reutiliza NarrationControl para pasaje, pregunta, opciones y explicación visible tras responder. NarrationFallbackUiTest comprueba guiones y cierre al pausar, responder y avanzar. Pendiente CI. Sin APK.

CI 52121729172 aprobada en c818ac8 con 651 JUnit sin fallos, errores ni omisiones. Compose y Robolectric con reproductor simulado verificaron cuatro lecturas y tres cierres, sin anticipar la explicación. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea aplicar la pronunciación matemática existente a la narración de fracciones en minijuegos. Pendientes voz real y TalkBack en Android físico. Sin APK.

### Notación matemática narrada · base d5ac3ff
CI previa 52121729172 aprobada. MinigameScreen y LessonPlayerScreen reutilizan spokenNotation de LessonQuestionSpeech para leer fracciones sin simplificarlas y verbalizar operaciones. NarrationFallbackUiTest compara los guiones de dos rondas antes y después de responder. Pendiente CI. Sin APK.

CI 52123000659 aprobada en 8a76d8e con 652 JUnit sin fallos, errores ni omisiones. Compose y Robolectric con reproductor simulado verificaron dos rondas, cuatro guiones, opciones sin simplificar, 2/4 visible y explicación posterior a responder. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea verificar las expresiones de las lecciones de ecuaciones y sus ayudas narradas. Pendientes voz real y TalkBack en Android físico. Sin APK.

### Ecuaciones y explicación narrada · base e3b3a96
CI previa 52123000659 aprobada. LessonPlayerScreen incorpora la explicación visible al comprobar opción múltiple. NarrationFallbackUiTest verifica ecuaciones, decimal, pista, ejemplo, solución y paréntesis al cambiar de pregunta. Pendiente CI. Sin APK.

CI 52124182051 aprobada en ca69e7a con 653 JUnit sin fallos, errores ni omisiones. Compose y Robolectric con reproductor simulado verificaron cinco guiones y cuatro cierres con coeficientes, decimales, pistas, ejemplo y paréntesis. Pasaron 35 Node y 11 escenas reproducibles. Siguiente tarea integrar la lectura opcional del resumen de resultados y el próximo repaso. Pendientes voz real y TalkBack en Android físico. Sin APK.

### Lectura de resultados · base b187905
CI previa 52124182051 aprobada. LessonQuestionSpeech, LessonPlayerScreen y MinigameScreen ofrecen nota, recompensas y próximo repaso a petición. NarrationFallbackUiTest cubre ambos resultados y el resumen matemático. Pendiente CI. Sin APK.

CI 52125427303 aprobada en 61e28a2. GitHub confirmó compilación y pruebas, revocación de Firestore y registro en emulador. Sin recuento JUnit verificable por restricción de acceso al registro. En la nube pasaron 35 pruebas Node y se comprobaron 11 escenas con compile.mjs --check. La prueba de narración usa un reproductor simulado. Pendientes voz real y TalkBack en Android físico. Siguiente tarea vincular el consejo de repaso a los errores concretos, preservando los índices originales en sesiones reordenadas. Sin APK.

### Repaso por errores · base 8c8df24
El resultado visual y narrado usa las pistas de los retos originales fallados. Conserva el resumen cuando faltan pistas o errores. KianiDatabaseTest comprueba retos 1 y 3 tras presentar 2, 3, 1. Pendiente CI y validación en Android físico. Sin APK.

### Repaso de rondas · base f73e005
El minijuego privado conserva las pistas por ronda para mostrar y leer únicamente las falladas al finalizar. KaleTopicPracticeUiTest comprueba el texto exacto antes de volver al inicio. Pendiente CI y prueba de voz física. Sin APK.

CI aprobada para f73e005 (52140388361) y b6847d7 (52140485195). Pasaron 35 pruebas Node y se reprodujeron 11 escenas. Siguiente tarea verificar con reproductor simulado que el guion final omita los aciertos en ambos recorridos. Pendiente Android físico y TalkBack. Sin APK.

### Guiones de repaso · base e9d560b
La lectura distingue un punto y una moneda del plural. NarrationFallbackUiTest compara el guion completo del reto original 3 en repaso reordenado y de la ronda 1 en juego con reproductor simulado. Pendiente CI y Android físico. Sin APK.

CI 52141517730 aprobada para f7fa889 en los tres trabajos. Pasaron 35 pruebas Node y se reprodujeron 11 escenas. Siguiente tarea probar que el repaso guiado retire las pistas corregidas al guardar y volver a abrir el tema. Pendientes voz real y TalkBack en Android físico. Sin APK.

### Correcciones del repaso guiado · base 12307e4
Mochi cuenta los retos pendientes corregidos al cerrar el repaso y conserva las pistas de los errores actuales. KianiDatabaseTest reabre el tema tras corrección parcial y total. NarrationFallbackUiTest verifica el conteo hablado. Pendiente CI y Android físico. Sin APK.

CI 52142907283 aprobada para e231682 en los tres trabajos. Pasaron 35 pruebas Node y se reprodujeron 11 escenas. Siguiente tarea mostrar desde Inicio la cantidad de retos pendientes del tema recomendado por KALE y actualizarla al regresar. Pendientes voz real y TalkBack en Android físico. Sin APK.

### Inicio y repaso adaptativo · base 3f7df18
Inicio cuenta los retos pendientes del tema recomendado con retryOrder, igual que el repaso guiado. Conserva el mensaje general sin índices válidos. KaleTopicPracticeUiTest comprueba ambos mensajes y el regreso tras corregir los retos. Pendiente CI. Sin APK.

CI 52144075604 aprobada para 7337d38 en los tres trabajos. Pasaron 35 pruebas Node y se reprodujeron 11 escenas. Siguiente tarea permitir que Inicio muestre el siguiente tema pendiente al completar uno de varios y verificar el cambio con dos temas en Room. Pendientes Android físico y TalkBack. Sin APK.

### Dos temas pendientes · base bddb910
Inicio anticipa el siguiente tema con la prioridad de LocalLearningRecommendation. KaleTopicPracticeUiTest verifica con Room el paso de fracciones a ecuaciones, el conteo y el destino del botón tras guardar. Pendiente CI. Sin APK.

CI 52145250538 aprobada para 37aa3cf tras reintentar el fallo de resolución de KSP 2.3.5. Pasaron 656 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea verificar que ocultar un tema pendiente actualice la recomendación y conserve su progreso al reactivarlo. Pendientes Android físico y TalkBack. Sin APK.

### Ocultar y recuperar temas · base e82ffce
La interfaz privada pide confirmación para ocultar y explica cómo recuperar el progreso. KaleTopicPracticeUiTest cubre cancelar, confirmar y el cambio de recomendación con Room al ocultar y reactivar fracciones. Pendiente CI. Sin APK.

CI 52146620366 aprobada para 2b82b10. Pasaron 657 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea ofrecer en Inicio una lista de temas ocultos para reactivarlos sin recordar el título exacto. Pendientes Android físico y TalkBack. Sin APK.

### Recuperación desde Inicio · base cdd40a1
La misma lectura de Room separa temas ocultos y activos. Inicio permite recuperar el tema por botón mediante la acción local existente. KaleTopicPracticeUiTest verifica la selección, retirada del botón y recuperación de retos y fecha. Pendiente CI. Sin APK.

CI 52147823705 aprobada para 11968a0. Pasaron 657 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea verificar la recuperación selectiva entre varios temas ocultos y que no se mezclen datos de perfiles locales. Pendientes Android físico y TalkBack. Sin APK.

### Recuperación selectiva · base 8d84472
Inicio envía perfil e identificador del tema a una transacción específica. Las pruebas Room y Compose cubren dos temas ocultos, registro ajeno, repetición y conservación del progreso. Pendiente CI. Sin APK.

CI 52148929863 aprobada para 161c91c. Pasaron 658 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea abrir directamente la tarjeta recuperada en Aprender y verificar el desplazamiento cuando hay varios temas. Pendientes Android físico y TalkBack. Sin APK.

### Acceso al tema recuperado · base 99ae835
Aprender recibe el identificador tras recuperar el tema, espera la lista y desplaza la vista a su tarjeta. KaleTopicPracticeUiTest cubre carga diferida y dos destinos en doce temas. Pendiente CI y Android físico. Sin APK.

CI 52150192987 aprobada para c195b01. Pasaron 659 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea conservar el destino pendiente al recrear la actividad Android, limitado al perfil y nivel actuales. Pendientes Android físico y TalkBack. Sin APK.

### Destino pendiente de Aprender · base 9c9b54c
Compose guarda el tema con perfil y nivel, valida el catálogo al restaurar y descarta el destino al elegir otra práctica. StateRestorationTester cubre cambios de perfil, nivel, tema desconocido y destino consumido. Pendiente CI y dispositivo físico. Sin APK.

CI 52151402625 aprobada para 47ab914. Pasaron 660 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea enlazar el repaso guiado desde la tarjeta recuperada cuando existan retos pendientes y probar que use los índices originales. Pendientes Android físico y TalkBack. Sin APK.

### Repaso guiado desde Aprender · base b4ab87f
Las tarjetas privadas con errores válidos permiten iniciar el repaso guiado. Inicio y Aprender comparten el recuento. KaleTopicPracticeUiTest cubre duplicados, índices fuera de rango, orden original y retirada del botón. Pendiente CI. Sin APK.

CI 52152724081 aprobada para c730350. Pasaron 661 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea distinguir en las tarjetas privadas el repaso guiado de errores de la práctica espaciada y verificar los destinos de ambos botones. Pendientes Android físico y TalkBack. Sin APK.

### Dos formas de repasar · base bd32025
Aprender distingue los errores con guía de la práctica espaciada. La sesión local de recuerdo conserva el orden y sugiere recordar antes de pedir pistas. KaleTopicPracticeUiTest verifica ambos recorridos y el recuerdo verificado del ciclo del agua. Pendiente CI. Sin APK.

CI 52153905456 aprobada para a096cc7. Pasaron 662 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea incorporar una pregunta de recuerdo antes de mostrar la explicación en la práctica espaciada local y comprobar que no conceda recompensas adicionales. Pendientes Android físico y TalkBack. Sin APK.

### Recuerdo previo en práctica espaciada · base 6cf4830
Se reutiliza la pregunta del catálogo con narración y pista gratuita antes de la explicación. NarrationFallbackUiTest comprueba que el paso no invoque evaluación, consumo de pistas ni puntuación y se reinicie en otro intento. Pendiente CI. Sin APK.

CI 52155089972 aprobada para f3384ea. Pasaron 663 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea verificar la continuidad de la pregunta y la pista al recrear la pantalla, y la lectura de notación matemática en las pistas. Pendientes Android físico y TalkBack. Sin APK.

### Recuerdo y lectura de fracciones · base 37e9117
La pista OpenMAIC compara dos hojas. RecallPrompt conserva la notación visual y adapta el guion hablado. StateRestorationTester recrea la pantalla antes y después de abrir la pista y al pasar a la explicación. Pasaron 35 pruebas Node y 11 escenas reproducibles. Pendiente CI y Android físico. Sin APK.

CI 52156331258 aprobada para 2bb281b. Pasaron 663 pruebas JUnit sin errores, fallos ni omisiones. Compose restauró la pista y la explicación, y el reproductor simulado recibió un medio y dos cuartos. Siguiente tarea incorporar un apoyo visual accesible para comparar las dos hojas al solicitar la pista. Pendientes voz real, Android físico y TalkBack. Sin APK.

### Comparación de hojas · base e30513a
La pista de fracciones permite superponer y separar hojas con tramas, divisiones y descripción accesible. NarrationFallbackUiTest comprueba el control y la restauración. Pendiente CI y TalkBack físico. Sin APK.

CI 52157509062 aprobada para a824bbf. Pasaron 663 pruebas JUnit sin errores, fallos ni omisiones, 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea sincronizar la narración opcional de la pista con la superposición de hojas y comprobar ambos guiones. Pendientes voz real, Android físico y TalkBack. Sin APK.

### Audio de la comparación · base 68133f3
La narración usa la descripción de las hojas superpuestas o la pista inicial según la vista. NarrationFallbackUiTest comprueba restauración, ambos guiones, cierre del audio y reapertura de la pista. Pendiente CI. Sin APK.

CI 52158767000 aprobada para 2b13f57 en los tres trabajos. Pasaron 35 pruebas Node y 11 escenas reproducibles. Siguiente tarea comprobar la transcripción accesible de ambas vistas cuando la voz no esté disponible. Pendientes Android físico y TalkBack. Sin APK.

### Transcripción del recuerdo · base eb628aee
47cc87f y 2513e61 habilitan la lectura opcional con o sin voz y prueban pregunta, pista, superposición, separación y ocultación sin reproducción automática. CI 52159950665 aprobada en los tres trabajos. Pasaron 664 pruebas JUnit sin fallos, errores ni omisiones y 35 pruebas Node. Siguiente tarea conservar la transcripción abierta al recrear la pantalla solo si sigue vigente el mismo guion. Pendientes voz real, TalkBack y Android físico. Sin APK.

### Restauración de transcripciones · base 0790338c
6c5dbbe y 887cf33 conservan el diálogo abierto solo para el mismo guion y control, sin guardar el texto. CI 52161187479 aprobada con 665 pruebas JUnit sin fallos, errores ni omisiones y 35 pruebas Node aprobadas. Siguiente tarea verificar que las transcripciones largas recuperen la posición de lectura y que al cambiar de guion empiecen arriba. Pendientes voz real, Android físico y TalkBack. Sin APK.

### Posición de lectura y pistas · base 012e264
b361325 guarda el desplazamiento en píxeles del diálogo abierto para el mismo guion y control. La prueba Compose verifica restauración y reinicio al cambiar de texto o reabrir. CI 52177780936 aprobada en los tres trabajos con 666 pruebas JUnit sin errores, fallos ni omisiones y 35 Node. En 95b71c2 OpenMAIC rechaza pistas que repiten la pregunta con variaciones de espacios, mayúsculas o normalización Unicode. La prueba nueva falló antes del ajuste. Después pasaron localmente las 36 pruebas Node y se reprodujeron las 11 escenas. Siguiente tarea comprobar la lectura al cambiar tamaño de fuente y ancho de pantalla. Pendientes Android físico, voz y TalkBack. Sin APK.

### Lectura adaptativa y repaso · base bfd8de1
73dae47 conserva el porcentaje de desplazamiento al cambiar el área de lectura. CI 52179041071 falló al medir el párrafo continuo en Robolectric. 447d162 usa líneas explícitas y varía juntos ancho, altura y escala de letra, comprobando el 60 % de avance en ambos sentidos. No garantiza la misma línea visible. 74b9128 impide pistas idénticas al enunciado, explicación u opciones. Prueba negativa reproducida antes del arreglo y 11 escenas reproducibles después. CI 52180028655 aprobada con 667 JUnit y 37 Node sin omisiones ni fallos. Siguiente tarea comprobar que las pistas de repaso de Mochi Evaluador se pueden leer sin voz antes del reintento. Pendientes Android físico, voz y TalkBack. Sin APK.

### Pistas sin voz · base 0037b7a
2eabd65 permite leer el reto y la pista solicitada en la evaluación y abrir solo la pista del reto pendiente antes de comprobarlo en el repaso. Pruebas Compose con ecuaciones y ahorro, incluida voz simulada no disponible. CI 52181468156 aprobada con 668 JUnit y 37 Node sin omisiones ni fallos. d5c47d8 rechaza pistas repetidas entre retos de la misma lección. La prueba falló antes de corregirlo y luego pasaron 38 Node locales y la reproducción de 11 escenas. Siguiente tarea verificar la conservación del borrador al consultar una pista en respuestas abiertas de Mochi Evaluador. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Borradores de respuestas abiertas · base 3985a12
52f900f conserva el borrador en el estado de Android para el mismo intento, paso y pregunta. La prueba Compose abre la pista sin voz ni envío, restaura la pantalla y comprueba que otro intento empieza vacío. CI 52183725147 aprobada con 669 JUnit y 38 Node sin fallos ni omisiones. f7c1f4b rechaza retos omitidos con pistas vigentes. El compilador anterior aceptaba la lección de ciudadanía con un reto eliminado. Pasaron 39 pruebas Node locales y se reprodujeron 11 escenas. Siguiente tarea comprobar la continuidad del borrador ante un error de evaluación y el reenvío sin duplicar resultados. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Reintentos de evaluación · base b48e8b8
1b3e276 separa el error de evaluación del guardado y usa compareAndSet para reservar el intento. CI 52184912337 aprobada con 670 JUnit y 39 Node. Compose simuló fallo, edición y reenvío duplicado con una sola calificación. La entrada privada genera preguntas de opción múltiple y no llama al proveedor remoto. Siguiente tarea integrar la práctica abierta formativa local de PracticeCourse.openResponse en la lección privada sin alterar puntuación ni recompensas. 52f5a51 rechaza explicaciones iguales al enunciado o las opciones en OpenMAIC. Fallo reproducido antes del cambio y 40 Node locales aprobadas después con 11 escenas reproducibles. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Práctica abierta privada · base 5e91b51
6c57022 y 207c4e0 integran una explicación opcional antes de la práctica en 11 lecciones. La revisión local usa conceptos y contradicciones explícitas, sin calificar ni modificar recompensas. Compose comprobó en ciudadanía la pista sin voz, el borrado al cerrar y el inicio de la práctica sin enviar la respuesta. Pruebas de catálogo, privacidad, fracciones y ecosistemas. CI 52186090623 y 52186208973 aprobadas, la segunda con 673 JUnit y 40 Node sin omisiones ni fallos. Siguiente tarea validar las respuestas modelo de los once temas y mejorar la detección de negaciones en explicaciones parciales. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Respuestas modelo y negaciones · base 375f81d
d9375e0 verifica las once respuestas modelo sin pistas correctivas y contrasta negaciones válidas y contradictorias en fracciones, ecosistemas y ciclo del agua. Las reglas cubren expresiones concretas. CI 52187164305 aprobada con 674 JUnit y 40 Node sin fallos ni omisiones. 6add524 detecta explicaciones duplicadas entre retos de la misma lección. Prueba negativa reproducida antes del ajuste y 41 Node locales aprobadas después con 11 escenas reproducibles. Siguiente tarea comprobar el retorno desde la práctica abierta al repaso guiado y la conservación del orden de retos pendientes sin alterar Koins. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Regreso al repaso guiado · base 05a750f
3aa8678 muestra los números originales pendientes. Compose y Room en memoria verificaron la vuelta de la explicación de fracciones al orden 2, 3, 1 sin cambios de saldo, historial ni pendientes. CI 52188359248 aprobada con 675 JUnit y 41 Node sin fallos ni omisiones. cd4583a fija el índice compilado según el identificador q1–q5. La prueba de reordenamiento falló antes del ajuste y después pasaron 42 Node locales y 11 escenas reproducibles. Siguiente tarea comprobar la continuidad del repaso guiado tras cerrar y reabrir la aplicación con Room persistente. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Recuperación en disco · base f45cae4
33a3c2a valida los índices al recuperar intentos. Dos reaperturas de Room en disco conservaron el orden 2, 3, 1 y el saldo, con un único resultado válido y seis registros dañados pendientes sin aplicar. CI 52189524856 aprobada con 676 JUnit y 42 Node sin fallos ni omisiones. 87a5b91 amplía la prueba local a 55 órdenes alternativos de las 11 escenas. Pasaron 42 Node locales y 11 escenas reproducibles. Siguiente tarea comprobar cómo se informa de intentos pendientes al estudiante sin bloquear su repaso. Falta probar el reinicio de la aplicación en Android físico, la voz real y TalkBack. Sin APK.

### Avisos de recuperación · base c143678
0415ce7 separa el aviso de los mensajes generales, muestra cantidades recuperadas y pendientes, y distingue un error de lectura. Compose comprobó que espera al perfil y desaparece al cambiarlo. CI 52190619512 aprobada con 678 JUnit y 42 Node sin fallos ni omisiones. a1a81d6 comprueba cuatro identificadores de repaso inválidos incluso con pista. Pasaron 43 Node locales y 11 escenas reproducibles. Siguiente tarea verificar en el flujo privado la convivencia del aviso de recuperación y la acción de actualizar el perfil tras guardar una práctica. Pendientes reinicio en Android físico, voz real y TalkBack. Sin APK.

### Avisos simultáneos · base 2ae03df
d31d133 prioriza Actualizar y reanuda el aviso de recuperación en la pantalla principal. Compose comprobó una sola acción y el descarte de ambos avisos al cambiar de perfil. CI 52191682871 aprobada con 680 JUnit y 43 Node sin fallos ni omisiones. 066f12b rechaza separadores de línea y párrafo Unicode y sustitutos aislados en textos OpenMAIC. La prueba falló antes del ajuste y pasaron 44 Node locales y 11 escenas reproducibles después. Siguiente tarea verificar el recorrido de una compra con Koins ganados en repaso y la persistencia del inventario al reabrir Room. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Compra tras repaso guiado · base 49ef57f
fbcdc7b confirma el saldo local de la transacción y avisa que no se debe repetir la compra si falla la actualización posterior. CI 52192883931 aprobada con 681 JUnit y 44 Node sin fallos ni omisiones. Room en disco recuperó dos repasos, abonó 150 Koins y conservó la chaqueta equipada y 30 Koins tras un único cargo de 120. Fallo de actualización simulado. Pasaron la comparación de catálogo y recompensas con Android y verify_catalog_wardrobe.py en Blender 4.3.2 con 242 poses y siete pares por pose. Siguiente tarea permitir actualizar el inventario tras un fallo sin reiniciar ni repetir el cobro. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Actualizar inventario sin repetir el cobro · base bec96e7
b7e8d54 ofrece Actualizar tras un fallo de lectura posterior a la compra, conserva el recibo si falla de nuevo y reutiliza la recarga del perfil. Compose comprobó la acción. Room en disco simuló dos fallos y verificó la lectura posterior de la chaqueta con 30 Koins y un solo cargo. CI 52194140506 aprobada con 682 JUnit y 44 Node sin omisiones ni fallos. Pasaron además tres pruebas locales de catálogo, compras y paginación de recibos en worker.test.mjs. Siguiente tarea verificar la compra de consumibles y evitar una segunda compra accidental mientras se actualiza el inventario o al cerrar el aviso. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Compras de consumibles · base 7950d81
438792a conserva por perfil el recibo de compra pendiente aunque se cierre el aviso o se reintente la lectura. Room verificó un único cargo por fruta_lulo ante pulsaciones repetidas tras un fallo simulado y una segunda compra tras actualizar. Una lectura anterior no puede liberar el recibo nuevo. CI 52195287290 aprobada con 683 JUnit y 44 Node sin omisiones ni fallos. Gradle terminó correctamente pese a una anotación de KSP sobre ApplicationManager nulo. Pasaron además tres pruebas locales de catálogo, compras y paginación de recibos en worker.test.mjs. Siguiente tarea verificar en Compose el recorrido de compra, cierre del aviso y reintento con el mismo consumible. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Recompra en Compose · base ee2b156
5aa3ce9 enlaza en una prueba el diálogo de fruta_lulo, PendingInventory y el aviso. Cerrar y volver a confirmar conserva un único cargo. Actualizar permite una segunda compra. Cobro y lectura simulados en Robolectric. CI 52196570652 aprobada con 684 JUnit y 44 Node sin fallos ni omisiones. También pasaron tres pruebas locales de compras, catálogo y recibos en worker.test.mjs. Siguiente tarea comprobar en LocalMentiViewModel que una cartera remota inválida conserva el recibo y que una lectura válida lo libera. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Cartera tras compra · base 923c094
49312c6 valida una única lectura de Room en LocalMentiViewModel. Una cartera ausente o inválida ya no confirma la actualización de una compra ni su reintento. CI 52197774365 aprobada con 685 JUnit y 44 Node sin fallos ni omisiones. La prueba de Room con cobro simulado verifica ausencia, saldo negativo y recuperación con 30 Koins sin segundo cargo. Pasaron tres pruebas locales de SQLite y catálogo. Siguiente tarea conectar Actualizar con refreshWallet para reparar la caché inválida sin repetir buy y probar con transporte simulado. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Actualizar la cartera tras interrupción · base ec94b9e
2d1e752 conecta Actualizar con refreshWallet en compras y comprueba el perfil después de la consulta. Room con transporte simulado registró una compra y dos consultas, la primera interrumpida y la segunda con 30 Koins y una fruta. Pasaron 20 pruebas locales de worker.test.mjs. CI 52198988760 aprobada con 686 JUnit y 44 Node sin fallos ni omisiones tras reintentar solo el trabajo que no pudo resolver el complemento de Compose. Siguiente tarea comprobar el cambio de perfil durante la consulta y el reintento de práctica sin consultar la cartera. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Reintentos por perfil · base e751c7e
f591a74 vuelve a comprobar el perfil al obtener el bloqueo del panel. Prueba ampliada con Room y transporte simulado para cambio durante la respuesta, acción de perfil anterior y práctica sin petición de cartera. CI 52201436967 aprobada con 686 JUnit y 44 Node sin fallos ni omisiones. Pasaron 20 pruebas locales de worker y dos de identity. Siguiente tarea verificar la transición de diagnóstico a la primera clase adaptativa de KALE con el perfil guardado. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Primera clase tras reabrir Room · base b38e789
9a65431 amplía la prueba de diagnóstico confirmado. Tras reabrir Room, KALE usa dominio en porcentajes, distingue refuerzo y desafío según el primer resultado y selecciona manga en ciclo del agua solo si está disponible. CI 52202599175 agotó el tiempo en cambio de nivel. dc7536c espera a que el modelo esté libre antes de cambiar ajustes. CI 52203637358 aprobada con 686 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Solo cambios de pruebas. Siguiente tarea validar en Compose que la primera clase mantiene la elección manual de método al recibir recomendaciones tardías. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Método automático de KALE · base 2c51fd8
9a07d15 añade Volver al método automático antes del primer reto. Compose con Robolectric conserva Experiencial tras una recomendación tardía y recreación de pantalla. Al volver a automático adopta dominio y después recuperación activa. CI 52204959507 aprobada con 686 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea comprobar que al volver a automático se recupera también el formato multimedia del perfil sin alterar las preferencias de accesibilidad. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Vista previa del método automático · base 6fab1e1
eaca86a muestra el método y formato disponibles antes de volver al modo automático. Compose con Robolectric, contraste alto y escala 1,2 comprobó que la recomendación tardía de voz mantiene la actividad manual hasta aceptar y conserva presentación Enfocada y velocidad 0,8. CI 52206088939 aprobada con 687 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea revisar la alternativa de texto cuando el motor de voz no esté disponible. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Acceso al texto antes de escuchar · base cbff68a
e29ac6a ofrece la transcripción inicial para voz y ejemplo narrado. Compose con Robolectric verificó ejemplo y regla de porcentajes antes de reproducir, tras fallo de voz simulado y acceso al campo de respuesta sin reintento de audio. CI 52207394400 aprobada con 688 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea verificar que la transcripción no anticipe la respuesta en recuperación activa y que se cierre al cambiar de reto. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Transcripción por reto · base 8a3bef5
f1a1e73 separa la narración por intento y reto y ofrece lectura directa cuando se prioriza la voz. Compose con Robolectric verificó recuperación activa en porcentajes, solo pregunta antes de comprobar incluso con respuesta escrita, explicación tras error y nueva pregunta de refuerzo sin audio. La prueba cierra el diálogo antes de avanzar. CI 52208720307 aprobada con 689 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea comprobar la lectura de opciones y la corrección de respuestas abiertas sin revelar datos escritos. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Corrección privada de lectura · base d393cf8
332568c explica el borrado de posibles datos personales en pantalla y narración. Compose con Robolectric verificó opciones antes y después de seleccionar, campo vacío al comprobar un correo ficticio, transcripción y reproductor simulado sin el correo y recuperación de la consigna al editar. CI 52209903848 aprobada con 690 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea revisar la transferencia de las pistas de Mochi Evaluador a la siguiente clase de lectura tras un error conceptual. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Refuerzo de inferencias · base aa438f1
0c3a96d ofrece un ensayo opcional sin puntuación al recibir orientación de reintento en lectura. La evidencia agregada no identifica el error concreto. Compose con Robolectric usó una evidencia de prueba de 2/3, verificó la pista, la explicación y el paso al primer reto. CI 52211081153 aprobada con 691 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea integrar narración del ensayo con pistas solo después de elegir. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Narración del refuerzo de lectura · base dab4b59
39611a1 comparte la velocidad de clase y ofrece texto y audio del ensayo. Compose con Robolectric y reproductor simulado verificó transcripciones iguales al guion, opciones sin pistas iniciales, ayuda tras error, explicación al acertar y cierre al cambiar de estado o empezar el reto. CI 52212292196 aprobada con 692 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea revisar cómo conservar la categoría del error de lectura entre sesiones sin guardar respuestas libres. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Refuerzo lector por perfil · base 997e291
a440f75 conserva localmente solo la categoría de refuerzo por perfil y curso al completar la práctica de tres retos. La rúbrica por palabras clave distingue falta de evidencia y falta de contraste con una suposición. Texto y narración comparten la pista. Compose con Robolectric verificó reentrada, aislamiento entre perfiles y retirada tras acierto. Prueba unitaria con correo ficticio y texto ajeno al tema. CI 52213594534 aprobada con 694 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea verificar aislamiento al cambiar de nivel educativo dentro del mismo perfil. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Refuerzo por nivel educativo · base 3b7be60
2d5b5cd limita la consulta de pistas a lectura. Compose con Robolectric y PracticeSchedule.owner verificó pistas diferentes para primaria y secundaria del mismo perfil. Un acierto en primaria retiró solo su pista. CI 52214725824 aprobada con 694 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea extender el refuerzo conceptual al ciclo del agua con el contenido revisado de OpenMAIC. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Repaso de condensación · base 241ead4
4f9ba29 guarda por perfil y nivel la categoría de refuerzo al completar tres retos. Reutiliza el ejemplo del charco de OpenMAIC con lectura y narración opcionales. Prueba unitaria de vapor, gotas, enfriamiento, contradicción, acierto, correo ficticio y respuesta ajena al tema. CI 52230697131 aprobada con 695 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea comprobar en Compose la reentrada y que la narración solo incluya el ejemplo cuando esté visible. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Reentrada al repaso del agua · base f968543
a100235 añade una prueba de Compose con tres retos, cambio de perfil y retorno. Contrasta la transcripción y el audio simulado a velocidad 0,8 al mostrar y ocultar el ejemplo del charco. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52232015990 aprobada con 696 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea adaptar el repaso de presupuesto a la omisión de gastos, ingresos o saldo con cifras ficticias. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Presupuesto adaptativo · base f2a925f
ca844f3 guarda la categoría de refuerzo por perfil tras tres retos y comparte con Ciencias el control de ejemplo y narración. Se prueban las tres omisiones, una respuesta correcta, correo ficticio y texto ajeno. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52233277695 aprobada con 697 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea comprobar en Compose el retorno a presupuesto y la eliminación del refuerzo tras acertar. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Corrección de presupuesto por nivel · base efadbc2
fd3bd1c reutiliza el recorrido de lectura en Compose para comprobar el ejemplo de saldo, su retirada al corregir y la conservación del refuerzo de ingresos en secundaria. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52234602142 aprobada con 698 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea adaptar el repaso de ahorro a meta, plazo, aporte y revisión con ejemplos ficticios. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Ahorro adaptativo · base 15fc0fd
ada5834 ofrece ejemplos ficticios narrables sobre meta, plazo, aporte o revisión. Pruebas de respuestas parciales, completas, correo ficticio, texto ajeno y reentrada por nivel tras corregir. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52235887051 aprobada con 700 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea adaptar el repaso de seguridad digital a la protección de códigos y verificación por canales oficiales sin solicitar datos. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Seguridad digital · base 8f9409a
7ac1379 reutiliza las pistas para repasar privacidad y canales oficiales. Pruebas de contradicción, datos sensibles, cambio de nivel y corrección. aed08cd restaura la prueba independiente de ahorro reemplazada al añadir la de seguridad. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52237109551 aprobada con 702 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea comprobar que la narración de seguridad solo lea contenido didáctico y se detenga al cambiar de perfil. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Privacidad del repaso narrado · base 2dc5d27
1fb6eb2 separa controles por perfil y curso aunque coincida el guion. Compose con voz simulada comprueba el cierre de audio, transcripción y ejemplo al cambiar de perfil, y excluye notas privadas del guion. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52238399038 aprobada con 703 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea extender el aislamiento de narración a la práctica activa y los resultados cuando coincidan los textos. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Audio de práctica por perfil · base 90838de
734d5e6 separa el audio inicial y de resultados por perfil y curso. El reto activo ya tenía aislamiento. Prueba Compose con voz simulada en las tres etapas. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52239790491 aprobada con 704 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea ofrecer transcripción del resultado en modalidad de voz y verificar las correcciones y el caso cotidiano. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Transcripción de resultados · base 68938ff
f2c6976 ofrece transcripción en modalidad de voz. Prueba Compose con voz simulada para resumen, correcciones, caso cotidiano, ocultación de la solución y cambio de perfil. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52241192976 aprobada con 705 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea verificar la continuidad del repaso entre presupuesto y ahorro desde resultados, incluida la velocidad de voz. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Continuidad de voz en finanzas · base 36b37e6
b4296a3 conserva la velocidad local por perfil cuando falta la preferencia compartida de LearnScreen. Prueba Compose con voz simulada desde resultados de presupuesto hasta ahorro a 0,8× y cambio de perfil. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52242571205 aprobada con 705 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea comprobar la restauración de la velocidad local al recrear la actividad con un perfil distinto. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Restauración de práctica por perfil · base fadbf64
42a4dd1 separa el estado de Compose por estudiante. StateRestorationTester simula la restauración del reto y velocidad del perfil original y el inicio de otro perfil sin la transcripción previa. Pasaron 44 pruebas locales de KALE y OpenMAIC. La CI 52243961110 falló con ClassFormatError. e377790 separa el contenedor del contenido. CI 52245788506 aprobada con 706 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea aislar la restauración del reto por curso conservando la velocidad del perfil. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Restauración por curso · base 19aebd6
7c520b4 mantiene la velocidad por perfil y separa los retos por curso. StateRestorationTester cambia de presupuesto a ahorro con una corrección abierta y comprueba el primer guion de ahorro a 1,15× con voz simulada. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52246777595 aprobada con 707 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea revisar el enlace desde el diagnóstico a la primera práctica recomendada de conocimientos para la vida y cubrir cualquier ruta pendiente. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Diagnóstico de situaciones · base 030d13f
a42b4a2 conecta las recomendaciones iniciales de presupuesto, ahorro y problemas cotidianos con SITUATION. Prueba la separación de APPLICATION para seguridad digital y el refuerzo tras dos dificultades. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52248333114 aprobada con 708 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea integrar en Inicio una sugerencia opcional de primera práctica desde el perfil confirmado cuando no haya historial ni repasos pendientes. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Primera práctica desde Inicio · base 5251beb
c961b29 propone problemas cotidianos con método de P1 confirmado si no hay práctica reciente, fechas ni simulacro guardado. Prueba integrada desde las once actividades hasta la práctica y comprobación de ausencia con repaso programado. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52249883818 aprobada con 709 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea comprobar que la sugerencia inicial se sustituye por el resultado y el próximo repaso al terminar la práctica sin reiniciar. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Inicio después de la primera práctica · base 60fd5df
b3c7343 y 49dff7b amplían la prueba integrada. El primer intento parcial ofrece refuerzo inmediato. Tras acertar ambos retos se programa el repaso para mañana. Se comprueban los registros en Room sin reiniciar. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52251204522 aprobada con 709 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea adaptar el refuerzo de problemas cotidianos según el concepto omitido en el reto abierto. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Repaso de problemas cotidianos · base d1a7b32
7c52e82 reutiliza la pista del reto abierto para elegir un ejemplo narrable sobre meta, opciones o revisión. Pruebas de respuestas parciales, completas, ajenas y correo ficticio, reentrada por nivel y corrección. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52252506291 aprobada con 711 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea adaptar el repaso de ciudadanía con ejemplos de participación y convivencia. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Refuerzo de ciudadanía · base d7cb151
1e4819c reutiliza las pistas y correcciones para seleccionar ejemplos narrables sobre escucha, derechos y acuerdos. Pruebas de contradicciones, respuestas parciales, correo ficticio, reentrada por nivel y retirada tras corregir. Pasaron 44 pruebas locales de KALE y OpenMAIC. CI 52253962945 aprobada con 713 JUnit y 44 Node sin fallos ni omisiones. Siguiente tarea adaptar el repaso de primeros auxilios a la seguridad de la escena y el aviso a emergencias con ejemplos ficticios. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Refuerzo de primeros auxilios · base f7be7d6
fba2355 incorpora ejemplos ficticios narrables sobre distancia segura, aviso a emergencias, ubicación y riesgos. Pruebas de respuestas parciales y contradictorias, correo ficticio y corrección por nivel en Compose. CI 52255494764 aprobada con 715 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de tools/kale-openmaic. Siguiente tarea cubrir expresiones condicionales de riesgo y distinguirlas de negativas seguras en el evaluador. Pendientes Android físico, voz real y TalkBack. Sin APK.

### Negaciones en primeros auxilios · base 5a3085e
1cf01c6 distingue cinco formas de acercarse al peligro de sus negativas con no, nunca y jamás. Detecta también la negativa a avisar. CI 52276214854 aprobada con 716 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Guía PRUEBA-AUDIO-PRIMEROS-AUXILIOS.md pendiente en Android físico con voz y TalkBack. Siguiente tarea comprobar que mencionar emergencias sin proponer pedir ayuda no baste para aprobar. Sin APK.

### Aviso en primeros auxilios · base 787351b
4afa495 exige una acción de aviso o petición de ayuda. Ocho casos cubren menciones, negativas y avisos explícitos. CI 52277773792 aprobada con 717 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Ampliada la guía de TalkBack, pendiente en Android físico con voz real. Siguiente tarea integrar la pista de aviso incompleto en una prueba de recorrido desde diagnóstico hasta repaso. Sin APK.

### Diagnóstico y repaso de primeros auxilios · base 86b8858
27a5d12 prueba con Compose y Room el diagnóstico, búsqueda desde Inicio, práctica completa, guardado y reapertura del ejemplo de llamada ante aviso incompleto. CI 52279337526 aprobada con 718 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Guía ampliada para Android físico, voz real y TalkBack pendientes. Siguiente tarea comprobar la persistencia del refuerzo tras cerrar y reabrir la app y su retirada al corregir el aviso. Sin APK.

### Persistencia del aviso · base a6ec94b
fd9c635 amplía la prueba integrada con dos reaperturas de Room y recreación del ViewModel. Se conserva la pista hasta corregir el aviso y luego solo queda la orientación general por otros errores. CI 52280801151 aprobada con 718 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendiente cierre de proceso real con voz y TalkBack en Android físico. Sin APK. Siguiente tarea conectar el repaso de conocimientos para la vida con la recomendación de juego educativo según los errores del último intento.

### Descanso opcional tras errores · base 38bdaf5
867dcd1 conecta los errores actuales de presupuesto, ahorro, ciudadanía, seguridad digital y primeros auxilios con memoria, patrones o lógica según la etapa y los desbloqueos. Sin sugerencia al acertar todo en estos cursos. CI 52282502103 aprobada con 719 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Siguiente tarea verificar en Compose la apertura y el retorno del juego sin duplicar la nota. Pendientes Android físico, voz y TalkBack. Sin APK.

### Retorno de Parejas · base 624a535
3614a29 amplía IntegratedProfileTest. Tras dos intentos de primeros auxilios, pausar y reanudar conserva la ficha, la nota y los registros completos sin duplicarlos, incluso al reabrir Room para consultar el historial. CI 52284096427 aprobada con 719 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz y TalkBack. Siguiente tarea integrar una explicación accesible de la recomendación de juego según la etapa fallada y comprobarla en Compose. Sin APK.

### Explicación de los descansos · base 4747124
af0beb3 muestra el reto pendiente, la actividad del juego y su carácter voluntario sin efecto en la nota. Pruebas para cinco juegos y verificación en Compose antes de abrir Parejas. CI 52285681560 aprobada con 720 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz y TalkBack. Siguiente tarea reutilizar la narración con velocidad del perfil para escuchar la explicación y detenerla al abrir el juego. Sin APK.

### Voz de las sugerencias de juego · base 17ba42a
2e7fd9b integra narración y transcripción con velocidad compartida. Compose con reproductor simulado comprueba 1,15×, parada al abrir Parejas y lectura al volver. CI 52287291705 aprobada con 720 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz real y TalkBack. Siguiente tarea coordinar la voz de resultados y sugerencias para impedir lecturas simultáneas. Sin APK.

### Coordinación de voz por intento · base 94eee88
f17057b detiene la lectura anterior al alternar entre resultado y sugerencia de juego. Compose con reproductor simulado verifica ambas direcciones y la interrupción del resultado al abrir Parejas. CI 52288842466 aprobada con 720 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz real y TalkBack. Siguiente tarea comprobar el cambio durante la preparación del motor y conservar cobertura de apertura directa desde la sugerencia. Sin APK.

### Cancelación durante la preparación de voz · base 9b31c31
e6b11f1 libera el control compartido al detener o pausar. Compose con reproductor simulado y NarrationStartup comprueba la cancelación al cambiar de lectura y abrir Parejas desde la sugerencia, con dos respuestas tardías en orden inverso. CI 52290335014 aprobada con 720 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz real y TalkBack. Siguiente tarea verificar la integración de la tienda con los descansos, conservando desbloqueos y saldo al volver de una partida. Sin APK.

### Tienda y descansos · base 0656f85
3d28aae aclara el acceso gratuito. Compose verifica el saldo, inventario y movimientos durante el descanso de primeros auxilios. En la sala de nivel 3 se comprueban los cinco accesos antes y después de una compra simulada, un único gasto y 7 Koins restantes al volver de Parejas. CI 52291978944 aprobada con 720 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz real y TalkBack. Siguiente tarea verificar el retorno de la tienda al juego con saldo insuficiente y sin movimientos nuevos. Sin APK.

### Saldo insuficiente al volver a Parejas · base 832f4b4
f71d56d muestra el saldo junto al faltante. Compose verifica que con un Koin menos se deshabilita Comprar, no aparece recibo y se conservan saldo, inventario, movimientos y ficha. CI 52293631675 aprobada con 721 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz y TalkBack. Siguiente tarea comprobar cambios de saldo con el detalle abierto y la transición al precio exacto sin compra automática. Sin APK.

### Saldo variable y precio exacto · base 204506b
1011ee6 muestra el saldo disponible y avisa si quedarían cero Koins. Compose verifica que el cambio de saldo habilita o bloquea la compra y solo la confirmación explícita solicita una operación. CI 52295280130 aprobada con 722 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz y TalkBack. Siguiente tarea verificar la actualización del inventario con confirmación abierta para impedir compras duplicadas de objetos únicos. Sin APK.

### Inventario actualizado durante la confirmación · base 3944524
210b982 prioriza el aviso de objeto único adquirido sobre el saldo insuficiente. Compose verifica que el inventario ajeno no bloquea la compra y que el propio mantiene el bloqueo incluso al recuperar saldo. CI 52296869414 aprobada con 723 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes Android físico, voz y TalkBack. Siguiente tarea comprobar la integración del inventario con la personalización de Mochi al equipar y reabrir el perfil. Sin APK.

### Personalización persistente de Mochi · base 9e70abd
7b3ede8 identifica el objeto al equipar o quitar. La prueba con dos reaperturas de Room comprueba cuatro categorías, retirada selectiva, aspecto inicial, saldo, cantidades y movimientos. CI 52298561250 aprobada con 723 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Guía PRUEBA-PERSONALIZACION-MOCHI.md pendiente en Android físico con TalkBack. Siguiente tarea comprobar el cambio entre dos accesorios desde la tienda y la actualización de la vista previa. Sin APK.

### Vista previa y accesorio equipado · base d7ed15a
af98a9a muestra el objeto en prueba y el actual. Compose verifica el intercambio entre gafas y brote en ambos sentidos, cierre sin equipar y conservación de la chaqueta con estado simulado. CI 52300071747 aprobada con 724 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Verificación visual y TalkBack en Android físico pendientes. Siguiente tarea verificar el intercambio desde el vestidor con persistencia en Room y retorno a la tienda. Sin APK.

### Vestidor y tienda tras reabrir Room · base 28c78ae
15d4b7f distingue la prueba del artículo en uso. La prueba Compose conecta el vestidor al repositorio, cambia brote por gafas, reabre Room y verifica el saldo y la opción Desequipar en la tienda. CI 52301815667 aprobada con 725 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Pendientes validación visual y TalkBack en Android físico. Siguiente tarea validar el recorrido con navegación real de PetWorldScreen y el inventario recargado desde Room. Sin APK.

### Navegación entre Habitación y Tienda · base 1915052
acfc9df conecta la prueba a PetWorldScreen y recarga el inventario desde Room con el detalle abierto. CI 52303485901 falló al buscar las gafas. 2abba1c distribuye las categorías en filas y comprueba la selección. CI 52304605000 aprobada con 725 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Quedan pendientes la validación visual y TalkBack en Android físico. La siguiente tarea es evitar que se ofrezca comprar un objeto ya equipado mientras llega el inventario, incluso con saldo suficiente. Sin APK.

### Protección durante la carga de inventario · base 23274e6
cd5bb49 usa el equipo activo del perfil para bloquear la recompra en Tienda y exige inventario real para desequipar. ShopGoalUiTest cubre saldo suficiente y confirmación abierta. CI 52328233447 agotó el tiempo en checkout y pasó al reintentar (725 JUnit, 0 fallos y 44 Node). También pasaron 44 Node locales. Siguiente tarea aplicar la protección al objetivo de Arcade y probar el aislamiento entre perfiles. Pendientes TalkBack y Android físico. Sin APK.

### Objetivos de Arcade por perfil · base de5ba46
43f221c conecta Mochi a ShopStock en Arcade. La prueba Compose cambia de perfil y vuelve con el mismo objetivo, saldo suficiente e inventario vacío. CI 52337146339 aprobada con 726 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron también 44 Node locales. Siguiente tarea comprobar el aislamiento de recibos con transacciones mezcladas de dos perfiles. Pendientes TalkBack y Android físico. Sin APK.

### Recibos recuperados en Arcade · base b47a075
2304a1f conserva el identificador de operación y recupera la referencia al artículo para gastos de Room. ShopGoalUiTest reabre Room y verifica el importe con movimientos mezclados de dos perfiles y dos artículos. CI 52339115289 aprobada con 727 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea verificar la referencia del artículo desde la creación del movimiento hasta la sincronización de la cartera. Pendientes TalkBack y Android físico. Sin APK.

### Recibo compartido entre SQLite y Android · base 3b426d4
46ba7d9 conserva createdAt en milisegundos al leer la cartera. El servicio local y ShopGoalUiTest verifican por separado el mismo recibo de lulo de 5 Koins, saldo 20, sin duplicar el cargo al reintentar. 36 pruebas locales de sincronización aprobadas. CI 52340795414 aprobada con 727 JUnit sin fallos, errores ni omisiones y 44 Node. Siguiente tarea probar KianiSyncClient con transporte de prueba y pérdida de respuesta antes de confirmar la operación. Sin conexión a producción ni APK.

### Reintento de compra tras perder la respuesta · base d66f0dd
3776527 guarda la cartera y cierra la compra o consumo en una transacción Room. KianiRoomSyncTest usa transporte simulado y dos reaperturas de Room para verificar el mismo identificador de compra, un cargo, una unidad, saldo 20 y rechazo de la respuesta antigua ante otra compra del mismo artículo. CI 52342510907 aprobada con 728 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 36 pruebas locales del servicio. Siguiente tarea probar el consumo interrumpido durante la descarga paginada de recibos y verificar que el efecto se aplica una vez. Sin producción ni APK.

### Consumo interrumpido de Mochi · base 4f6fdc6
9c90b4a exige un recibo único de la operación y del artículo. KianiRoomSyncTest interrumpe la última página con transporte simulado, rechaza recibos ausentes, duplicados o de otro producto y reanuda con el mismo identificador. Al volver a aplicar la cartera no se repite el efecto. CI 52344442490 aprobada con 728 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 36 pruebas locales del servicio. Siguiente tarea verificar el recorrido educativo desde una práctica evaluada hasta el saldo de Arcade, con reintento sin recompensa duplicada. Sin producción ni APK.

### De la práctica evaluada a Arcade · base 852c8cf
73ec9e3 muestra el tema y el importe de la última recompensa de práctica del perfil presente en el historial. ShopGoalUiTest conecta recordPractice, Room y PetWorldScreen. Verifica fallo sin premio, aprobación, reenvío tras reabrir Room y repaso con una sola recompensa y una lección. CI 52346205599 aprobada con 729 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron también 44 Node locales. Siguiente tarea conectar el resultado de Mochi Evaluador con el repaso adaptativo del tema fallado y probarlo desde la interfaz. Pendientes Android físico y TalkBack. Sin APK.

### Repaso de Mochi Evaluador · base aea6050
badcc13 conserva la guía de la evaluación actual y ofrece el procedimiento narrable del primer reto fallado si es numérico. No guarda la respuesta personal. VerifiedMathPracticeUiTest prueba Porcentajes, apertura y restauración de la ayuda sin crear otro intento y ocultación al iniciar la práctica. CI 52347970519 aprobada con 729 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea cubrir el segundo reto adaptativo cuando se acierta el primero y comprobar el cambio de curso durante la narración. Pendientes Android físico y TalkBack. Sin APK.

### Descuento y precio final · base ca25b4d
3694ed7 distingue el descuento del pago final en el segundo reto y descarta la coincidencia a mitad de precio. VerifiedMathPracticeUiTest verifica la pista, el cálculo y la detención del reproductor simulado al cambiar a Presupuesto. CI 52349813410 aprobada tras reintentar la descarga de Robolectric, 731 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea adaptar el repaso de fracciones a errores de denominador y verificar el cambio de estrategia. Pendientes Android físico y TalkBack. Sin APK.

### Fracciones equivalentes · base 107f3f7
378050b adapta cinco pistas del lector OpenMAIC al error elegido, sin cambiar la calificación. OpenMaicFractionLessonUiTest verifica el paso de 2/9 a 6/3, la restauración de la pista y su retirada al acertar 6/9. CI 52353194405 aprobada con 732 JUnit sin fallos, errores ni omisiones y 44 Node. También pasaron 44 Node locales. Siguiente tarea integrar la representación visual de partes iguales en el repaso del reto fallado y comprobar su accesibilidad. Pendientes Android físico y TalkBack. Sin APK.

### Hojas accesibles de fracciones · base 83b03d6
d964a4d integra tres comparaciones con trama y descripción narrable en el repaso de OpenMAIC. OpenMaicFractionLessonUiTest verifica 2/3 y 6/9, la superposición, restauración y región accesible de Compose. CI 52354994467 aprobada con 732 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Pendientes Android físico y TalkBack. Siguiente tarea probar el cambio de vista durante la narración para evitar que se siga leyendo una descripción anterior. Sin APK.

### Transcripción del repaso de fracciones · base 5286227
7b6f532 permite leer el concepto y la comparación con voz disponible. OpenMaicFractionLessonUiTest verifica con reproductor simulado que la descripción cambia al superponer y separar las hojas, la voz se detiene sin reinicio automático y se libera al ocultar el concepto. CI 52356655657 aprobada con 733 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Pendientes Android físico y TalkBack. Siguiente tarea revisar el enlace de los errores de la biblioteca de fracciones al itinerario de Mochi Profesor sin alterar las notas. Sin APK.

### Mochi Profesor y errores de fracciones · base 76e1de6
45d2c1a ofrece repaso guiado de los retos pendientes con pista y hojas específicas. OpenMaicFractionLessonUiTest verifica restauración, cambio a repaso independiente y regreso a Porcentajes sin registrar evaluación. CI 52358469968 aprobada tras reintentar la descarga de Robolectric con 734 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea extender el repaso guiado a ecuaciones reutilizando la balanza y los errores de despeje. Pendientes Android físico y TalkBack. Sin APK.

### Repaso guiado de ecuaciones · base d7dcdb9
371c287 añade seis pistas y abre el ejemplo de las entradas en el paso pertinente. TicketEquationUiTest verifica tres errores, la restauración del despeje y la corrección de los tres retos. CI 52361958473 aprobada con 735 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea comprobar la alternancia entre la voz del paso y del concepto y extender la guía a presupuesto personal. Pendientes Android físico y TalkBack. Sin APK.

### Presupuesto personal y audio de Mochi Profesor · base 1ff80e3
172317e añade seis pistas de presupuesto y reutiliza el reparto interactivo. OpenMaicBudgetUiTest verifica la restauración del saldo del ejemplo y la secuencia de reproducción y parada con voz simulada en presupuesto y ecuaciones. CI 52363743680 aprobada con 737 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea conectar el repaso guiado con las metas de ahorro y comprobar el último aporte parcial. Pendientes Android físico y TalkBack. Sin APK.

### Metas de ahorro · base 4716b80
15327c7 incorpora indicaciones según el error y permite comparar aportes de 30 y 20. OpenMaicBudgetUiTest verifica la restauración en la sexta semana, el aporte final de 10 y la alternancia de voz simulada. CI 52365712762 aprobada con 738 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea extender el repaso guiado a seguridad digital con decisiones simuladas. Pendientes Android físico y TalkBack. Sin APK.

### Seguridad digital · base cc7d3d9
2881a7c integra seis pistas y el caso de la beca en el repaso guiado. OpenMaicBudgetUiTest comprueba las decisiones, la restauración en el segundo paso y la alternancia de voz simulada. CI 52368980016 aprobada con 739 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea conectar el repaso de participación ciudadana con las tres decisiones del caso comunitario. Pendientes Android físico y TalkBack. Sin APK.

### Participación ciudadana · base bac6859
ac22c4b integra seis pistas y tres decisiones sobre la biblioteca. OpenMaicBudgetUiTest comprueba la restauración de la segunda decisión, la alternancia de voz simulada y la corrección del reto. CI 52370684521 aprobada con 740 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea integrar el caso de primeros auxilios en el repaso guiado. Pendientes Android físico y TalkBack. Sin APK.

### Primeros auxilios · base 324b5ce
30df434 incorpora seis pistas y dos decisiones sobre un cable caído. OpenMaicBudgetUiTest verifica la restauración de la advertencia, el bloqueo ante respuestas inseguras, la alternancia de voz simulada y la corrección. CI 52372433734 aprobada con 741 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas Node locales. Siguiente tarea integrar el ciclo del agua en el repaso guiado de ciencias. Pendientes Android físico y TalkBack. Sin APK.

### Ciclo del agua · base 02949d0
ef9a6e1 incorpora seis pistas y abre el cómic en el proceso que requiere repaso. OpenMaicBudgetUiTest comprueba el inicio en condensación, la restauración en precipitación, el reinicio en evaporación y la alternancia de voz simulada. CI 52382812041 aprobada con 742 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea integrar el repaso guiado de ecosistemas. Pendientes Android físico y TalkBack. Sin APK.

### Ecosistemas · base cc558dd
be6d91f incorpora seis pistas y abre la cadena alimentaria según el reto. OpenMaicBudgetUiTest comprueba el inicio en el ave, la explicación del calor, la restauración de la selección de la oruga y la alternancia de voz simulada. CI 52384375232 aprobada con 743 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea integrar el repaso guiado de idea principal. Pendientes Android físico y TalkBack. Sin APK.

### Idea principal · base b5b1a47
ab35a13 incorpora seis pistas y el relato narrado en el repaso del resumen. OpenMaicBudgetUiTest comprueba la restauración del comentario sobre la inferencia, la selección de evidencias y la alternancia de voz simulada. CI 52386202808 aprobada con 744 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea integrar el repaso guiado de resolución de problemas. Pendientes Android físico y TalkBack. Sin APK.

### Resolución de problemas · base 64a6cc4
60ce4de añade seis pistas y combina el coste del transbordo con retrasos. OpenMaicBudgetUiTest verifica la restauración de ambos ajustes, el límite de llegada estricto y la alternancia de voz simulada. CI 52387833729 aprobada con 745 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea comprobar la cobertura de errores en las once lecciones guiadas y conectar la recomendación de Mochi Evaluador con el repaso adecuado. Pendientes Android físico y TalkBack. Sin APK.

### Mochi Evaluador y Profesor · base 5e15901
2e9165c comparte la actividad recomendada del primer reto pendiente entre resultado narrado y repaso. Añade tres pistas de fracciones. LessonReviewHintsTest distingue las opciones erróneas de cada reto en once lecciones y verifica que se conserva la clave. OpenMaicBudgetUiTest comprueba la recomendación y su retirada. CI 52389543093 aprobada con 746 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea verificar el cambio de recomendación tras una corrección parcial con restauración y transcripción de audio. Pendientes Android físico y TalkBack. Sin APK.

### Transcripción del resultado y corrección parcial · base 94285ec
8e38162 permite leer el resultado aunque haya voz disponible. OpenMaicFractionLessonUiTest restaura la transcripción en tres resultados de ahorro, verifica el paso del reto 1 al 3 con la pista del último error y su retirada al completar la práctica. CI 52391225959 aprobada con 747 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea coordinar la reproducción del resumen y los repasos individuales para evitar voces simultáneas. Pendientes Android físico y TalkBack. Sin APK.

### Audio del resultado y repasos · base d2fc11f
244604c comparte NarrationGroup entre el resultado y las explicaciones individuales. OpenMaicBudgetUiTest verifica con voz simulada cada parada al alternar resumen, retos 1 y 3, resumen y entrada a Mochi Profesor. CI 52392872004 aprobada con 748 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea coordinar el audio de introducción y ejemplo interactivo en el lector. Pendientes Android físico y TalkBack. Sin APK.

### Audio de clase y ejemplos · base 0d79a62
858d88b coordina las narraciones de clase y ejemplos de once lecciones y separa los controles guiados de ahorro y rutas. Tras dos fallos en CI 52394564469, 3b21786 corrige la pulsación del botón fijo en las pruebas. OpenMaicBudgetUiTest confirma con voz simulada la alternancia y parada en fracciones y rutas. CI 52395628089 aprobada con 750 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea coordinar la narración de pistas y retos al reintentar sin profesor. Pendientes Android físico y TalkBack. Sin APK.

### Pistas en reintentos independientes · base 0e72b50
fbbd337 añade voz opcional sin perder la lectura silenciosa. OpenMaicBudgetUiTest verifica con voz simulada la velocidad compartida, la alternancia pista y reto y la parada al comprobar la respuesta. CI 52397799027 aprobada con 751 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea comprobar la continuidad del repaso de retos pendientes al salir y volver desde la ruta de aprendizaje. Pendientes Android físico y TalkBack. Sin APK.

### Continuidad de repasos en la ruta · base 0fadb7b
67a99b2 conserva el resumen pendiente en el estado guardado de Compose y permite descartarlo. VerifiedMathPracticeUiTest comprueba retorno y restauración, corrección parcial, reintento solo del tercer reto y reinicio tras resolverlo sin registrar nota. CI 52399392010 aprobada con 752 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea extender la continuidad a la biblioteca de DiagnosticBankLab y probar el descarte explícito. Pendientes Android físico y TalkBack. Sin APK.

### Continuidad en la biblioteca · base b671311
c9fc18d conserva por lección el estado de Compose al volver al catálogo. ComicCompletionUiTest comprueba restauración, descarte de ahorro y continuidad del segundo reto de fracciones. CI 52400935291 aprobada con 753 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea indicar en las tarjetas de biblioteca qué prácticas se pueden reanudar y comprobar que el indicador se retira al completar o descartar. Pendientes Android físico y TalkBack. Sin APK.

### Indicadores de biblioteca · base 03e4fb1
b8f4529 muestra el reto en curso, el repaso pausado o la cantidad de pendientes. ComicCompletionUiTest verifica las tarjetas tras restauración, descarte de ahorro y finalización de fracciones. CI 52402533799 aprobada con 753 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea ofrecer un filtro para reanudar prácticas pendientes en el catálogo y verificar que se restablece al terminar la última. Pendientes Android físico y TalkBack. Sin APK.

### Filtro de pendientes · base e0436e8
5d4f4ce añade Solo pendientes y su contador. ComicCompletionUiTest comprueba la selección tras restaurar, el cambio de dos pendientes a una al descartar ahorro y el regreso al catálogo tras completar fracciones. CI 52404014576 aprobada con 753 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea verificar la continuidad del filtro al cerrar y reabrir la biblioteca desde Aprender y el aislamiento entre perfiles. Pendientes Android físico y TalkBack. Sin APK.

### Reapertura desde Aprender · base ca4ba24
4740f53 conserva la biblioteca en el estado de Compose por perfil y grado. Cerrar biblioteca conserva Solo pendientes y Volver elimina el filtro. KaleTopicPracticeUiTest verifica reapertura tras restauración, reanudación de ahorro y aislamiento al cambiar grado o perfil. CI 52405672618 aprobada con 754 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Siguiente tarea comprobar el retorno desde la práctica con Mochi y el simulacro a los repasos pendientes. Pendientes Android físico y TalkBack. Sin APK.

### Retorno a repasos · base 16c4dd3
7de66ed activa Solo pendientes al salir con errores hacia Mochi o un simulacro. Tras el fallo de CI 52407248304, af56e97 corrige la interacción con botones fijos en la prueba. CI 52408317950 aprobada con 755 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Se verificó restaurar el simulacro, volver de Mochi y corregir el único error de ecuaciones. Siguiente tarea verificar que al corregir una clase se conserva otra pendiente tras esos saltos. Pendientes Android físico y TalkBack. Sin APK.

### Última clase pendiente · base 7b2735d
d753206 añade Retomar en DiagnosticBankLab.kt cuando queda una sola clase filtrada. KaleTopicPracticeUiTest.kt verifica que tras pasar por simulacro y Mochi, corregir ecuaciones y restaurar la pantalla, ahorro conserva el segundo reto. CI 52410157598 aprobada con 756 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 43 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea conectar la recomendación de Mochi Profesor con el progreso pendiente de la clase recomendada desde Aprender.

### Clase recomendada pendiente · base b60c6d4
641b819 conecta LearnScreen.kt y DiagnosticBankLab.kt para retomar desde Aprender la clase pendiente asociada a la recomendación sin sustituir la práctica nueva. KaleTopicPracticeUiTest.kt verifica porcentajes, restauración, segundo reto de fracciones y retorno al catálogo. CI 52411637201 aprobada con 757 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md incluye el paso 44 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea mostrar el título de la clase vinculada y comprobar el cambio de recomendación al superar el tema con otra clase pausada.

### Cambio de recomendación · base bb98962
6b4e8a7 muestra título y progreso en LearnScreen.kt. KaleTopicPracticeUiTest.kt verifica el cambio de ecosistema a fracciones al superar ciclo del agua, conserva ambos retos y oculta el acceso al superar porcentajes. CI 52412965043 aprobada con 757 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge pasos 44 y 45 pendientes en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar la integración del repaso recomendado con la agenda de recuperación espaciada y evitar duplicar actividades ya completadas.

### Recomendación en la agenda · base 01deca9
97245c0 integra la orientación en LearnScreen.kt cuando coincide con un repaso vencido. Conserva la práctica libre. KaleTopicPracticeUiTest.kt comprueba dos repasos del mismo día, una sola escritura de porcentajes y el paso de la orientación a ciclo del agua al actualizar la evidencia simulada. CI 52414486115 aprobada con 757 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 46 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar que retomar una clase pausada desde la agenda conserva la fecha hasta completar la evaluación y no concede recompensas por lectura.

### Clase y evaluación desde la agenda · base 68d6efd
6a04794 añade aviso en LearnScreen.kt. KaleTopicPracticeUiTest.kt verifica restauración y finalización de fracciones sin cambiar fecha ni registrar evidencia, seguida de una sola escritura y tres días de intervalo tras evaluar porcentajes. CI 52415958084 aprobada en intento 2 con 758 JUnit y 44 Node sin fallos ni omisiones. El fallo inicial en libraryAndPracticeDraftStayWithinOneProfile (InlineClassHelper.kt:36) no se reprodujo sin cambios. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md incluye el paso 47 pendiente para Android físico, TalkBack y saldo real. Sin APK. Siguiente tarea probar la integración con el registro local de recompensas y el saldo de tienda sin simular la escritura de evidencia.

### Agenda y saldo local · base b7c0687
eb25714 sustituye la escritura simulada en KaleTopicPracticeUiTest.kt por KianiEducationRepository con Room en memoria. Una lección de ecuaciones genera saldo positivo. Retomar y completar fracciones conserva el historial y la fecha. Evaluar porcentajes guarda un único resultado nuevo de 2/2 y reprograma a tres días. Ambas rutas conservan cartera y movimientos. CI 52418774944 aprobada con 758 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 48 para Android físico y TalkBack. Sin APK. Siguiente tarea verificar desde la interfaz de tienda una compra con esos Koins y comprobar el saldo y el inventario al reabrir.

### Compra con recompensa local · base 10e96a5
18df3e8 muestra existencias de consumibles en PetWorldScreen.kt. ShopGoalUiTest.kt compra fruta desde la interfaz con la recompensa de ecuaciones y comprueba un único gasto de 5 Koins, saldo y una unidad al reabrir Room en disco y recrear la tienda. CI 52420134737 aprobada con 759 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 49 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar que alimentar a Mochi con la fruta comprada descuenta una sola unidad y conserva el saldo tras reabrir.

### Alimentación desde Casa · base 720581b
1e76690 añade alimento, mascota y cantidad a la descripción accesible de Dar en PetWorldScreen.kt. ShopGoalUiTest.kt compra una fruta, reabre Room en disco, alimenta a Mochi desde Casa y reabre Room otra vez. Verifica inventario vacío, XP persistida, saldo y movimientos sin cambios tras el consumo. CI 52421345213 aprobada con 759 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 50 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea integrar y comprobar el uso de juguetes reutilizables desde la sala de juegos sin descontarlos del inventario.

### Cubo reutilizable · base d6bf964
d78265e conecta PetWorldScreen.kt con play_toy y actualiza ShopCatalog.kt según MochiPetEngine. ShopGoalUiTest.kt compra el cubo mediante el repositorio, excluye existencias ajenas o agotadas y prueba dos usos desde la interfaz. Al reabrir Room tras cada uso conserva cartera, movimientos e inventario y suma 15 XP por uso. CI 52422790655 aprobada con 760 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 51 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar la entrega de regalos desde el inventario, con consumo único y cambios persistentes de afecto.

### Regalos en Casa · base 8114d2f
e2f1da6 conecta PetWorldScreen.kt con give_gift y confirma antes de gastar una unidad. ShopGoalUiTest.kt compra dos cajas mediante el repositorio, cancela una entrega y confirma otra desde Casa. Tras reabrir Room queda una caja, un regalo registrado y el afecto actualizado hasta el límite de 100, sin cargos adicionales. CI 52424216866 aprobada con 761 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 52 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar que equipar y retirar un accesorio desde la tienda conserva inventario y saldo tras reabrir Room.

### Accesorios en la tienda · base 823b414
0520ef8 distingue Equipado y Tuyo en PetWorldScreen.kt. ShopGoalUiTest.kt compra el brote mediante el repositorio, lo equipa y lo retira desde la tienda. Reabre Room en disco y recrea la tienda tras cada cambio. Verifica estado del accesorio, inventario, saldo y movimientos. CI 52425577236 aprobada con 762 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 53 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar el cambio de accesorio desde el armario y su reflejo en la tienda sin afectar otras categorías.

### Cambio de accesorio en el vestidor · base 02309e0
4f08906 identifica la sustitución en PetWorldScreen.kt. ShopGoalUiTest.kt comprueba cancelar la prueba, cambiar el brote por gafas, conservar la chaqueta y recuperar cartera e inventario al reabrir Room. CI 52426850450 aprobada tras reintentar únicamente firestore-revocation por cancelación durante checkout. Pasaron 762 JUnit y 44 Node en CI y 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 54 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar que la vista previa del vestidor se descarta al cambiar de perfil y al perder la propiedad del artículo.

### Vista previa por perfil · base 3c0c4de
0f2ae68 aísla el vestidor en PetWorldScreen.kt y cierra la vista previa al perder un artículo. ShopGoalUiTest.kt verifica restauración, retirada, reposición sin reapertura, cambio de perfil y prueba sin permiso de equipar. CI 52429450384 aprobada con 763 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 55 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea revisar la integración del diagnóstico con la selección de metodologías de KALE para perfiles adultos y comprobar un recorrido pendiente del plan rector.

### Diagnóstico y métodos KALE · base a09080a
28eaf7b comparte la correspondencia de preferencias de Recommendations.kt con KaleVerifiedPractice.kt. Una coincidencia única desempata métodos con evidencia de la habilidad. ProfileEngineTest.kt recorre diagnósticos autodidactas y comprueba proyectos frente a problemas en presupuesto, ahorro y resolución de problemas, preferencias ambiguas, falta de evidencia y exclusión de proyectos en ecuaciones. CI 52430985536 aprobada con 764 JUnit y 44 Node sin fallos ni omisiones. Pasaron 44 Node locales. El motor probado usa nivel educativo, sin verificar edad. PRUEBA-PERSONALIZACION-MOCHI.md recoge el paso 56 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar en la interfaz que la recomendación del diagnóstico confirmado en Room llega a la primera práctica y respeta la elección manual.

### Primera práctica desde Room · base e0c609a
8db1f63 explica el origen de la sugerencia en LearnScreen. La CI 52432389336 detectó que la prueba esperaba siempre 12 preguntas. a0dd014 sigue el final adaptativo. KaleTopicPracticeUiTest confirma que al reabrir Room se propone proyectos en presupuesto, se conserva Experiencial al restaurar la pantalla y se recuperan método y aviso al volver al modo automático. CI 52433268761 aprobada con 765 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. PRUEBA-PERSONALIZACION-MOCHI.md paso 57 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar la transición del aviso del diagnóstico al del primer resultado guardado al volver a presupuesto.

### Primer resultado de presupuesto · base 4986957
4ca28af adapta el aviso al método de repaso. KaleTopicPracticeUiTest guarda 1/3 mediante recordVerified en Room, recarga las evaluaciones y recrea la pantalla. Comprueba que dominio sustituye a proyectos y desaparece el aviso del diagnóstico. CI 52434781145 aprobada con 765 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 58 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar el recorrido desde el envío de respuestas en pantalla hasta la agenda de repaso para recuperación activa y repetición espaciada.

### Agenda desde la práctica breve · base 2381d61
e32cee0 explica cuándo se programa el primer repaso. KaleTopicPracticeUiTest responde en pantalla y guarda en Room. Con 1/2 comprueba reintento sin fecha y recuperación activa al volver. Con 2/2 verifica la agenda de mañana antes de ahorro y repetición espaciada. CI 52436095354 aprobada con 766 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 59 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar si el método sugerido al finalizar coincide con el que KALE selecciona al reabrir tras varios intentos.

### Método automático al volver · base cb627f0
25c4839 distingue el consejo inmediato del método basado en historial en Aprender. Solo anuncia este último cuando el identificador del resultado guardado coincide con el último del tema y perfil. KaleTopicPracticeUiTest verifica en Room que 1/2 seguido de 2/2 mantiene recuperación en el cierre y al volver, sin sugerencia local contradictoria. CI 52437408237 aprobada con 767 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 60 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar el acceso desde Inicio y un guardado con actualización tardía del historial.

### Repaso guardado en Inicio · base a093df9
ad636fa comparte la selección del último resultado válido entre Inicio y Aprender. El cierre distingue el método fijado tras el simulacro. KaleTopicPracticeUiTest comprueba la espera del historial tras la confirmación, descarta un intento anterior y otro perfil, y muestra recuperación al llegar la fila correcta de Room sin otro envío. CI 52440026548 aprobada con 767 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 61 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar el paso desde una lección OpenMAIC de Inicio a la práctica con Mochi y la conservación del punto de lectura.

### Lecciones pendientes en Inicio · base 4f27bc5
6c292af permite reanudar lecciones por perfil y nivel aunque cambie el tema recomendado. KaleTopicPracticeUiTest verifica la solicitud de práctica de ecuaciones, cambio de historial, restauración de pantalla y descarte de retos pendientes. CI 52450342441 aprobada con 768 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 62 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar la reanudación mediante navegación real entre pestañas y completar el refuerzo con Mochi Profesor.

### Refuerzo entre pestañas · base 18208c1
5e4b6ab identifica el repaso guiado y el número de reto. IntegratedProfileTest recorre Inicio y Aprender en Compose, retoma el error de ecuaciones con Mochi Profesor, lo corrige y verifica que desaparece el acceso y sigue una sola evaluación en Room. ComicCompletionUiTest cubre la etiqueta en fracciones. CI 52451656402 aprobada con 768 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 63 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar la continuidad del repaso programado del ciclo del agua cuando cambia la fecha de la agenda.

### Agenda y ciclo del agua · base 3523eaf
15acfb7 observa las fechas del perfil en Inicio y Aprender. KaleTopicPracticeUiTest verifica en Inicio que la pista se conserva en la misma sesión, el lector se cierra al aplazar y la pista no reaparece al restablecer la fecha. CI 52453009488 aprobada con 769 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 64 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar la actualización en Aprender con varios temas y fechas de otro perfil.

### Agenda de Aprender por perfil · base 0465930
2ac781f resume los pendientes de varias fechas. KaleTopicPracticeUiTest verifica la agrupación en vivo de presupuesto y ahorro, el cambio al perfil con agua y la eliminación de una fecha del perfil inactivo. CI 52454186424 aprobada con 770 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 65 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea contrastar la metodología de KALE con el formato multimedia del primer repaso de OpenMAIC cuando cambia el nivel educativo.

### Formato del lector por nivel · base 0fb87d9
7d43cea conecta OfflineLessonReader con KaleMediaPlanner y muestra el formato de lectura o audio. KaleTopicPracticeUiTest usa recomendaciones simuladas para comprobar la preferencia por ejemplos en décimo, el cambio a lectura en otro nivel y el ajuste manual. CI 52455595698 aprobada con 770 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 66 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea comprobar la recomendación multimedia desde un diagnóstico confirmado en Room hasta el lector de OpenMAIC.

### Del diagnóstico al lector · base 7a57c90
1e6c6a7 permite restaurar el orden recomendado por Mochi. KaleTopicPracticeUiTest confirma la preferencia por ejemplos, reabre Room y consulta el perfil desde Inicio con un resultado de agua de prueba. Comprueba el cambio a lectura, la recreación de pantalla y el regreso al ejemplo. CI 52456904204 aprobada con 771 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 67 pendiente en Android físico y TalkBack. Sin APK. Siguiente tarea verificar la combinación de voz y ejemplo en el lector, incluida la correspondencia entre el orden visible y la transcripción.

### Transcripción de la clase · base 453a0b8
bbca242 ofrece la transcripción aun con voz disponible. NarrationFallbackUiTest compara el orden visible en fracciones con la transcripción y el guion enviado al reproductor de prueba antes y después de invertir y restaurar el orden. CI 52458122196 aprobada con 772 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Audio real y TalkBack pendientes en Android físico, paso 68. Sin APK. Siguiente tarea comprobar la transición de la narración de la clase a la explicación interactiva de fracciones y el control de velocidad compartido.

### Velocidad compartida en fracciones · base 675969f
49f5d9e detiene la voz del grupo al cambiar la velocidad desde otro control. NarrationFallbackUiTest verifica con reproductor simulado el cambio a 1,15×, la alternancia entre clase y arepa y la actualización del guion al dividir en cuartos. CI 52459484170 aprobada con 773 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Audio real y TalkBack pendientes en Android físico, paso 69. Sin APK. Siguiente tarea comprobar si la narración de Mochi Profesor durante el refuerzo se detiene al pasar del ejemplo al reto.

### Voz durante el refuerzo · base a91b079
093c730 detiene la narración al alternar el concepto o elegir respuesta. NarrationFallbackUiTest verifica con reproductor simulado que ocultar el ejemplo de ecuaciones detiene su voz, seleccionar la respuesta detiene la del reto y el refuerzo termina con 1/1. CI 52460776314 aprobada con 774 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Audio real y TalkBack pendientes en Android físico, paso 70. Sin APK. Siguiente tarea verificar que Mochi Evaluador mantiene separados los resultados de refuerzo y de la evaluación al reanudar tras una interrupción.

### Evaluación y refuerzo interrumpido · base ef457df
4232d1c separa la primera ronda del repaso en pantalla y guion. IntegratedProfileTest verifica 2/3 y 1/1 al reanudar ecuaciones y compara los registros completos de evaluación en Room antes y después. LessonSpeechTest comprueba varias rondas en el catálogo. CI 52462065613 aprobada con 774 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 71 pendiente en Android físico con TalkBack. Sin APK. Siguiente tarea comprobar el saldo y la ausencia de recompensas duplicadas al repetir un refuerzo desde una actividad de la tienda.

### Koins tras una compra · base c489089
30655c7 distingue el reenvío de un intento del repaso de un tema previamente recompensado. Tras el fallo de CI 52463421677 por comparar toda la billetera, 9207014 comprueba por separado la XP y la conservación de saldo, inventario y movimientos tras comprar un lulo y reabrir Room. CI 52464483983 aprobada con 774 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 72 pendiente en Android físico con TalkBack. Sin APK. Siguiente tarea verificar los mensajes de recompensa en pantalla de Mochi Evaluador al aprobar por primera vez y al repetir el tema.

### Narración de recompensas · base ab9c924
f9adba3 comparte el aviso visible de Koins con la narración de la lección. NarrationFallbackUiTest comprueba en Compose la primera aprobación y el repaso con resultados simulados y reproductor de prueba. CI 52466282048 aprobada con 775 JUnit sin fallos, errores ni omisiones. 44 Node locales aprobadas. Pendiente paso 73 con voz real en Android. Sin APK. Siguiente tarea conectar la comprobación de mensajes con resultados reales de Room y cubrir el reenvío sin XP.

### Repaso después de la compra · base 7fec2be
851434b consulta la recompensa previa aun si falla el repaso y aclara que reenviar el intento conserva la experiencia. ShopGoalUiTest verifica el guion con resultados de Room al aprobar, reenviar y repasar con y sin aciertos tras comprar y reabrir. CI 52467553596 aprobada con 775 JUnit sin fallos, errores ni omisiones y 44 Node. También pasaron 44 Node locales. Paso 74 pendiente en Android físico. Sin APK. Siguiente tarea verificar el mensaje y la acreditación al pasar de un primer intento fallido a la primera aprobación.

### Meta de aprobación según el perfil · base 9b89d3b
2d1df06 calcula los aciertos mínimos con la misma escala que la nota. ShopGoalUiTest verifica en Room 1/3 sin premio, guion con meta 2/3, primera aprobación con 2/3, XP y un solo ingreso, compra y reenvío. CI 52469035160 aprobada con 775 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 75 pendiente en Android físico. Sin APK. Siguiente tarea comprobar el cambio de nota mínima desde el perfil y conservar la evaluación histórica al reanudar.

### Aprobación histórica · base b113497
529d5b9 conserva el estado registrado en las insignias de progreso, lecciones y minijuegos. ShopGoalUiTest comprueba en Room el cambio de mínimo 3 a 4 y vuelta a 3 con 2/3 y saldo intacto. NarrationFallbackUiTest verifica en Compose el estado accesible de una aprobación anterior. CI 52470482151 aprobada con 775 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 76 pendiente con TalkBack físico. Sin APK. Siguiente tarea verificar la vista de historial con dos notas iguales y estados distintos y su lectura accesible.

### Historial accesible · base 8c62598
8ee2e8f muestra el resultado original en texto y agrupa cada fila para accesibilidad. KianiNavigationAndStateTest verifica dos notas de 3.3 con decisiones distintas en Progreso. CI 52471842716 aprobada con 776 JUnit sin fallos, errores ni omisiones y 44 Node. También pasaron 44 Node locales. Paso 77 pendiente con TalkBack físico. Sin APK. Siguiente tarea permitir consultar intentos anteriores al límite visible de ocho en Progreso y comprobar la navegación.

### Historial paginado · base 842c07f
461f7b4 permite recorrer todas las evaluaciones académicas disponibles en páginas de ocho. KianiNavigationAndStateTest verifica tres páginas con 17 registros, límites, retroceso y exclusión de otro perfil y de prácticas verificadas. CI 52473217665 aprobada con 777 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 78 pendiente con TalkBack físico. Sin APK. Siguiente tarea integrar en Progreso el acceso al refuerzo de un tema pendiente desde su historial usando la ruta de práctica existente.

### Refuerzo desde el historial · base 122372e
9adda0f conecta las evaluaciones académicas pendientes con onOpenPractice para temas del catálogo sin aprobación del perfil. KianiNavigationAndStateTest verifica el envío de equations desde la segunda página, una aprobación en otra página, otro perfil y tema desconocido. CI 52474746441 aprobada con 778 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 79 pendiente en Android físico. Sin APK. Siguiente tarea probar la navegación completa desde Progreso hasta la práctica en Aprender y el regreso al historial.

### Regreso al historial tras el refuerzo · base faa9bf9
4705e59 y 9376718 muestran la última práctica del tema junto a la nota académica. IntegratedProfileTest reabre Room, inicia ecuaciones desde la segunda página, completa dos retos, vuelve desde Perfil y verifica 2/2 y las nueve notas intactas. CI 52476258938 aprobada con 779 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 80 pendiente en Android físico. Sin APK. Siguiente tarea conectar el resultado parcial del refuerzo con la recomendación de Mochi Profesor para el siguiente intento.

### Guía tras un refuerzo parcial · base a660d9e
9b73c4c reutiliza guidanceFor de Aprender en el historial. KianiNavigationAndStateTest comprueba el perfil, el tema y la retirada del consejo tras un resultado perfecto. CI 52477537254 aprobada al repetir el trabajo fallido sin cambios, con 780 JUnit sin fallos, errores ni omisiones y 44 Node. El primer intento agotó la espera en pendingClassicAnswersTakePriorityAndNewAttemptNeverDeletesClassicResult. Pasaron 44 Node locales. Paso 81 pendiente en Android físico. Sin APK. Siguiente tarea investigar la espera intermitente al reanudar el diagnóstico clásico y verificar la conservación de respuestas.

### Reanudación del diagnóstico clásico · base 5543d93
c40ed24 ajusta solo IntegratedProfileTest. Espera cada pregunta y el análisis final, comprueba doble envío, respuestas exactas tras reabrir Room y limpieza del borrador al finalizar. CI 52480549292 aprobada al primer intento con 780 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Causa del timeout previo sin confirmar. Paso 82 pendiente en Android físico. Sin APK. Siguiente tarea comprobar recuperación ante fallo de guardado del diagnóstico sin perder la respuesta ni el progreso anterior.

### Reintento de escritura del diagnóstico · base b1792a9
60ed5e8 mantiene la opción pendiente en memoria hasta guardar. Tras el fallo de desplazamiento en CI 52493238226, c860983 permite desplazar el panel de error. IntegratedProfileTest fuerza un fallo SQLite, valida el borrador previo, pulsa Volver a intentar y verifica las respuestas al reabrir Room. CI 52494593847 aprobada con 780 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 83 pendiente en Android físico. Sin APK. Siguiente tarea verificar el reintento del análisis final cuando falla su escritura después de guardar la última respuesta.

### Recuperación del análisis final · base 938eb6c
0896250 distingue el fallo de escritura del análisis del de una respuesta. IntegratedProfileTest fuerza la reversión de la inserción SQLite, verifica respuestas completas y perfil sin finalizar, pulsa Volver a intentar y comprueba el análisis, las respuestas idénticas y la limpieza del borrador. CI 52496398022 aprobada con 780 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 84 pendiente en Android físico. Sin APK. Siguiente tarea recuperar la pantalla si falla la recarga del perfil después de confirmar la transacción del análisis, sin reiniciar preguntas.

### Recarga del perfil tras guardar el análisis · base fb57483
cc9c3a8 reintenta solo la lectura del perfil tras confirmar la escritura. IntegratedProfileTest simula el fallo de lectura, comprueba el borrador vacío, pulsa Volver a intentar y verifica el registro intacto y la navegación a Inicio. CI 52498126896 aprobada con 780 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 85 pendiente en Android físico. Sin APK. Siguiente tarea verificar el uso de las preferencias del diagnóstico en la selección inicial de metodología KALE para la primera práctica.

### Selección inicial de KALE · base 50ad9a4
7e75971 expone en el selector el origen de la elección y el formato recomendado. KaleTopicPracticeUiTest compara la semántica con el formato visible en proyectos según diagnóstico confirmado, elección experiencial, restauración, vuelta al automático y dominio tras evidencia. CI 52501415210 aprobada con 780 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 86 pendiente con TalkBack físico. Sin APK. Siguiente tarea explicar al estudiante la alternativa de KALE cuando el método sugerido requiere recursos no disponibles para el tema.

### Alternativa de KALE por recursos ausentes · base 55fa486
b346efc explica la selección de Microaprendizaje cuando faltan viñetas o proyectos. KaleTopicPracticeUiTest verifica ambos motivos, elección manual, retorno automático y recomendación directa sin aviso. CI 52503002002 aprobada con 781 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 87 pendiente con TalkBack físico. Sin APK. Siguiente tarea ampliar el método por proyectos a ecuaciones mediante una actividad de presupuesto con incógnita y comprobación del resultado.

### Proyecto de ecuaciones · base d4c6159
2b73598 incorpora una cotización opcional sin nota para resolver 3x + 5 = 35. KaleTopicPracticeUiTest comprueba saldo, exceso, ajuste exacto y retirada del resultado al editar. CI 52504757731 aprobada con 782 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 88 pendiente con TalkBack físico. Sin APK. Siguiente tarea conservar la cotización al girar la pantalla y verificar su aislamiento al cambiar de práctica.

### Restauración de la cotización · base cea4f12
d7e45f8 conserva el precio y la comprobación por perfil, curso e intento. StateRestorationTester verifica restauración antes y después del cálculo y limpieza al cambiar de perfil. CI 52506230690 aprobada con 783 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 89 pendiente en Android físico con TalkBack. Sin APK. Siguiente tarea incorporar un proyecto de comprensión lectora para contrastar datos explícitos e inferencias en un aviso escolar.

### Proyecto de lectura crítica · base 1f8f07f
50375f8 integra el aviso escolar con tres clasificaciones opcionales. KaleTopicPracticeUiTest verifica corrección, restauración, avance y reinicio. CI 52507825063 aprobada con 784 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 90 pendiente con TalkBack físico. Sin APK. Siguiente tarea incorporar un proyecto de seguridad digital para verificar un aviso escolar por un canal independiente sin introducir datos personales.

### Proyecto de seguridad digital · base 8da42ca
62a2bf7 integra una simulación de verificación independiente y aviso al grupo sin texto libre. KaleTopicPracticeUiTest verifica ambas correcciones, restauración, guía y reinicio. CI 52509537082 aprobada con 785 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 91 pendiente con TalkBack físico. Sin APK. Siguiente tarea incorporar un proyecto de ciudadanía para construir un acuerdo ante un desacuerdo escolar.

### Proyecto de ciudadanía · base 525822b
6bdb29d incorpora diálogo y reparto de una sala de ensayo. KaleTopicPracticeUiTest verifica pistas, dos acuerdos válidos, restauración, edición y reinicio. CI 52511113125 aprobada con 786 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 92 pendiente con TalkBack físico. Sin APK. Siguiente tarea incorporar un proyecto de primeros auxilios para practicar cómo pedir ayuda desde un lugar seguro sin llamadas ni datos reales.

### Proyecto de primeros auxilios · base 3eb3201
5f03e56 simula pedir ayuda sin llamadas ni texto libre. KaleTopicPracticeUiTest verifica seguridad, ubicación, observaciones, restauración, resumen y reinicio. CI 52512715764 aprobada con 787 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 93 pendiente con TalkBack físico. Sin APK. Siguiente tarea completar el décimo tema por proyectos con una actividad de condensación en el ciclo del agua y actualizar la prueba de alternativas para conservar la cobertura de viñetas ausentes.

### Condensación y proyectos en diez temas · base 0f01098
e26bee7 integra la comparación a 8 y 20 °C. KaleMethodTest verifica disponibilidad y consigna en cada tema. KaleTopicPracticeUiTest cubre ambas predicciones, comparación, restauración, reinicio y alternativa visual sin viñetas. CI 52514340667 aprobada con 788 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 94 pendiente con TalkBack físico. Sin APK. Siguiente tarea integrar en Mochi Profesor una explicación guiada según la predicción inicial de condensación, sin alterar la evaluación.

### Mochi Profesor y condensación · base 211e4fb
e0e3c90 adapta el repaso a ambas predicciones mediante RetryExample con narración y transcripción. KaleTopicPracticeUiTest verifica preguntas, explicaciones, restauración y cierre. CI 52515908991 aprobada con 788 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 95 pendiente con audio y TalkBack físicos. Sin APK. Siguiente tarea coordinar el audio de la simulación y el ejemplo principal para evitar narraciones simultáneas y verificar el cambio de transcripción.

### Narración coordinada en condensación · base 179f7a7
e3f271a comparte NarrationGroup entre explicación inicial y repaso. KaleTopicPracticeUiTest verifica con reproductores simulados el relevo en ambos sentidos, los dos textos de transcripción y la parada al cambiar predicción. CI 52517599444 aprobada con 789 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 96 pendiente con audio físico. Sin APK. Siguiente tarea incorporar narración y transcripción de los resultados comparados de ambos vasos con el mismo grupo de voz.

### Comparación narrada de los vasos · base 53fdca5
46d180d añade narración y transcripción en el orden elegido con velocidad y grupo de voz compartidos. KaleTopicPracticeUiTest verifica ambos órdenes, transcripción, relevo y parada con reproductores simulados. CI 52519232747 aprobada con 789 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 97 pendiente con audio físico. Sin APK. Siguiente tarea extender la narración coordinada al aviso final del proyecto de primeros auxilios, sin incluir datos personales.

### Resultados narrados de conocimientos para la vida · base 8091b59
9b17a8f comparte ProjectSummary, velocidad y grupo de voz en primeros auxilios, seguridad digital y ciudadanía. KaleTopicPracticeUiTest comprueba controles y transcripciones de los tres proyectos y ambos repartos de tiempo. CI 52520924769 aprobada con 789 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 98 pendiente con audio físico. Sin APK. Siguiente tarea integrar un simulador de ahorro para calcular aportes y comprobar la meta con importes ficticios, sin guardar datos financieros.

### Simulador de ahorro · base 7837315
fc4fe80 integra tres semanas de aportes ficticios editables, metas y balance narrado. KaleTopicPracticeUiTest verifica déficit, edición tras restaurar, acumulado, meta exacta, excedente, transcripción y reinicio. CI 52522624239 aprobada con 790 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 99 pendiente con audio y TalkBack físicos. Sin APK. Siguiente tarea integrar el simulador de presupuesto con ingresos y gastos ficticios para contrastar el saldo disponible con el aporte de ahorro.

### Presupuesto semanal · base e076b60
fbfbe55 integra ingreso, dos gastos y ahorro ficticios con balance narrado. KaleTopicPracticeUiTest comprueba déficit de gastos, aporte inviable, restauración, saldo cero, excedente, transcripción y reinicio. CI 52524239533 aprobada con 791 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 100 pendiente con audio y TalkBack físicos. Sin APK. Siguiente tarea conectar el presupuesto con una proyección de tres semanas para comparar el aporte viable con las metas del simulador de ahorro.

### Proyección de ahorro · base 0fd219d
21b3a73 comparte metas y aportes entre Presupuesto y Ahorro. KaleTopicPracticeUiTest verifica ajuste viable, plazo ampliado, restauración, retirada del cálculo inviable, meta exacta, excedente, transcripción y reinicio. CI 52525882756 aprobada con 792 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 101 pendiente con audio y TalkBack físicos. Sin APK. Siguiente tarea incorporar una comprobación opcional en Mochi Evaluador para interpretar el saldo antes y después del ahorro sin afectar la nota.

### Mochi Evaluador y saldos · base 8e8ca89
7058b72 incorpora dos preguntas opcionales sin nota. MochiAssessmentTest cubre las 60 combinaciones de ingresos, gastos totales y aportes. KaleTopicPracticeUiTest comprueba pistas, restauración, déficit, reinicio al editar y saldo cero. CI 52527642090 aprobada con 794 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 102 pendiente con TalkBack físico. Sin APK. Siguiente tarea añadir una opción para ocultar el balance y la proyección mientras se responde, sin impedir el uso directo del simulador.

### Práctica de saldos sin resultados visibles · base 2d93ae3
6c4c996 permite ocultar balance, metas, proyección y controles de audio. KaleTopicPracticeUiTest comprueba restauración, conservación de la respuesta al revelar y vuelta al simulador visible al reiniciar. CI 52529355145 aprobada con 795 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 103 pendiente con TalkBack y audio físicos. Sin APK. Siguiente tarea extender la comprobación formativa al simulador de ahorro para distinguir aporte semanal y acumulado tras editar una semana.

### Aportes y acumulados · base d25f51a
d4bf02f añade práctica opcional sin totales y pistas de doble conteo. MochiAssessmentTest cubre 64 combinaciones y KaleTopicPracticeUiTest verifica restauración y recálculo al editar. CI 52532829376 aprobada tras repetir solo el trabajo cancelado en checkout, con 797 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 104 pendiente con TalkBack físico. Sin APK. Siguiente tarea variar el orden de las opciones de Mochi Evaluador en ahorro y presupuesto sin alterar la selección al girar.

### Orden de respuestas de Mochi Evaluador · base 8d422cf
30c0e61 mezcla las opciones de Ahorro y Presupuesto al avanzar. KaleTopicPracticeUiTest compara las posiciones antes y después del reintento, cambio de pregunta y restauración con respuesta seleccionada. CI 52545278614 aprobada con 797 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 105 pendiente con TalkBack físico. Sin APK. Siguiente tarea hacer explícita la selección de respuesta para TalkBack en ambos simuladores y verificar su limpieza al avanzar.

### Selección accesible de respuestas · base 9a6587b
8987f01 comparte filas de selección única de 48 dp en Ahorro y Presupuesto. KaleTopicPracticeUiTest comprueba semántica inicial, corrección, limpieza al avanzar y restauración. CI 52547198481 aprobada con 797 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 106 pendiente con TalkBack físico. Sin APK. Siguiente tarea integrar lectura opcional de preguntas y alternativas de ambos simuladores en el orden visible sin anticipar soluciones.

### Preguntas narradas de Mochi Evaluador · base a6930ea
9c1040f comparte voz y velocidad en Ahorro y Presupuesto. KaleTopicPracticeUiTest compara la transcripción exacta con cada pregunta y sus tres opciones en orden visual, también después de restaurar con una respuesta marcada. CI 52549162589 aprobada con 797 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 107 pendiente con audio físico. Sin APK. Siguiente tarea integrar lectura separada de la retroalimentación tras responder, deteniéndola al corregir o avanzar.

### Comentarios narrados de Mochi Evaluador · base f9e8123
145e1b6 añade narración opcional y transcripción tras responder en Ahorro y Presupuesto. Dos pruebas de KaleTopicPracticeUiTest verifican con reproductores simulados el relevo de voz, la transcripción y la parada al corregir o avanzar. CI 52551025817 aprobada con 799 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 108 pendiente con TalkBack y audio físicos. Sin APK. Siguiente tarea comprobar la integración de la evaluación de conocimientos para la vida con las recomendaciones de práctica de KALE tras cerrar y reabrir la aplicación, manteniendo los ejercicios opcionales fuera de la nota.

### Recomendaciones después de reabrir Room · base c24e4f8
7976bf7 aclara en Ahorro y Presupuesto que las comprobaciones opcionales no cambian el método. Dos pruebas desmontan Compose y reabren Room. Sin escrituras opcionales se conserva Proyectos, y con 1/3 registrado desde el repositorio se recomienda dominio. CI 52553170297 aprobada al repetir solo el trabajo fallido, con 801 JUnit sin fallos, errores ni omisiones y 44 Node. El fallo inicial de missedChallengesSurviveMockAndMochiDetours no se reprodujo y su causa sigue abierta. Pasaron 44 Node locales. Paso 109 pendiente con reinicio físico. Sin APK. Siguiente tarea conectar la evaluación financiera desde la interfaz al repositorio en la prueba y comprobar que al reabrir no se duplica la nota.

### Evaluación financiera desde Compose · base b960785
4ec900d amplía dos pruebas de KaleTopicPracticeUiTest. Ahorro y Presupuesto reciben tres respuestas por la interfaz y guardan 1/3 mediante KianiEducationRepository. Tras dos reaperturas de Room se conserva el registro íntegro, con una llamada de guardado, una fila verificada y recomendación de dominio. CI 52556653458 aprobada con 801 JUnit sin fallos, errores ni omisiones y 44 Node. También pasaron 44 Node locales. Pasos 109 y 110 pendientes en dispositivo físico. Sin APK. Siguiente tarea comprobar el paso desde el refuerzo financiero a una evaluación perfecta y la actualización del repaso programado sin alterar el otro tema.

### Repaso tras recuperar el dominio · base 14f543a
00f1a9e muestra el próximo repaso junto al mensaje de mejora. KaleTopicPracticeUiTest verifica en Ahorro y Presupuesto el paso de 1/3 a 3/3 desde Compose, los dos intentos tras reabrir Room, la práctica de recuperación, el repaso para mañana y la fecha intacta del otro tema. CI 52558464978 aprobada con 801 JUnit sin fallos, errores ni omisiones y 44 Node. También pasaron 44 Node locales. Paso 111 pendiente en dispositivo físico. Sin APK. Siguiente tarea comprobar la reentrada desde el recordatorio vencido y el cambio de intervalo al completar el repaso financiero.

### Recordatorios financieros vencidos · base 65f5b7b
f95f162 muestra el plazo hasta el próximo repaso. overdueFinancialReviewsAdvanceOnlyAfterMastery abre dos recordatorios desde el calendario de Compose, restaura la pantalla entre ambos y comprueba fechas independientes en preferencias. Presupuesto con 2/2 pasa a tres días y Ahorro con 1/2 vuelve mañana. El guardado de notas se simula en esta prueba. CI 52560427765 aprobada con 802 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 112 pendiente en Android físico. Sin APK. Siguiente tarea sincronizar el intervalo del mensaje de logro con la narración de Mochi y probar el nivel de siete días.

### Plazos narrados del repaso · base a1b57f7
924bb94 comparte el plazo entre la pantalla y el resumen hablado de Mochi. KaleTopicPracticeUiTest comprueba las fechas guardadas y el guion enviado al reproductor simulado para mañana, tres y siete días. CI 52562293637 aprobada con 803 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 113 pendiente con audio físico. Sin APK. Siguiente tarea comprobar la actualización de fecha y voz al cambiar de día con el resumen abierto, sin registrar otra evaluación.

### Resumen al reanudar tras medianoche · base 4a01dcb
e7ccdb5 identifica el tema disponible en pantalla y voz. resumedSummaryAnnouncesDueCourseWithoutSavingAgain simula reloj, ciclo de vida, reproductor y guardado. Comprueba el nuevo guion tras otro toque, la fecha en preferencias y una sola llamada de guardado. CI 52564127446 aprobada al repetir el trabajo fallido con 804 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. El fallo inicial en resumingLibraryLessonDoesNotSettleScheduledReview no se reprodujo. Causa pendiente. Paso 114 pendiente en Android físico. Sin APK. Siguiente tarea mejorar el diagnóstico de fallos intermitentes de navegación en biblioteca y verificar la vuelta desde lección a repaso.

### Regreso de biblioteca a repaso · base 7a1c80a
9467d6f activa trazas completas en Gradle y espera a que las listas tengan dimensiones antes de desplazarse en checkAgendaWallet. La prueba restaura Compose al terminar Fracciones y tras evaluar Porcentajes. Confirma saldo intacto, un solo intento adicional y próxima fecha a tres días. CI 52567926557 aprobada al primer intento con 804 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. No se reprodujo el fallo previo y su causa sigue sin confirmar. Paso 115 pendiente en dispositivo físico. Sin APK. Siguiente tarea integrar el aviso de repaso pendiente dentro del cierre de la lección relacionada y comprobar que se oculta cuando ya no corresponde.

### Repaso pendiente al cerrar la lección · base 2ef8ea4
f54ccff conecta la agenda de Aprender con el cierre de la biblioteca. checkAgendaWallet comprueba en Fracciones que el aviso de Porcentajes desaparece al simular una fecha futura y reaparece al restaurar la fecha vencida. CI 52569628044 aprobada con 804 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 116 pendiente en Android físico. Sin APK. Siguiente tarea incluir el aviso en la narración del cierre y comprobar que el guion se actualiza sin leer recordatorios de otros temas.

### Aviso narrado al terminar la lección · base 12334dc
34781a7 comparte el aviso de agenda entre pantalla y narración. checkAgendaWallet verifica con reproductor simulado que Fracciones anuncia Porcentajes, excluye Ahorro, corta la lectura al cambiar la fecha y conserva el resto del resumen. CI 52571604055 aprobada con 804 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 117 pendiente con audio físico. Sin APK. Siguiente tarea comprobar el acceso directo desde Practicar con Mochi al repaso pendiente y la conservación de los retos fallados al volver a biblioteca.

### Acceso al repaso desde biblioteca · base 75c50be
44e6548 distingue el botón de repaso pendiente y abre la práctica sin repetir la lectura. dueReviewFromLibraryPreservesMissedChallenge verifica en Compose la restauración, salida sin responder, recuperación del reto fallado de Ecuaciones y fecha intacta tras corregirlo en biblioteca. CI 52573469518 aprobada con 805 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 118 pendiente en Android físico. Sin APK. Siguiente tarea completar la evaluación por este acceso directo y verificar con Room la nueva fecha en preferencias, un solo registro de nota y el regreso a los retos pendientes.

### Evaluación completa desde biblioteca · base 3f5a120
831485c añade completedLibraryReviewPersistsOnceAndKeepsMissedChallenge. Compose completa Ecuaciones con 2/2 desde la lección, restaura el resumen y recupera el reto fallado. Se confirma la fecha a tres días en preferencias, la desaparición del aviso y una única evaluación tras reabrir Room. CI 52577127771 aprobada con 806 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 119 pendiente en Android físico. Sin APK. Siguiente tarea comprobar la coherencia de agenda y aviso si falla el guardado de la evaluación desde biblioteca y se reintenta.

### Agenda y confirmación del guardado · base 21fc818
dad4319 difiere la actualización de fecha y nivel hasta confirmar la nota y conserva el día de la práctica. libraryReviewWaitsForConfirmationBeforeRescheduling simula dos interrupciones, antes y después de escribir en Room. Verifica fecha intacta, aviso pendiente, tres solicitudes con el mismo identificador y una sola nota tras reabrir. CI 52578971616 aprobada con 807 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 120 pendiente en Android físico. Sin APK. Siguiente tarea verificar un reintento al día siguiente con restauración, aviso narrado y plazo calculado desde la práctica original.

### Confirmación al día siguiente · base d85a865
d9cde65 explica el plazo original en pantalla y voz. restoredReviewRetryKeepsOriginalDayAndReplacesPendingSpeech simula reloj, reproductor y pérdida de confirmación después de escribir en Room. Tras restaurar Compose quedan dos días de tres, se detiene el aviso pendiente y dos solicitudes con el mismo identificador dejan una nota. CI 52580703702 aprobada con 808 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 121 pendiente en Android físico. Sin APK. Siguiente tarea verificar que las recompensas y el saldo de tienda no se dupliquen ante reintentos y restauración de partidas educativas.

### Reintentos del minijuego y tienda tras restauración · base fd16bec
3837d9c aclara el saldo en el arcade libre. KianiRoomSyncTest restaura datos de prueba de los cinco juegos y compras. Tras dos reenvíos del mismo minijuego evaluado se mantienen los 25 Koins, inventario, movimientos, historial y partidas, sin XP ni Koins adicionales ni envíos pendientes. CI 52582717049 aprobada con 808 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron 44 Node locales. Paso 122 pendiente en dispositivo físico. Sin APK. Siguiente tarea comprobar reintentos de compra de consumibles con confirmación perdida para evitar dobles descuentos.

### Confirmaciones de tienda · base ef87800
963da8c compara el último movimiento en Room para rechazar cobros duplicados. Dos solicitudes simultáneas y un reintento conservan 70 de 75 Koins y una fruta. Una nueva compra deja 65 y dos frutas. CI 52586274413 señaló acceso multihilo a SnapshotStateObserver en Fracciones. d01f95b espera la carga del banco en la prueba y pasó CI 52587619872 sin confirmar la causa definitiva. 3ec5a15 bloquea el diálogo si cambia el historial aunque el saldo coincida. CI 52602256942 aprobada con 810 JUnit sin fallos, errores ni omisiones y 44 Node. Pasaron localmente 44 pruebas de KALE y OpenMAIC, la comprobación de reproducibilidad y 36 pruebas de sincronización. Pasos 123 y 124 pendientes en Android físico. Sin APK. Siguiente tarea verificar la compra de ventajas de uso inmediato y el saldo tras reabrir Room.

### Pistas tras reiniciar · base ae5f338
ecc73a3 explica la activación inmediata. hintReceiptRetryAfterReopeningDoesNotRestoreSpentHints abre Room en disco, compra tres pistas, consume una y reabre. Reenviar la confirmación conserva dos pistas y 60 Koins. Una compra nueva deja cinco y 45 Koins. CI 52603838784 aprobada con 811 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales de KALE y OpenMAIC. Paso 125 pendiente en dispositivo físico. Sin APK. Siguiente tarea separar la pista gratuita de una ayuda adicional en LessonPlayerScreen y LocalMentiViewModel. Actualmente hint revela la misma pista con y sin saldo y solo descuenta si hay saldo local.

### Ayuda opcional en práctica local · base 3967f23
8a342b5 mantiene la pista básica gratuita y añade una estrategia por tipo de actividad en texto y narración tras descontar una pista extra en Room. Solo en modo local. extraHintRequiresFreeHintAndOneSuccessfulDebit cubre rechazo, repetición y cambio de pregunta. CI 52607489341 aprobada con 812 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales KALE y OpenMAIC. Paso 126 pendiente en Android físico. Sin APK. Siguiente tarea comprobar con Compose y Room el cambio de actividad durante un descuento pendiente para evitar gastar una pista sin mostrarla.

### Descuento de pista en curso · base c1faeb1
2b5582d bloquea avance, cierre y peticiones repetidas hasta resolver el descuento local. pendingHintLocksCloseAndPreventsAnotherDebit comprueba controles Compose. hintReceiptRetryAfterReopeningDoesNotRestoreSpentHints simula fallo antes de escribir, intenta avanzar durante la operación y verifica el descuento en Room tras reabrir. CI 52609248740 aprobada con 813 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales KALE y OpenMAIC. Paso 127 pendiente en dispositivo físico. Sin APK. Siguiente tarea verificar que el multiplicador de XP se aplique a tres lecciones sin consumir usos por reintentos ni alterar notas.

### XP doble por lección · base 6aa3eaf
f492d4c reserva el multiplicador local para QUIZ_LECCION aprobada. onlyThreePassedLessonsConsumeTheXpPackAcrossRetries comprueba que fallar, aprobar minijuego y minitest y reenviar intentos no consumen usos. Cuatro lecciones aprobadas aportan 60, 60, 60 y 30 XP sin alterar notas ni repetir Koins del tema. CI 52610997623 aprobada con 814 JUnit sin fallos, errores ni omisiones. Pasaron 36 pruebas locales de sincronización. Paso 128 pendiente en Android físico. Sin APK. Siguiente tarea verificar el protector de racha al faltar un día y al reenviar la práctica.

### Protector de racha · base d3f34a2
f15afe0 explica la cobertura antes de comprar. streakProtectorBridgesOneMissedDayOnlyOnceAcrossRetries usa Room y reloj simulado. Dos días ausente reinician la racha sin gastar el protector. Tras faltar el 29 de febrero, fallar lo conserva y aprobar el 1 de marzo lo consume una sola vez. El reenvío conserva la billetera y una ausencia posterior sin protector reinicia la racha. CI 52612631647 aprobada con 815 JUnit sin fallos, errores ni omisiones. Pasaron 36 pruebas locales de sincronización. Paso 129 pendiente en dispositivo físico. Sin APK. Siguiente tarea comprobar la compra y activación de la misión especial y evitar cobros si no se puede iniciar.

### Misión especial · base 6c463ac
2a668cc conecta el pase permanente de 100 Koins con Organiza una feria. Room verifica un único descuento ante reenvío y recompra. Compose comprueba que un pase ajeno no habilita el acceso, resuelve el presupuesto con tres carteles y dos mesas y reabre sin pedir otro pago. CI 52614469776 aprobada con 817 JUnit sin fallos, errores ni omisiones. Pasaron 36 pruebas locales de sincronización. Paso 130 pendiente en Android físico. Sin APK. Siguiente tarea verificar la activación de ventaja_tema_interfaz y la persistencia de la personalización por perfil.

### Paletas por perfil · base f27f4ed
8b1540b verifica propietario y cantidad de la ventaja, aplica la paleta al espacio privado y separa su clave en DataStore y copias. La primera apertura de un perfil con compra migra la antigua preferencia global una sola vez. KianiRoomSyncTest comprueba aislamiento de Esmeralda y Atardecer y restauración. CI 52616347793 aprobada con 817 JUnit sin fallos, errores ni omisiones. Pasaron 36 pruebas locales de sincronización. Paso 131 pendiente en dispositivo físico. Sin APK. Siguiente tarea probar en Compose el selector tras la compra, la prioridad del alto contraste y el cambio de perfil.

### Paletas y alto contraste · base d1e49c1
a7f9137 comparte la comprobación de propiedad entre Perfil y la entrada privada. El selector explica la prioridad del alto contraste. purchasedPaletteRespectsContrastAndProfileOwnership simula la llegada del inventario, comprueba cambios del color primario en modo claro, mantiene el alto contraste al seleccionar Atardecer y oculta el selector para otro perfil. CI 52619623796 aprobada con 818 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales KALE y OpenMAIC. Paso 132 pendiente en Android físico. Sin APK. Siguiente tarea medir la legibilidad del texto de botones en las paletas clara y oscura y corregir contrastes insuficientes.

### Contraste de botones · base 0ecaa6a
082657a ajusta Atardecer claro. El contraste calculado con luminancia sRGB pasa de 2,15 a 6,40 para blanco sobre secundario y de 4,14 a 5,54 para primario sobre surfaceVariant. textContrastForAllExistingThemesAndAccents comprueba siete pares adicionales con umbral 4,5 en doce variantes. CI 52621244555 aprobada con 818 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales KALE y OpenMAIC. Paso 133 pendiente en Android físico. Sin APK. Siguiente tarea comprobar el recorrido de diagnóstico a primera lección recomendada por KALE con perfil adulto y conexión obligatoria.

### Primera práctica tras reconectar · base d9757db
84dcc7a explica en Inicio cómo cambiar de método sin repetir el diagnóstico. IntegratedProfileTest simula el acceso adulto, nivel primaria, reapertura del perfil, once actividades, bloqueo sin red y reconexión. Comprueba que el método confirmado coincide con Inicio y el selector KALE y que abrir la primera pregunta no genera nota. 3571a45 corrige el error de compilación de la prueba en CI 52622898242. CI 52623606020 aprobada con 818 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales y la comprobación de reproducibilidad de OpenMAIC. Paso 134 pendiente en Android físico. Sin APK. Siguiente tarea verificar que una elección manual del método sobrevive a la reconexión y se refleja en la evidencia al terminar.

### Elección manual de KALE tras reconectar · base 9f33876
34d228f muestra el método usado en el resultado. IntegratedProfileTest cambia la sugerencia, simula desconexión antes de empezar, recupera la selección manual y completa dos preguntas. Comprueba que Room guarda un único resultado con el mismo método. CI 52626129425 aprobada con 818 JUnit sin fallos, errores ni omisiones tras reintentar el trabajo afectado por HTTP 429 de Maven. Pasaron 44 pruebas locales y la comprobación de reproducibilidad OpenMAIC. Paso 135 pendiente en Android físico. Sin APK. Siguiente tarea comprobar reconexión entre preguntas con respuesta ya evaluada y evitar duplicación de evidencia.

### Reconexión tras evaluar cada reto · base e3a1e9e
bab8ecf muestra el reto actual y los aciertos acumulados. IntegratedProfileTest simula desconexión tras un acierto, tras un error y tras guardar. Al reconectar se conserva el recuento sin repetir la comprobación. Room queda sin nota parcial y conserva un único resultado idéntico de 1 de 2. CI 52629334348 aprobada con 818 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales y la comprobación de reproducibilidad de OpenMAIC. Paso 136 pendiente en Android físico. Sin APK. Siguiente tarea comprobar la reconexión en respuesta abierta, manteniendo la privacidad del texto y el resultado evaluado.

### Privacidad al reconectar en KALE · base bf1da8f
5059e7c conserva un indicador de borrador sin guardar su texto y distingue si hace falta reescribir o continuar. IntegratedProfileTest simula desconexión antes y después de comprobar una respuesta abierta en Primeros auxilios. Verifica descarte, recuento estable, ausencia de nota parcial y un resultado al finalizar. CI 52630941561 aprobada con 818 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales y la comprobación de reproducibilidad de OpenMAIC. Paso 137 pendiente en Android físico. Sin APK. Siguiente tarea verificar la pista de Mochi tras reconectar cuando falta un concepto, sin persistir texto libre.

### Pista de Mochi al reconectar · base 88bc324
8b037a7 conserva en el estado de la sesión el índice de la pista del ejercicio sin guardar el texto libre. IntegratedProfileTest verifica la misma pista CALL de Primeros auxilios antes y después de simular la desconexión, con el campo vacío y la puntuación intacta. CI 52632504739 aprobada con 818 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales y la comprobación de reproducibilidad de OpenMAIC. Paso 138 pendiente en Android físico. Sin APK. Siguiente tarea integrar la pista recuperada en la narración y comprobar que no se lee la respuesta privada.

### Narración de la pista recuperada · base 83943fd
1173a23 incluye la pista del catálogo antes de la explicación y permite leer el guion. PracticeNarrationTest cubre índices inválidos y estados sin pista. IntegratedProfileTest comprueba en Primeros auxilios que el guion contiene la pista CALL y excluye la frase privada antes y después de reconectar. CI 52634085024 aprobada con 819 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales y la comprobación de reproducibilidad de OpenMAIC. Paso 139 y audio en Android físico pendientes. Sin APK. Siguiente tarea comprobar con reproductor simulado la interrupción de la narración al perder Internet y la reproducción voluntaria al volver.

### Audio de Mochi tras desconexión · base ba1eacf
53bdf8e explica cómo repetir la narración al volver. networkLossClosesMochiAndRequiresExplicitReplayAtSelectedSpeed usa un reproductor simulado y verifica cierre al desconectar, silencio al reconectar y repetición manual del mismo guion a 1,15× sin la frase privada. CI 52635555710 aprobada con 820 JUnit sin fallos, errores ni omisiones. Pasaron 44 pruebas locales y la comprobación de reproducibilidad OpenMAIC. Paso 140 y audio físico pendientes. Sin APK. Siguiente tarea comprobar que la pantalla de conexión permite leer el aviso con letra ampliada en orientación horizontal.
