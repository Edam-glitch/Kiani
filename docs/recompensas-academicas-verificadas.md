# Recompensas académicas calculadas en el servidor

El verificador en `tools/koins/academic-api.cjs` autoriza por identidad Firebase, reserva una actividad, califica las respuestas y registra aprobaciones, abono y recibos en Firestore. Android sigue observando el saldo y el historial por el flujo existente. Las calificaciones, XP y rachas que escribe Android carecen de autoridad para emitir Koins.

## Preparar una instancia de confianza

El módulo exporta `createAcademicApi({db, auth, appCheck, serverTimestamp})` para un servidor privado de Kiani. En operación real, usar HTTPS y crear las tres instancias de Firebase Admin en el mismo proyecto autorizado y la base explícita correspondiente. Proteger los permisos del operador, limitar tráfico por identidad y origen, y no registrar cuerpos de solicitudes o credenciales. Antes de habilitar una cuenta, el operador debe establecer `academicAccess/{uid}` con `enabled: true` y `expiresAt` en milisegundos tras validar el acceso y el consentimiento aplicables. El servidor verifica un token de cuenta no anónima y un token de App Check. Solo los proyectos `demo-*` con ambos emuladores admiten la autenticación local de prueba.

Importar a Firestore con un operador autorizado los siguientes documentos. Las reglas actuales deniegan su lectura y modificación directas desde Android.

| Documento | Datos administrados |
| --- | --- |
| `academicCurriculum/{topicId}` | `lessons`, lista de uno a 40 identificadores únicos de lecciones oficiales que completan el tema |
| `academicActivities/{activityId}` | `enabled`, `kind` (`lesson`, `quiz`, `surprise` o `recall`), `topicId` y de una a 20 `questions` con clave protegida. Las sorpresas requieren `opensAt` y `closesAt` del servidor en milisegundos |
| Pregunta de selección | `prompt`, de tres a seis `choices` distintas y `correct` con índice desde cero |
| Pregunta abierta de respuesta entera | `prompt` y `expectedInteger` en el rango de hasta nueve cifras. El cliente recibe `input: "integer"` y envía texto entero |

Usar identificadores estables y una clave única por ejercicio real. Una edición de contenido conserva el identificador del ejercicio. Rotar y revisar preguntas antes de ofrecer un curso. Las respuestas canónicas se conservan fuera del APK. El servidor usa el criterio de la sesión abierta, incluso si el operador corrige después el banco.

### Contrato HTTP

- `POST /v1/academic/sessions` recibe exclusivamente `{"activityId":"..."}` y devuelve `sessionId`, `expiresAt` y las preguntas sin claves. Una actividad admite un intento por cuenta y día UTC. Hay un máximo de diez sesiones nuevas por día. Cada sesión caduca a los 30 minutos, al cierre de la sorpresa o al cambio de día, lo que suceda primero.
- `POST /v1/academic/submissions` recibe exclusivamente `{"sessionId":"...","answers":[0,"168"]}` con opciones por índice o texto entero, según la pregunta. Devuelve `score`, `passed` y `credited`. Reenviar las mismas respuestas devuelve el resultado original. Cambiar respuestas tras el envío devuelve 409. El saldo consultado en Firestore es la cifra definitiva.
- Las rutas requieren `Authorization: Bearer <Firebase ID token>`. Una instancia real exige además `X-Firebase-AppCheck`. La prueba local usa exclusivamente puertos loopback y dos emuladores oficiales.

### Criterios y valores clásicos

Una sesión aprueba desde el 60% de respuestas correctas. La recompensa sobresaliente exige el 90%. Cuentan únicamente sesiones calculadas por el verificador.

| Recompensa | Koins | Criterio e identidad del recibo |
| --- | ---: | --- |
| Lección | 15 | Aprobar la actividad canónica, una vez por lección |
| Tema | 50 | Aprobar todas las lecciones del currículo, una vez por tema |
| Primera lección | 10 | Primera lección aprobada, una vez por tema |
| Evaluación | 25 | Aprobar una evaluación canónica, una vez por actividad |
| Sobresaliente | 40 | Alcanzar el 90%, una vez por actividad |
| Examen sorpresa | 35 | Aprobar dentro de la ventana administrativa, una vez por actividad |
| Repaso | 30 | Aprobar una actividad de repaso con al menos siete días desde la primera lección aprobada del tema, una vez por actividad |
| Misión de estudio | 25 | Primera actividad académica aprobada de cada día UTC |
| Racha diaria | 20 | Día UTC con actividad académica aprobada |
| Racha de 7 días | 150 | Siete días consecutivos, una vez por cuenta |
| Racha de 30 días | 600 | Treinta días consecutivos, una vez por cuenta |
| Racha de 100 días | 2.500 | Cien días consecutivos, una vez por cuenta |

La autoridad registra cada concesión en la misma transacción que actualiza el progreso y el saldo. El flujo anterior de revisión manual comparte la clave y escritura de recibos de esta API. Al migrar aprobaciones previas, conservar las identidades canónicas para que ambos flujos dedupliquen.

### Pruebas y activación pendiente

En un directorio de pruebas con Node 22, JDK 21, Firebase CLI 14, Firebase Admin 13.4.0, el cliente Firebase 11.10.0 y `@firebase/rules-unit-testing` 4.0.1, lanzar los emuladores **Auth y Firestore** con `firestore.rules`, proyecto `demo-kiani-academic` y puertos locales. Desde la raíz del checkout, ejecutar:

```sh
GCP_PROJECT=demo-kiani-academic firebase emulators:exec \
  --project demo-kiani-academic --only auth,firestore \
  'node firestore.test.js && node tools/koins/academic-emulator.test.cjs'
```

La prueba usa identidades emitidas por Firebase Auth Emulator, un servidor HTTP real en loopback y transacciones reales en Firestore Emulator. El reloj de pruebas avanza para verificar los 100 días sin esperar 100 días de calendario. Se probaron los doce tipos, respuesta abierta entera, concurrencia, fallo académico, manipulación de nota, cambio de respuestas, clave protegida, sesión ajena, vencimiento y límite diario.

Las lecciones generadas localmente por IA y las respuestas abiertas de texto libre siguen requiriendo una fuente de evaluación independiente, con preguntas y rúbricas registradas por una autoridad. El verificador solo admite modalidades que puede calificar de forma comprobable. La activación Android requiere un cliente para estas dos rutas, una instancia HTTPS autorizada y un banco académico aprobado. Las pruebas actuales no conectaron una pantalla de estudio de Android a la API. Se mantuvieron el proyecto Firebase, el APK de producción y el cliente Android existente.
