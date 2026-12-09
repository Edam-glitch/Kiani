# Kiani · Protocolo de auditoría física del paso 2

Estado: **preparado, no ejecutado en teléfono**.
Fecha: 2026-12-07 (Colombia).
Revisión de código a verificar: `6ef79d5edac1a7c7c850c99d030e6d66e6033319`.
Rama: `codex/kiani-interfaz-ia`.
Evidencia automatizada: [GitHub Actions 47986705024](https://github.com/Edam-glitch/Kiani/actions/runs/47986705024), Android/Room/Compose JVM y Robolectric (157/157, 45 suites, 0 fallos, errores u omisiones); Firestore emulado (33/33, 0 fallos u omisiones). Ambas tareas concluyeron con éxito. No equivale a prueba física, OAuth real ni conexión con Turso/Cloudflare reales.

## Alcance y condiciones

Auditar exclusivamente la entrada, registro, persistencia, reanudación y presentación de las pantallas iniciales del paso 2. Recorrido aprobado: **COMENZAR → apodo y nivel educativo → diagnóstico existente → interfaz clásica**. Una cuenta registrada salta el formulario; si el diagnóstico está pendiente, reanuda su checkpoint; si está completado, entra al shell clásico. No se revisan ni modifican el algoritmo, el contenido de preguntas, sus resultados pedagógicos, KALE, recompensas o juegos en esta fase.

No generar, descargar, instalar ni distribuir una nueva APK como parte de este protocolo. No iniciar servicios de pago, publicar reglas, fusionar ramas ni desplegar. La auditoría física de esta revisión solo podrá ejecutarse cuando exista una instalación de prueba previamente autorizada cuya procedencia corresponda al código indicado (o a una revisión posterior que no cambie código). Una instalación anterior o de procedencia desconocida solo permite una observación exploratoria; no certifica esta revisión. Si no existe una instalación adecuada, marcar **BLOQUEADO** y detenerse; no intentar obtenerla sin autorización explícita.

Usar un dispositivo o perfil Android de prueba aislado, adulto, con datos sintéticos. No borrar almacenamiento, desinstalar ni limpiar datos de una cuenta histórica o personal. No introducir correos, documentos, contraseñas ni nombres reales como datos de prueba; para rechazo usar `luz@example.com`. Evitar copiar o fotografiar códigos de recuperación, tokens, claves, datos históricos identificables o pantallas protegidas. No probar con menores reales ni compartir el APK con terceros. Mantener intactos los controles de autorización, consentimiento y revocación.

## Preparación

Registrar modelo de dispositivo, versión Android, tamaño/orientación, tamaño de texto, modo claro/oscuro, método de navegación (gestos/botones), versión instalada y evidencia de procedencia de la compilación. Registrar estado de red y si la sincronización está configurada; no habilitarla. Preparar, únicamente si ya se dispone de entornos aislados adecuados, una instalación/perfil sin cuenta, otra cuenta registrada con diagnóstico pendiente y una cuenta con diagnóstico completo. Se puede generar los estados segundo y tercero por el propio recorrido en el mismo perfil de prueba. No manipular Room manualmente en el dispositivo para simular éxito.

## Matriz de comprobaciones

| ID | Precondición y acción | Resultado esperado / criterio de aceptación | Estado |
|---|---|---|---|
| P2-01 | Instalación de prueba sin perfil: abrir en modo avión | Bienvenida legible; COMENZAR visible y accionable; no bloqueo por Google ni red | Pendiente |
| P2-02 | Pulsar COMENZAR | Un único formulario de apodo y nivel; sin edad, género, correo, contraseña ni permisos de Google; sin crear cuenta antes de confirmar | Pendiente |
| P2-03 | Apodo vacío, un carácter o correo ficticio; nivel sin elegir | Continuar deshabilitado; elegir nivel y apodo válido es suficiente; no se admite el correo ficticio | Pendiente |
| P2-04 | Introducir «Luz Ágil», elegir Primaria y revisar el desplegable | Texto legible, selección inequívoca, teclado no tapa la acción, etiquetas educativas correctas | Pendiente |
| P2-05 | Volver a bienvenida antes de confirmar; volver a entrar | No se crea perfil ni se salta registro; se puede continuar sin credenciales externas | Pendiente |
| P2-06 | Confirmar campos válidos, evitar doble toque accidental | Se abre el diagnóstico existente, no una segunda ficha ni la interfaz antes de completarlo | Pendiente |
| P2-07 | Responder una pregunta, esperar la siguiente, volver a bienvenida y pulsar COMENZAR | Reanuda el progreso guardado; no vuelve a pedir apodo o nivel ni repite la respuesta confirmada | Pendiente |
| P2-08 | Con diagnóstico pendiente, enviar app a segundo plano, cerrarla desde recientes, volver a abrir; si es seguro, reiniciar el teléfono de prueba | Se conserva identidad y checkpoint; no vuelve a aparecer el formulario; no se pierde progreso confirmado | Pendiente |
| P2-09 | Completar el diagnóstico existente sin evaluar su calidad pedagógica | Abre interfaz clásica; conserva apodo y nivel; aparecen Inicio, Aprender, Mochi y Perfil | Pendiente |
| P2-10 | Abrir las cuatro pestañas; consultar pantalla inicial de Mochi y Perfil | Navegación estable; huevo o estado guardado de Mochi según corresponda; ajustes de perfil accesibles; no se pide Google | Pendiente |
| P2-11 | Cerrar y reabrir con diagnóstico completado; volver a bienvenida y pulsar COMENZAR si está disponible | Interfaz clásica directa; misma cuenta y progreso; sin repetir formulario ni diagnóstico | Pendiente |
| P2-12 | En el perfil de prueba, editar apodo o nivel desde Perfil, guardar y reabrir | Persiste el cambio sin crear nueva cuenta ni perder el estado completado | Pendiente |
| P2-13 | Repetir acceso sin red y con red disponible (sin iniciar sincronización) | Mismo acceso local, sin inicio Google obligatorio ni envío de credenciales | Pendiente |
| P2-14 | Abrir Recuperar mi cuenta Kiani desde bienvenida; regresar sin confirmar | Si servicio no configurado, aviso explícito y retorno seguro; si configurado, controles de consentimiento, código oculto y confirmación, sin efectuar recuperación real; no crear cuenta accidental | Pendiente |
| P2-15 | Si la opción histórica aparece, abrirla y regresar antes de intercambiar credenciales | Opción voluntaria y separada; controles previos aplicables; volver a Kiani sin sustituir la identidad local | Pendiente |
| P2-16 | Probar pantallas de bienvenida, formulario y primera pregunta en claro/oscuro, texto ampliado, rotación cuando esté permitida y navegación gestual | Sin contenido cortado, botones inaccesibles, contraste ilegible ni pérdida de datos confirmados; foco y desplazamiento correctos | Pendiente |
| P2-17 | Activar TalkBack en entorno de prueba, navegar por COMENZAR, apodo, nivel y continuar | Lectura comprensible, orden lógico, estado habilitado/deshabilitado distinguible, controles operables | Pendiente |
| P2-18 | Volver a una cuenta de prueba ya registrada sin realizar operaciones destructivas | No se sustituyen perfil ni progreso; cualquier error real de lectura debe ofrecer recuperación/reintento sin alta silenciosa | Pendiente |

P2-14 y P2-15 solo verifican las pantallas y protecciones visibles disponibles en la configuración instalada. La recuperación remota efectiva, rotación real de dispositivos, revocación real y migración de cuentas históricas requieren un entorno autorizado separado; no se simulan ni se activan servicios para este protocolo.

## Registro de evidencias

Para cada ID anotar: APROBADO / FALLÓ / BLOQUEADO / NO APLICA (motivo), hora, dispositivo, revisión verificable, acción, resultado observado y referencia a evidencia privada. Una captura solo se toma en pantalla no protegida con datos sintéticos; si la protección impide capturar, describir lo observado sin desactivarla. No adjuntar datos privados al repositorio público. Ejemplo de ficha:

- ID:
- Dispositivo / Android / revisión:
- Resultado esperado:
- Resultado observado:
- Evidencia privada sin secretos:
- Estado y severidad:
- Reproducción / condiciones:

## Puerta de cierre

P0: pérdida/mezcla de progreso, registro duplicado, exposición de datos o bypass de autorización. P1: recorrido bloqueado, formulario repetido, diagnóstico no reanudado, acceso clásico inalcanzable o controles esenciales inaccesibles. P2: defecto visual menor sin pérdida ni bloqueo. Toda anomalía se registra; corregir únicamente defectos reproducidos del paso 2, conservando el recorrido. Reejecutar las pruebas relevantes tras cambios de código. No marcar APROBADO por ausencia de una prueba ni por una APK de otra revisión.

Puerta automatizada: aprobada (190/190 de las dos suites de CI indicadas). Puerta física: pendiente de instalación verificable y ejecución. Paso 1 certificado; paso 2 en fase de auditoría física; 1/12 certificados, 11 restantes. No avanzar al paso 3. Próxima acción autorizada: **Continuar con paso 2 — auditoría física**, sin generar APK ni desplegar.


## Adenda · Revalidación de los defectos detectados
Revisión actual de código: `06ff9dc32711ecc46c27041e5f4c205ad998c60f`. [CI 48216547572](https://github.com/Edam-glitch/Kiani/actions/runs/48216547572): 160/160 Android/Room/Compose, 33/33 Firestore, sin fallos ni omisiones. Sustituye la revisión inicial para la próxima auditoría. La APK anterior (6ef79d5) permitió observar el logo y COMENZAR, pero presentó contraste insuficiente, alineación incorrecta y recuperación remota no configurada. No certifica la corrección posterior.

La comprobación P2-14 se amplía: la opción local debe funcionar sin conexión ni servicio remoto. El bloqueo de capturas se conserva. Pruebas adicionales, solo en instalaciones aisladas con datos sintéticos y tras autorización expresa de una nueva APK:

| ID | Acción | Resultado esperado | Estado |
|---|---|---|---|
| P2-19 | Revisar bienvenida en claro y oscuro | COMENZAR centrado, explicación legible | Pendiente físico |
| P2-20 | Desde Perfil, con cuenta de prueba, crear copia local en modo avión y guardar clave separadamente | Consentimiento, selector de documentos, archivo cifrado comprobado | Pendiente físico |
| P2-21 | Abrir recuperación en otra instalación/perfil de prueba vacío; elegir archivo y clave correcta | Misma identidad y progreso guardado; no repetir formulario | Pendiente físico |
| P2-22 | En entorno aislado, probar clave incorrecta y copia alterada; intentar recuperar sobre progreso divergente | Rechazo sin sustitución ni duplicación | Pendiente físico |
| P2-23 | Confirmar que la recuperación no muestra códigos en capturas y que no se importan Koins ni credenciales remotas | Protección y separación conservadas | Pendiente físico |

Las pruebas automatizadas no certifican la interacción real con el selector Android ni recuperan datos sin copia y clave. No borrar la app original, sus datos o una instalación con progreso. Nueva APK no autorizada en esta iteración; ningún despliegue. Paso 2 sigue abierto hasta revalidar físicamente.


## Adenda · Llave única y diagnóstico inicial sin retorno visible
El propietario aprueba visualmente bienvenida R2 y confirma entrada de recuperación. Próxima revisión física: comprobar ausencia de Volver a bienvenida en diagnóstico inicial, encabezado legible, Copiar llave desde Perfil (previa autorización), guardar llave completa en lugar privado fuera del dispositivo, Pegar llave y Recuperar cuenta en instalación de prueba vacía; probar modo avión, llave dañada y conflicto sin sobrescritura. Renovar llave después de avanzar. No compartir secretos ni capturar pantallas protegidas. La llave autocontenida es un respaldo al portador, no acceso remoto, y puede ser larga; los archivos previos y respaldos grandes siguen admitidos en Opciones de archivo. No borrar datos ni desinstalar versiones existentes. CI y revalidación física pendientes.


## Aceptación del propietario y ajuste final
El propietario confirma que la R3 funciona perfectamente, da por concluido el paso 2 una vez aplicado el último ajuste de presentación. Evidencia automatizada R3: [195 pruebas](https://github.com/Edam-glitch/Kiani/actions/runs/48224494095), [instalación y verificación Android 15](https://github.com/Edam-glitch/Kiani/actions/runs/48225401269), ambas success. Aceptación global de la revisión instalada, no se atribuye aprobación individual a casos sin evidencia específica. Último ajuste: botón grande Copia de seguridad arriba de Perfil y ajustes, acceso directo a Copiar llave, texto breve y restauración/archivos secundarios desplegables. No cambia el mecanismo aprobado; prueba de navegación Compose en CI pendiente. No requiere otro APK salvo petición expresa. Cierre condicionado a aprobación de esta regresión, sin avanzar al paso 3.


## Certificación definitiva del paso 2 — Registro
Estado vigente: **CERTIFICADO**, por aprobación expresa del propietario de la auditoría física de R3 y éxito de la regresión del ajuste final de presentación. Plan maestro: pasos 1 y 2 certificados, 2/12; 10 restantes. Paso 3 (Test de perfil educativo) no iniciado y requiere instrucción posterior.

Evidencias:
- R3: código `cc3b7c97500502c1e067616feddc31e64b795fcd`, [CI 48224494095](https://github.com/Edam-glitch/Kiani/actions/runs/48224494095), 162/162 Android y 33/33 Firestore. [QA 48225401269](https://github.com/Edam-glitch/Kiani/actions/runs/48225401269), firma v2, integridad, instalación y ejecución en Android 15 (API 35), COMENZAR, entrada de llave única y diagnóstico inicial sin Volver a bienvenida. APK de QA aislada. El propietario comunicó que R3 funciona perfectamente y autorizó el cierre después de mejorar la visibilidad de Copia de seguridad.
- Ajuste final: código `0e986a2f0fcbea457b75d1bf5d898659a1bee90c`, [CI 48227553133](https://github.com/Edam-glitch/Kiani/actions/runs/48227553133), jobs 148042955139 y 148042955455 ambos success; 45 suites, 162/162 JVM/Robolectric, 33/33 Firestore emulado, 195 pruebas aprobadas, 0 fallos, errores de prueba u omisiones. Se registró una NullPointerException no bloqueante en el hilo AWT-EventQueue-0 de KSP, sin fallo de compilación ni de pruebas; no se modifica código por esta incidencia. El acceso grande Copia de seguridad al comienzo de Perfil y ajustes y el panel breve se verifican mediante regresión Compose; no se ha instalado esta revisión posterior a R3 en un teléfono.
- Alcance certificado: registro local independiente, recorrido COMENZAR → apodo/nivel → diagnóstico existente → interfaz clásica, reanudación de identidad y progreso, recuperación local por llave única con consentimiento y sin sobrescribir cuentas/progreso divergente, preservación de archivos de respaldo anteriores y acceso histórico separado. No se altera el algoritmo de diagnóstico ni la autoridad de saldos o credenciales remotas.
- Límites: la aprobación física global corresponde a la R3 instalada, no acredita individualmente casos históricos sin evidencia ni recuperación remota, OAuth real, migración de cuentas históricas o la presentación posterior en dispositivo físico. La llave autocontenida requiere guardarse en privado fuera del teléfono y renovarse al avanzar; no es una contraseña corta ni sincronización automática. Estos límites quedan registrados sin simular resultados.
- Esta certificación es documental; no se cambia código ni pruebas después de la ejecución aprobada. Sin gastos, APK nuevas, fusiones, despliegues ni inicio del paso 3. Se preservan los avances previos.
