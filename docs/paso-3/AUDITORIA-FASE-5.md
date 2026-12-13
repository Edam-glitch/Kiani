# Paso 3 · Auditoría de la quinta fase

Code 2 · 13 de diciembre de 2026 · [Base de continuidad](https://github.com/Edam-glitch/Kiani/commit/20a4819cc53b68a65526e770c2e7e69ffc6d56f2). El diagnóstico permanece aislado y pendiente de integración.

<img src="evidencias/repaso-fase-5.png" width="275" alt="Repaso posterior a la confirmación con la pregunta, la respuesta y su explicación">

Captura de Compose bajo Robolectric API 36, con datos ficticios.

## Alcance educativo

[EducationBandAuditTest](../../app/src/test/java/com/example/domain/pedagogy/profile/EducationBandAuditTest.kt) usa una tabla independiente y recorre las tres variantes de cada nivel. Comprueba en cada turno la habilidad, la banda y el identificador. La omisión conserva la dificultad. Un error puede originar una sola verificación opcional, en otro contexto del mismo concepto y dificultad.

| Nivel | Inicio | Intervalo técnico |
|---|---:|---:|
| Primaria | 0 | 0–1 |
| Secundaria | 1 | 0–2 |
| Décimo | 2 | 1–3 |
| Undécimo y formación técnica | 3 | 1–4 |
| Universidad | 3 | 2–4 |
| Posgrado | 4 | 2–4 |
| Aprendizaje independiente y otro | 1 | 0–4 |

Las bandas describen los retos. Por ejemplo, en patrones se pasa de ciclos y cambios constantes a reglas alternadas y cantidades que permanecen constantes. En datos se pasa de comparar cantidades a razonar sobre muestras. El ajuste se comparte dentro de dos familias de actividades. Datos conserva su propio nivel inicial. Una respuesta de lectura puede ajustar el siguiente reto lógico, pero solo una respuesta de lógica genera evidencia sobre lógica.

El recorrido mide habilidades generales. Primaria incluye lectores con necesidades muy distintas. El nivel técnico y el universitario tampoco identifican la especialidad. Falta validación docente por edades y contextos antes de sostener equivalencias curriculares.

- Se precisaron el universo de los informes en LOGIC-3-1, la condición de entrevista en APPLICATION-4-2 y la hora límite en SITUATION-1-0/1/2. Se explicó la escala de la maqueta en APPLICATION-2-2. Se conservaron claves, posiciones, variantes, P1 y E1.
- En el repaso se muestra la solución de la variante contestada junto a su explicación, solo después de confirmar. Se excluyen omisiones. Ante resultados mixtos se indica que se resolvió uno de dos ejemplos y se propone comparar estrategias sin suponer que hubo pistas.
- La referencia temporal del perfil sigue siendo válida al reabrirlo otro día. La sección de hábitos evita negar lo declarado cuando solo se marcó autorregulación. Mochi mantiene los mensajes neutrales y las preguntas estáticas. Se revisaron bienvenida, selección, datos, pausa, error, resultado, motivo, repaso y comparación.
- El botón del motivo anuncia su estado y el repaso agrupa enunciado, solución y explicación para lectura accesible. Se probaron teclado, objetivos táctiles, texto ampliado a 320 dp, horizontal a 760 × 360 dp, movimiento reducido y 12 combinaciones de contraste, tema y acento. Falta verificar el orden y la locución de TalkBack en dispositivo.

## Uso de la evidencia

| Consumidor futuro | Información utilizable | Límite |
|---|---|---|
| KALE | Preferencias, hábitos, autorregulación, solicitudes voluntarias, señales, cambios y prácticas con fuentes. | El anfitrión aporta el nivel validado. Las declaraciones orientan el formato. |
| Mochi Profesor | `forLesson` acota observaciones, motivos y actividades a la habilidad para ambas fuentes de clase. | Ante evidencia mixta, pedir otro ejemplo. Ante ausencia de datos, explorar. |
| Mochi Evaluador | Concepto, dificultad del reto, actividad y resultado observado, con comparaciones entre ejemplos compatibles. | Falta comprobar retención y transferencia con evidencia nueva. No asignar dominio, notas o premios. |

Los cambios declarados ahora usan actividades 1, 4, 7 y 10, igual que las fuentes de la proyección. El índice interno de P1 sigue empezando en cero. La proyección omite identidad, respuestas crudas y tiempos. Se rechaza un intento almacenado como finalizado sin ninguna selección, incluso en memoria. Los consumidores futuros permanecen sin conectar.

## Preparación de la conexión

[ProfileNavigation](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileNavigation.kt) recibe el ámbito principal del ViewModel, Room y el protector local. La sobrecarga [ProfileHost](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileHost.kt) acepta la ruta retenida. Al desmontar y volver a montar la vista conserva una elección sin enviar y evita notificar dos veces el mismo resultado. Tras muerte del proceso solo se recupera lo confirmado. El anfitrión anterior continúa disponible.

Referencia provisional de solo lectura de [Code Prime](https://github.com/Edam-glitch/Kiani/tree/73793e5284712077efa9811cb72832eba2c7e81d/app/src/main/java/com/example). Queda pendiente cotejar estos puntos con el commit de integración designado.

| Archivo dentro de app/src/main/java/com/example | Cambio pendiente de coordinación |
|---|---|
| MainActivity.kt, 186–194 | Pasar la base local ya abierta y un protector local aprobado a la fábrica. No abrir otra base ni alterar el respaldo. |
| ui/viewmodel/MentiViewModel.kt, 72–76 | Hacer llegar las dependencias mediante `independent` a la instancia local. |
| ui/viewmodel/LocalMentiViewModel.kt, 22–25, 142–149, 173–178, 212–233, 246–273 | Retener `ProfileNavigation(viewModelScope, db, protection)`. Abrir una vez por entrada con cuenta activa, clave de perfil local autorizada y grado del registro. Limpiar antes de cambiar titular, restaurar, salir o ejecutar `onCleared`. En repetición usar `retake = true` y conservar la confirmación voluntaria. Reservar el controlador clásico para su ruta. |
| LocalClassicEntry.kt, 52–58, 90–108 y 127–128 | Observar `route` con ciclo de vida tras el registro. Esperar en Checking, ofrecer relectura en Hold, mantener LearningTestScreen en Classic, montar `ProfileHost(screen, ...)` en Diagnostic y mostrar el panel en Home. Distinguir la salida voluntaria Idle para evitar reapertura inmediata. |

El cierre debe validar `leave(screen)` y volver a consultar el estado confirmado antes de conceder acceso. Una pausa inicial permite volver a la bienvenida. Al salir de una reevaluación se conserva el perfil anterior. `onResult` es una observación, también al reabrir. Nunca escribir `testCompleted` ni fabricar análisis clásicos. El control de activación está apagado por defecto. Al revertir, deshabilitar altas nuevas y mantener la lectura de borradores P1. No se han modificado estos cuatro archivos.

## Verificación reproducible

```bash
export KIANI_PROFILE_CAPTURES="$(mktemp -d)"
gradle :app:testDebugUnitTest --offline --max-workers=3 --no-configuration-cache --no-build-cache --rerun
```

| Ejecución local final | Aprobadas | Fallos | Omitidas |
|---|---:|---:|---:|
| Gradle, 59 clases, incluidas 74 pruebas del perfil | 238 | 0 | 0 |
| Reglas históricas, emulador local de Firestore con demo-kiani en 127.0.0.1 y puerto 8185 | 33 | 0 | 0 |

**271 pruebas únicas.** Se repitieron 50 de ellas en una JVM con política sin permisos de red. Los 59.049 patrones de respuesta (9 niveles × 3 variantes × 3⁷ combinaciones antes de la verificación) incluyen los 3.456 patrones binarios ya cubiertos. Son datos de ensayo y no se suman al total. Se alcanzaron los 105 retos. [PresentationAuditTest](../../app/src/test/java/com/example/ui/pedagogy/profile/PresentationAuditTest.kt) contrasta las soluciones de las variantes y la verificación. Se mantuvieron el banco clásico de 24 preguntas en 12 posiciones y las quince estrategias.

[ProfileHostTest](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileHostTest.kt) ejercita Room temporal con SQLite nativo, cierre y reapertura, recorridos de 11 y 12 actividades, desmontaje de Compose, cuenta inactiva y salidas obsoletas. Al principio dos pruebas nuevas agotaron el tiempo esperando respuestas de Room en el hilo simulado en pausa. Se procesó la cola principal de Robolectric durante la espera sin ampliar el plazo. Pasaron ambas por separado y la suite final completa. Algunos rechazos esperados en las reglas históricas siguen alcanzando el límite de expresiones del emulador.

No se generó APK. Falta probar la navegación real, recreación de Activity, muerte de proceso y accesibilidad en Android físico. El paso 3 sigue sin certificar.
