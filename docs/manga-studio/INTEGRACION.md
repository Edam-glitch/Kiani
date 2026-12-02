# Manga Studio en Kiani

Manga Studio es una práctica formativa sin conexión. En el modo invitado o de cuenta local se abre desde **Clases → Abrir Manga Studio**. También está disponible en el laboratorio y como formato Manga educativo de cuatro clases existentes. El capítulo de Derecho se abre desde la biblioteca de Manga Studio.

El ZIP incluye todos los archivos desarrollados y un parche binario de Git. Para reconstruir la rama usando ese parche, parte de un checkout limpio de `166255688c4924f76405b77570f809c14978b163` en la rama de integración y ejecuta `git apply --index /ruta/kiani-manga-pedagogico-v1.patch`.

## Compilación y contenido

1. Usa JDK 21, Gradle 9.3.1 y Android SDK Platform 36.1. Conserva la configuración de firma local de Kiani y sus parámetros habituales de compilación.
2. Ejecuta `gradle :app:compileDebugKotlin :app:testDebugUnitTest`. Para instalar una compilación de prueba, ejecuta `gradle :app:assembleDebug` con la configuración de desarrollo aprobada.
3. Los capítulos se encuentran en `app/src/main/assets/manga/<id>/`. Cada uno incluye `chapter.json`, `story.ink.json` y dos calidades de las páginas WebP.
4. Valida un capítulo contra `chapter-v1.schema.json` y compílalo con `python3 tools/manga/compile-stories.py /ruta/a/inklecate`. Si usas la versión .NET ensamblada, pasa `dotnet /ruta/a/inklecate.dll`. La opción `--check` detecta cuando el grafo publicado no coincide con Ink.

El rectángulo de página y el de cámara usan coordenadas normalizadas en el orden x, y, ancho, alto. En Android, el lector valida referencias de personajes, escenarios, preguntas y opciones. También valida el alcance y la aciclicidad del grafo. Los materiales se sirven exclusivamente desde los activos incluidos. Cuando una viñeta carece de rectángulo, se intenta resolver por canales de separación y se conserva la página completa si la detección no es fiable.

## Contratos de estudio

La decisión se procesa en Blade Ink y la salida de Ink se coteja con el capítulo. Se puede volver a las escenas ya visitadas o reiniciar para explorar otra rama. El progreso se comprueba mediante reproducción de la ruta y se guarda por perfil local y por edición del capítulo. El laboratorio tiene sesiones de práctica separadas de los perfiles.

Las recomendaciones del motor local, las preferencias de formato, el resultado previo y la ayuda utilizada intervienen en el andamiaje y las pistas. La puntuación de Manga Studio se mantiene en su propia práctica. La evaluación curricular, el contrato del banco importado y sus reglas de exposición y retención permanecen vigentes.

El borrador experimental de práctica reutiliza la interfaz `ExperimentalLocalTutor` y el validador `AdaptiveLessonDraft`. Solo se ofrece en una compilación privada DEBUG con implementación local disponible y edad declarada de 18 años o más. Es optativo. El borrador nunca sustituye el capítulo ni aporta claves o puntuación. Ante un fallo continúa disponible el currículo original. Las ilustraciones, el guion revisado y las evaluaciones instaladas son autocontenidas.

La narración utiliza voces sin conexión instaladas en Android. Los diálogos del capítulo de Inglés seleccionan una voz en inglés y la narración de otros capítulos usa español. Los ajustes de lectura incluyen papel claro, texto ajustable, movimiento reducido, ahorro de memoria y navegación de derecha a izquierda.

## Referencias y licencias

| Recurso | Procedencia | Uso y licencia |
| --- | --- | --- |
| PanelView | `wenn-id/panelview@ba86994fd8b8c99b62e960bccbeb51a576772f03` | MIT. Adaptación de ajuste de cámara, interpolación, máscara y canales de separación. El aviso está en `assets/licenses/panelview-mit.txt`. |
| Blade Ink Java | `com.bladecoder.ink:blade-ink:1.3.3`, referencia `5cdc05498a8f2d8779c6b736bb1ee3b76412d95d`, JAR SHA-256 `a45b776042cef7fc75bdda7c7698ae330c15c875aa7818536c828d7e780facf7` | Runtime local sin dependencias transitivas en el POM. El repositorio declara MIT y el POM declara Apache-2.0. Se conservan ambos textos en `assets/licenses/`. |
| Ink | `inkle/ink@4011b8c0a01828c61dd2331613c1038a3a5f294b` | MIT. Compilador usado para producir el JSON de Ink. Aviso en `assets/licenses/ink-mit.txt`. |
| Guiones y 20 ilustraciones | Creados para Manga Studio durante esta iteración. Los cinco juegos de cuatro escenas se generaron como arte original con ImageGen y se comprimieron en dos niveles. | Activos del proyecto, sin arte externo incorporado. La revisión comercial general de Kiani sigue el documento de cumplimiento existente. |
| Narración | Android TextToSpeech | Voces instaladas en el dispositivo. El paquete no redistribuye voces ni pesos. |

Se evaluaron el formato de storyboard de Comic Sol, la caché de Coil y el runtime Lottie ya usado en Kiani. Para capítulos instalados, las coordenadas definidas por el autor y la caché acotada conservan la geometría y el trabajo sin conexión con una sola dependencia nueva. El arte de la demo de PanelView se usó para verificar la referencia en navegador. Las capturas de referencia que se distribuyen con la entrega usan las ilustraciones originales del capítulo de Kiani.

El capítulo de Derecho se acota a Colombia y a peticiones respetuosas, constancia de recepción y respuesta de fondo. [SUIN-Juriscol, derecho de petición](https://www.suin-juriscol.gov.co/archivo/listado/derechodepeticionSUIN.pdf) · [Corte Constitucional, T-140 de 2021](https://www.suin-juriscol.gov.co/archivo/Llamado_de_atencion_T-140-21.pdf)

[PanelView](https://github.com/wenn-id/panelview) · [Blade Ink](https://github.com/bladecoder/blade-ink-java) · [Ink](https://github.com/inkle/ink)
