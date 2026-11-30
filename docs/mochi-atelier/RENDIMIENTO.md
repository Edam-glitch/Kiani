# Mediciones del vestidor

## Búsqueda de catálogo en el host

Microprueba en JVM 21 x86_64, Intel Xeon Platinum 8573C. Se usaron los 176 diseños empaquetados y ocho consultas repetidas en el hilo principal del programa de prueba, alternando orden alfabético y de catálogo. Los tiempos aíslan `AtelierCatalog.search`; excluyen lectura del JSON, carga del APK, composición y dibujo. Cada variante recibió 10 000 llamadas de calentamiento y 30 000 llamadas medidas con `System.nanoTime`. Ambas devolvieron 945 000 resultados acumulados durante el ejercicio.

| Variante | Mediana por búsqueda | Percentil 95 |
|---|---:|---:|
| Normalización por consulta (`f0973c2`) | 50,062 µs | 137,816 µs |
| Claves normalizadas y orden preparados una vez | 6,582 µs | 67,177 µs |

`evidencia/catalog-benchmark.txt` conserva la salida con la versión indexada primero. El catálogo JSON ocupa 17 995 bytes sin comprimir. Las miniaturas usan dibujo vectorial local y un grid con composición perezosa. Solo la vista principal tiene movimiento continuo, las miniaturas de emotes se dibujan en una posición fija y el estudio usa un escenario más corto en ventanas de menos de 500 dp de alto. Los conjuntos se leen y escriben fuera del hilo de interfaz.

## Límites de la medición

Faltan perfiles de RAM, tiempos de fotograma, tamaños de APK firmados, sonido en altavoces físicos y ejecución en teléfonos de gama baja. Los resultados del host no anticipan tiempos en un equipo Android. El registro de Robolectric documenta las acciones de la prueba, el entorno de API y la fuente de las capturas.

## Repetir la microprueba

Con el compilador Kotlin 2.2.21 para JVM y `org.json:json:20250517` disponible localmente, ejecutar desde la raíz:

```sh
catalogo=app/src/main/assets/mochi/atelier_catalog.json
modelo=app/src/main/java/com/example/ui/components/atelier/AtelierModel.kt
kotlinc -classpath "$ATELIER_JSON_JAR" -include-runtime "$modelo" docs/mochi-atelier/AtelierBenchmark.kt -d /tmp/kiani-atelier-indexado.jar
java -cp "/tmp/kiani-atelier-indexado.jar:$ATELIER_JSON_JAR" com.example.ui.components.atelier.AtelierBenchmarkKt "$catalogo"
git show "f0973c2:$modelo" >/tmp/KianiAtelierModeloInicial.kt
kotlinc -classpath "$ATELIER_JSON_JAR" -include-runtime /tmp/KianiAtelierModeloInicial.kt docs/mochi-atelier/AtelierBenchmark.kt -d /tmp/kiani-atelier-original.jar
java -cp "/tmp/kiani-atelier-original.jar:$ATELIER_JSON_JAR" com.example.ui.components.atelier.AtelierBenchmarkKt "$catalogo"
```

`ATELIER_JSON_JAR` apunta al JAR de prueba. No es una dependencia de Android añadida por el módulo.
