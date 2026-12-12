# Fase 2 · Registro de pruebas e inventario de Code 2

12 de diciembre de 2026 UTC. Rama `codex/kiani-paso-3-perfil-educativo` de Edam-glitch/Kiani. Código y pruebas en [bf2c2a4b938458c7a7b1560931f86615303f397d](https://github.com/Edam-glitch/Kiani/commit/bf2c2a4b938458c7a7b1560931f86615303f397d), árbol `50bceedf8f8efa051694ed7198c6a30578893f04`. Padre directo [be4f967d23e583ad2137981572b9d0c9c86e6343](https://github.com/Edam-glitch/Kiani/commit/be4f967d23e583ad2137981572b9d0c9c86e6343). El segundo commit aporta únicamente documentación y capturas. Este registro de rama mantiene intacto `DEVELOPMENT_LOG.md`.

## Ejecutadas y aprobadas

Se usaron exclusivamente casos ficticios. Linux, JDK 21, Gradle 9.3.1, Android SDK 36.1, JUnit 4.13.2 y Robolectric con gráficos nativos API 36 en las pruebas Compose nuevas. La ejecución previa a los cambios pasó 180 pruebas en 48 clases. La final pasó **197 pruebas en 51 clases**, con cero fallos, errores u omisiones. Se leyeron los atributos de los informes JUnit XML.

| Grupo final | Pruebas aprobadas | Alcance |
|---|---:|---|
| Resto de pruebas previas | 164 | Regresión de la aplicación disponible en `testDebugUnitTest`. |
| `ProfileEngineTest`, `ChallengeBankTest` y `LegacyDiagnosticTest` | 16 | Motor P1 y sus 3.456 recorridos, claves de 105 retos, las 24 preguntas y 12 posiciones heredadas, compatibilidad y checkpoints. |
| [ProfileSessionTest](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileSessionTest.kt) | 10 | Eventos inválidos, dobles, simultáneos, recuperación, reintentos, privacidad entre ámbitos, confirmación, omisiones y preferencias sin evidencia de desempeño. |
| [PresentationAuditTest](../../app/src/test/java/com/example/ui/pedagogy/profile/PresentationAuditTest.kt) | 2 | Barrido de 105 tarjetas y correspondencia de opciones y resultados en 3.456 rutas de presentación. |
| [ProfileExperienceTest](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileExperienceTest.kt) | 5 | Composición, interacción, lectura simulada, selección, pausa, cancelación, informe y repaso, comparación, teclado, giro simulado mediante otra configuración, fallo de guardado y contraste. |
| Reglas existentes en emulador local independiente | 33 | `node --test firestore.test.js` con proyecto ficticio `demo-kiani` y puerto local 8185. Cero fallos, cancelaciones u omisiones. |

**Total de casos distintos en ambas suites finales, 230.** El número excluye la ejecución de base, las repeticiones de pruebas y los casos internos de las matrices. En la prueba de reglas se usaron copias locales de las reglas y pruebas sin cambios. Varias denegaciones de casos negativos informaron del límite de 1.000 expresiones. La aserción de rechazo puede pasar sin aislar la condición causante. Conviene revisar esas trazas con el responsable de reglas. No se accedió a un proyecto remoto.

### Repetición sin permisos de red

Pasaron 28 de las 197 en una JVM de prueba independiente con JUnitCore. Fueron las 16 de dominio, las 10 de sesión y las 2 de auditoría. Se usó la política desechable de [verificación de P1](VERIFICACION.md) en JDK 21, sin permisos de socket. El Security Manager está deprecado. No es una dependencia de Kiani. La suite Compose se ejecutó con Gradle fuera de línea y dependencias ya presentes, fuera de esa JVM restringida. No se deduce de ello una validación de toda la app en modo avión.

## Simulaciones y controles internos

- Se recorrieron 9 niveles × 3 formas × 128 patrones de acierto o error para los siete primeros retos. Se envió una preferencia o hábito por formulario y, cuando hubo comprobación, una respuesta incorrecta en ella. Se comprobó la secuencia de aciertos contra el patrón y la terminación en 11 o 12 pasos. Son 27 rutas de 11 y 3.429 de 12. Las omisiones, cambios de selección y la comprobación acertada se ensayan por separado. No se afirma cobertura exhaustiva de toda combinación subjetiva.
- En esas rutas hubo 27.621 posiciones de clave, con frecuencias visibles de 6.986, 6.837, 6.902 y 6.896. En la secuencia de retos, excluidos los formularios, se pasó de 144 rutas con cuatro claves seguidas en una posición a cero. E1 conserva el texto de la respuesta correcta y las cuatro identidades en los 105 casos. Se controlaron unicidad, límites de palabras, equivalencia de fichas y ausencia de la explicación en el texto narrable.
- Doce hilos intentaron confirmar el mismo estado. El almacén avanzó una sola respuesta. Se simuló escritura fallida antes de guardar, pérdida del acuse después de escribir, intentos de otra ventana, cambio de cuenta con eventos tardíos, reapertura mediante otra instancia sobre la misma RAM y rechazo de datos incompatibles. Un fallo al confirmar el nuevo perfil deja disponible el anterior.
- Las pruebas de pantalla comprueban acciones en Compose. La primera vuelta completa se hizo con controles visibles. En la segunda se aceleraron las respuestas enviando eventos al controlador y se volvió a la UI para confirmar y comparar. La voz se sustituyó por un lector en memoria. Las comprobaciones de teclado usaron foco solicitado y dos teclas. Se revisaron diez pares de colores en doce variantes del tema.

## Fallos encontrados y corregidos

En el primer ensayo de Compose fallaron los cuatro casos de entonces por un método inválido generado con una salida etiquetada dentro de `key`. Se extrajo `ProfileBody`. En la siguiente ejecución fallaron tres casos por esperas de captura de ventana y modo de entrada del teclado. Se cambió a dibujar la vista en un bitmap con el entorno inactivo y se solicitó explícitamente teclado en la prueba. Se repitieron los casos y la suite completa. Los fallos intermedios no permanecen en la ejecución final.

## Comprobaciones estáticas

- El diferencial con la base se limita a archivos añadidos bajo los tres directorios del inventario. `git diff --check` sin incidencias. Los disparadores de envío de los workflows existentes no seleccionan esta rama.
- Se revisaron dependencias y llamadas de los seis archivos de producción. Sin cliente de red, IA, registro de respuestas, base de datos, reloj de evaluación ni permisos nuevos. El diagnóstico clásico y los archivos de dominio son idénticos a la base.
- No se generó APK. Ningún cambio de Gradle, temas, recursos compartidos, registro, workflows, infraestructura o esquema.

## Bloqueadas y pendientes

`compile_applet` no está instalado en el entorno. No se ejecutaron `androidTest`, instalación ni pruebas físicas, que exigirían artefactos Android fuera de la autorización. Faltan registro y navegación reales, migración, Room, ciclo de vida del ViewModel, muerte de proceso, aislamiento real por cuenta, TalkBack, síntesis de voz local, rendimiento en dispositivos modestos y validación docente. Los resultados anteriores no certifican el paso 3.

## Reproducción

Con las dependencias e imágenes ya en caché, ejecutar desde la raíz. La variable de capturas es opcional y debe apuntar a una carpeta temporal existente. Sin ella no se exportan imágenes.

```bash
export KIANI_PROFILE_CAPTURES="$(mktemp -d)"
gradle :app:testDebugUnitTest --offline --max-workers=3 --no-configuration-cache --no-build-cache --rerun
python3 - <<'PY'
from pathlib import Path
from xml.etree import ElementTree as ET
files = list(Path("app/build/test-results/testDebugUnitTest").glob("TEST-*.xml"))
for group in (files, [f for f in files if ".ui.pedagogy.profile." in f.name],[f for f in files if ".domain.pedagogy.profile." in f.name]):
    print(len(group), {k: sum(int(ET.parse(f).getroot().get(k, 0)) for f in group)
                       for k in ("tests", "errors", "failures", "skipped")})
PY
```

Para filtrar la presentación, añadir `--tests 'com.example.ui.pedagogy.profile.*'` a la tarea de Gradle. La [verificación anterior](VERIFICACION.md) detalla los comandos del emulador Firestore local 1.19.8 con Node 24. El transporte y las reglas no se alteraron. Las capturas se generan en los ensayos de `ProfileExperienceTest` a partir de `LocalView.draw(Canvas(bitmap))` y se conservan en PNG. No son fotografías ni validación de hardware.

## Inventario completo · 23 archivos añadidos

- [Producción](../../app/src/main/java/com/example/ui/pedagogy/profile/) — `MochiGuide.kt`, `ProfileContent.kt`, `ProfileExperience.kt`, `ProfileQuestions.kt`, `ProfileResults.kt` y `ProfileSession.kt`.
- [Pruebas](../../app/src/test/java/com/example/ui/pedagogy/profile/) — `PresentationAuditTest.kt`, `ProfileExperienceTest.kt` y `ProfileSessionTest.kt`.
- [Documentación](./) — [EXPERIENCIA-INTERACTIVA.md](EXPERIENCIA-INTERACTIVA.md), [ARQUITECTURA-PRESENTACION.md](ARQUITECTURA-PRESENTACION.md), [ACCESIBILIDAD.md](ACCESIBILIDAD.md), [CONTRATO-INTEGRACION.md](CONTRATO-INTEGRACION.md) y este `PRUEBAS-FASE-2.md`.
- [Evidencias](evidencias/) — `bienvenida.png`, `preferencias.png`, `datos.png`, `pausa.png`, `perfil.png`, `motivo.png`, `comparacion.png`, `texto-grande.png` y `horizontal.png`.

**Plan maestro.** Fase 2 independiente del paso 3. Pasos 1 y 2 certificados, 10 restantes. El 2.5 sigue con Code Prime. Prioridad inmediata, autorizar y validar la integración reversible. Continuar con paso 3.
