# Evidencia local · Code 2

12 de diciembre de 2026 UTC. Código y pruebas del commit [5acd2811c8d29af0bfd53f1e44fd94850133cdd6](https://github.com/Edam-glitch/Kiani/commit/5acd2811c8d29af0bfd53f1e44fd94850133cdd6), árbol Git `1242db5fa735d274868ae868970d353d1bb47994`. El padre directo es la base autorizada `c17637316e78d040b34fd617df1f8d233753e8aa`. Verificación en Linux, JDK 21, Gradle 9.3.1, Android SDK 36.1, build-tools 36.0.0, JUnit 4.13.2. Herramientas y dependencias preparadas fuera del código versionado.

## Resultados observados

| Ejecución | Pruebas correctas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| JVM y Robolectric heredadas, 45 clases | 164 | 0 | 0 | 0 |
| ProfileEngineTest | 12 | 0 | 0 | 0 |
| ChallengeBankTest | 2 | 0 | 0 | 0 |
| LegacyDiagnosticTest | 2 | 0 | 0 | 0 |
| Total Gradle, 48 clases | 180 | 0 | 0 | 0 |
| Firestore local, proyecto ficticio demo-kiani | 33 | 0 | 0 | 0 |

Se repitieron las 16 pruebas nuevas con JUnitCore en una JVM sin permisos de socket. Pasaron las 16, ya incluidas en las 180. La política local para JDK 21 permitía solo lectura del directorio de trabajo, lectura de propiedades, acceso a miembros declarados, reflexión y carga de clases. Se ejecutó con `-Djava.security.manager -Djava.security.policy==file:/ruta/local.policy`. Security Manager está deprecado y solo se utilizó en esa JVM de prueba. La aplicación no depende de esa política.

La primera comprobación por reflexión confundió el campo estático de estabilidad generado por Compose con un campo persistible. Se corrigió para revisar campos de instancia y se añadió verificación literal del transporte. Se repitieron las pruebas tras corregir y tras publicar el código.

El emulador registró denegaciones en casos negativos, entre ellas mensajes por alcanzar el límite de 1.000 expresiones. Las aserciones pasaron. Un rechazo por sí solo no demuestra qué condición específica lo produjo. Conviene que el responsable de reglas revise esas trazas por separado. Las reglas no cambiaron.

## Reproducción

Una vez disponibles las dependencias de Gradle y las imágenes de Robolectric en la caché local, desde la raíz del repositorio se puede repetir la tarea de pruebas sin crear APK.

```bash
gradle :app:testDebugUnitTest --rerun --offline --max-workers=3 --no-build-cache --no-configuration-cache
python3 - <<'PY'
from pathlib import Path
from xml.etree import ElementTree as ET
files = list(Path("app/build/test-results/testDebugUnitTest").glob("TEST-*.xml"))
for group in (files, [f for f in files if ".pedagogy.profile." in f.name]):
    print(len(group), {k: sum(int(ET.parse(f).getroot().get(k, 0)) for f in group)
                       for k in ("tests", "errors", "failures", "skipped")})
PY
```

Para la regresión de reglas se usaron copias sin cambios de `firestore.test.js` y `firestore.rules`, con acceso local a los directorios `app` y `tools`. Node 24, Firebase JS 11.10.0, rules-unit-testing 4.0.1 y emulador Firestore 1.19.8. Iniciar solo el emulador en la consola de pruebas y ejecutar el segundo comando desde otra consola en ese mismo directorio. Detener el proceso local al terminar.

```bash
java -jar firestore.jar --host 127.0.0.1 --port 8185 --project_id demo-kiani --rules firestore.rules
FIRESTORE_EMULATOR_HOST=127.0.0.1:8185 GCP_PROJECT=demo-kiani node --test firestore.test.js
```

## Cobertura y pendientes

- Se recorrieron los 128 patrones de acierto y error de siete tareas para nueve claves educativas y tres formas. Son 3.456 rutas, con error en la comprobación cuando aparece. Otros casos cubren comprobación acertada, omisiones, perfiles parciales y todos los puntos de interrupción de una sesión de doce turnos.
- Se verificaron las 105 tareas alcanzables, claves, alternativas, secuencias visuales, neutralidad de preferencias y hábitos, quince estrategias, trazabilidad, tiempos simulados con y sin demora, comparaciones y sesiones repetidas.
- Se probaron versión desconocida, duplicados, truncamiento, cambio de nivel, índices fuera de rango, intento extremo, estado final y restauración. El lector histórico validó los 24 enunciados, 96 opciones y continuidad de las nueve claves de nivel.
- Las regresiones existentes incluyen el controlador, la recomendación, el motor pedagógico, banco y manga, registro, Room, recuperación, navegación, componentes Compose y economía en sus flujos actuales. No prueban la integración de P1 con esas capas.
- `compile_applet` no está disponible en el entorno. No se ejecutaron APK, pruebas físicas, sincronización real, despliegues ni workflows. Faltan integración, validación pedagógica y comprobación completa descritas en el [contrato de integración](README.md).

## Inventario exclusivo de la rama

| Directorio | Archivos nuevos |
|---|---|
| `app/src/main/java/com/example/domain/pedagogy/profile/` | `ProfileModels.kt`, `ChallengeBank.kt`, `ProfileEngine.kt`, `Recommendations.kt`, `CheckpointCodec.kt`, `LegacyDiagnostic.kt` |
| `app/src/test/java/com/example/domain/pedagogy/profile/` | `ChallengeBankTest.kt`, `ProfileEngineTest.kt`, `LegacyDiagnosticTest.kt` |
| `docs/paso-3/` | `README.md`, `BANCO.md`, `VERIFICACION.md` |

Se añadieron doce archivos. Ningún archivo preexistente cambió. Este registro de rama sustituye, por indicación del propietario, la edición simultánea de DEVELOPMENT_LOG.md.
