# Kiani Educational Studio

Rama `rea/interfaces-pedagogicas-v1`, derivada de `integracion/kiani-invitado-paridad-v1` en `88c78f0`. El banco diagnóstico conserva sus IDs de formato, opciones, recuperación y calificación. Las incorporaciones curriculares de esta rama se habilitan en DEBUG. No se requieren permisos de red para los laboratorios ni para las actividades incluidas. La narración usa el motor de voz instalado en Android.

## Integración y compilación

1. Abre la rama con el JDK y el SDK Android definidos por Kiani y ejecuta `./gradlew :app:assembleDebug`. Para validar las interacciones, ejecuta `./gradlew :app:testDebugUnitTest --tests '*ScienceLab*' --tests '*LabComparison*' --tests '*MangaStudio*' --tests '*AdaptiveBank*'`.
2. En depuración, abre **Laboratorio** y elige un experimento. Anticipa el resultado, modifica un control, lee los instrumentos y comprueba tu predicción. En Clases, usa los temas de fracciones, ecuaciones lineales y cambios de materia para abrir los laboratorios afines. Prueba las actividades locales de cambios de materia y del agua.
3. Para integrar los cambios, abre una rama de validación desde el destino deseado y aplica los commits educativos en orden. Si el destino toca `OfflineLessonReader.kt` o `OfflineStudyPresentations.kt`, conserva el flujo y la calificación de la rama de destino al incorporar las nuevas actividades. Vuelve a ejecutar las pruebas específicas antes de solicitar integración.
4. El núcleo experimental está en `domain/education/ScienceLab.kt`. Para un nuevo modelo, define sus variables, unidades, medidas y explicación allí. Añade el dibujo del experimento a `ScienceLabScreen.kt` y pruebas de invariantes físicas o matemáticas. Los controles, los instrumentos, las predicciones y la realimentación se comparten.

## Paridad con los ocho contratos de Kiani

| Formato original | Interacción esperada | Implementación y prueba | Diferencia o limitación |
| --- | --- | --- | --- |
| `manga_narrativa` | Seguir una historia ilustrada, decidir y comprobar el aprendizaje | Manga Studio integrado en la base. Cinco capítulos con viñetas WebP, cámara, bifurcaciones, calificación formativa y progreso por perfil. Suite `MangaStudio` | El banco importado conserva su lector propio. Véase la matriz específica de [Manga Studio](../manga-studio/REFERENCIA.md) |
| `lectura_inmersiva` | Avanzar por una narración pedagógica sin perder el hilo | Conserva la lectura inmersiva curricular y la del banco, con escenas del contenido y narración local de Kiani | Sin ampliación de contenido ni prueba nueva de interacción para este formato |
| `debate_conversacion` | Considerar argumentos y elegir una intervención | Conserva el diálogo guiado curricular y las opciones, explicaciones y estabilidad de IDs del banco | Conversaciones escritas. Sin contraparte generativa |
| `simulacion` | Manipular variables, usar instrumentos y contrastar hipótesis | Ocho laboratorios Compose. Pruebas de fórmulas, invariantes y circuito interactivo | Modelos de alcance delimitado. No incluye constructor general de circuitos ni síntesis sonora |
| `exploracion_visual` | Consultar un diagrama o una representación y usar su evidencia | Conserva los diagramas de la práctica curricular y las guías visuales del banco. Laboratorios de geometría y funciones con manipulación directa | Los diagramas originales del banco conservan su alcance. Sin editor general de escenas |
| `juegos_educativos` | Manipular el orden, comprobar y recibir retroalimentación | Añade offline una secuencia interactiva del agua y reutiliza la vista de juego y su retroalimentación | Se amplía un tema. Sin validación nueva de gestos en Android para este formato |
| `casos_practicos` | Abrir evidencias y decidir con el expediente completo | Añade offline un caso ficticio de agua, con evidencias seleccionables y una consigna para justificar una decisión. Reutiliza la vista del caso del banco | Se amplía un tema. Sin validación nueva de gestos en Android para este formato |
| `audiovisual` | Examinar imágenes narradas con control de navegación | Añade offline una secuencia con ilustraciones ya autorizadas del ciclo del agua y voz instalada mediante la vista audiovisual del banco | Secuencia ilustrada de avance manual. Sonido de TTS pendiente de verificación física |

## Núcleo experimental

