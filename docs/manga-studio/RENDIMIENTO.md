# Verificación y rendimiento de Manga Studio

El APK de depuración se compiló con Gradle 9.3.1, JDK 21 y Android SDK Platform 36.1. REA inspeccionó el APK por MCP. El paquete contiene 30 activos de Manga Studio y los cuatro textos de licencia de la integración. La comprobación comparó sus bytes con los archivos fuente.

## Validación ejecutada

| Prueba | Resultado |
| --- | --- |
| PanelView en Chromium | 146 comprobaciones de navegador y 13 de paridad aprobadas. El lector recuperó la segunda viñeta al reabrir la obra. |
| Ink original y Blade Ink Java | inklecate compiló los cinco capítulos. El runtime ejecutó diez recorridos, dos por capítulo, con la secuencia esperada. |
| Contrato JSON | Los cinco capítulos pasaron JSON Schema y la validación de estructura y referencias en Kotlin. |
| Pruebas específicas en Android | 6 de 6 aprobadas con Robolectric API 35. El recorrido de Derecho probó los tres modos, un deslizamiento, una decisión narrativa, una actividad, la retroalimentación y la evaluación final con resultado 2 de 2. |
| Suite completa de Kiani | 284 de 288 aprobadas. Persistieron cuatro fallos en pruebas de recompensas, progreso y acciones de Mochi ajenas al lector. |
| Reglas de Firestore | 8 de 8 aprobadas en un emulador local separado. |

Las capturas de Android se obtuvieron dibujando la jerarquía de Compose durante la prueba con gráficos nativos. Las tres capturas del lector original usan el mismo arte del capítulo **La fuente en silencio** para facilitar la comparación. La verificación en un teléfono físico, la escucha de voces instaladas y la inferencia con pesos reales quedan pendientes.

## Mediciones

| Medición | Alta | Ahorro |
| --- | ---: | ---: |
| Dimensiones de una página | 724 × 1086 px | 400 × 600 px |
| WebP de las diez páginas | 2.774.484 B | 768.022 B |
| Memoria de un bitmap decodificado | 3.145.056 B | 960.000 B |
| Primera solicitud al cargador, mediana de diez páginas | 29,351 ms | 9,407 ms |
| Solicitud desde caché, mediana de diez páginas | 0,169 ms | 0,255 ms |

La variante de ahorro reduce un 72,3 % los bytes WebP y un 69,5 % la asignación por bitmap. Las solicitudes se midieron en Robolectric e incluyen lectura y despacho de corrutinas. La asignación de un bitmap excluye texturas, el resto de la interfaz y otras tareas de Android.

- **Cámara de PanelView.** Chromium registró 62 intervalos y un p95 de 16,7 ms durante una muestra de transición. El tiempo configurado fue de 850 ms y pasó a cero con movimiento reducido.
- **Runtime de Ink.** En 500 recorridos medidos tras el calentamiento, la mediana fue de 0,112 ms y el p95 de 3,866 ms. Incluye instanciar el runtime desde JSON ya leído y recorrer la rama en JVM.
- **Caché Android.** LRU de 16 MiB en equipos regulares y 5 MiB cuando Android indica poca memoria. La precarga queda acotada a la siguiente página en equipos regulares.

Estas mediciones describen la máquina de prueba. El rendimiento de fotogramas, el consumo de batería y la memoria total en teléfonos siguen pendientes de medición.

## Reproducir

```bash
KIANI_STUDIO_EVIDENCE=/ruta/a/evidencia gradle :app:testDebugUnitTest --tests '*MangaStudio*'
java --class-path /ruta/BladeInk.jar tools/manga/VerifyInk.java app/src/main/assets/manga/*/story.ink.json
```

El ZIP conserva los resultados de Gradle, los JSON de medidas y los informes de REA junto a las capturas.