| Experimento | Variables y controles | Instrumentos o resultado |
| --- | --- | --- |
| Lanzamiento y conservación de energía | Velocidad vertical, gravedad, masa y animación temporal | Altura, velocidad y energías cinética y potencial bajo aceleración constante |
| Circuitos de corriente continua | Tensión, dos resistencias y configuración serie/paralelo | Resistencia equivalente, corriente y potencia |
| Onda sinusoidal | Amplitud, velocidad de fase y frecuencia | Onda animada, longitud de onda, período y amplitud |
| Óptica | Índices ópticos y ángulo ajustable también por gesto | Refracción según Snell y detección de reflexión interna total |
| Balance de laboratorio | Disponibilidad y proporción de reactivos | Agua formada y paquetes restantes respetando la conservación de átomos |
| Función lineal | Pendiente, ordenada y posición sobre gráfica | Gráfica, par ordenado y relación lineal |
| Geometría | Posición arrastrable del vértice, base y altura | Área y perímetro del triángulo |
| Fracciones | Numeradores y denominadores de ambos operandos | Barras con unidades compartidas y comparación exacta, incluso de fracciones impropias |

Los ocho modelos tienen cobertura en `ScienceLabTest`. La configuración se conserva frente a la recreación de la pantalla mediante el estado guardado de Compose. El laboratorio no mantiene un historial persistente de experimentos tras salir de la sesión. Quedan fuera la química abierta con reactivos arbitrarios, el montaje libre de componentes, la edición avanzada de gráficas y la producción de audio a partir de ondas.

## Modelo local

El contrato [lab-comparison-v1.schema.json](lab-comparison-v1.schema.json) admite dos vectores de índices enteros y el ID del modelo nativo. El lector Kotlin rechaza propiedades desconocidas o repetidas, documentos demasiado largos, tamaños o índices fuera del modelo y más o menos de un cambio entre A y B. Se reutiliza la interfaz de inferencia local ya existente. La opción requiere DEBUG, edad declarada de al menos 18 años, proveedor local disponible y acción explícita. Solo se usa el tema del experimento y si el currículo recomendó repaso. La máquina científica calcula las consecuencias con los modelos incluidos. Ante una salida inválida se conserva el experimento curricular. El contrato no abarca generación automática para todos los formatos. La ejecución con pesos reales sigue pendiente.

## Licencias y evidencia

- PhET se usó como referencia funcional de variables manipulables, instrumentos y verificación. El contenido regular se ofrece con condiciones no comerciales. Los modelos Compose son independientes y no empaquetan código ni recursos de PhET. [Licencias de PhET](https://phet.colorado.edu/en/licensing).
- H5P y JSXGraph se estudiaron para las vistas por formato y los controles gráficos. Esta rama usa los componentes ya integrados en Compose sin añadir esos runtimes. Las licencias individuales de las actividades H5P dependen de su contenido y componentes. [H5P Standalone](https://github.com/tunapanda/h5p-standalone) · [JSXGraph](https://github.com/jsxgraph/jsxgraph).
- La entrega conserva los avisos de PanelView, Ink y Blade Ink en `app/src/main/assets/licenses/` y las imágenes de Manga Studio. No se añaden imágenes ni archivos sonoros de terceros. [Licencias de Manga Studio](../manga-studio/INTEGRACION.md).
- La prueba `ScienceLabComposeTest` acciona el control real del circuito y verifica que el instrumento cambia de 12 Ω a 3 Ω, luego verifica la explicación. Con `KIANI_EDUCATION_EVIDENCE` apuntando a un directorio existente, guarda dos capturas del entorno Android simulado. Las pruebas de UI usan Robolectric API 35. No sustituyen una medición de frecuencia de imagen, memoria o accesibilidad en un teléfono.
- `tools/education/MeasureScienceLab.java` mide 16.000 muestras del núcleo después de 8.000 iteraciones de calentamiento. En JDK 21 local la mediana fue 451 ns y el percentil 95 fue 1.023 ns. El resultado mide solo `ScienceLab.sample` en JVM de escritorio. Para repetirlo, compila con `javac -cp "<clases-Kotlin>:<kotlin-stdlib.jar>" -d <salida> tools/education/MeasureScienceLab.java` y ejecuta `java -cp "<salida>:<clases-Kotlin>:<kotlin-stdlib.jar>" com.example.domain.education.MeasureScienceLab`.
