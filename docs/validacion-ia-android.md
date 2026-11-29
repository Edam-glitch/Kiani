# Validación de IA local en Android

El trabajo parte del commit 639a011 de `integracion/kiani-invitado-paridad-v1`. Se usó llama.cpp b4855, revisión 7ab364390f92b0b8d83f69821a536b424838f3f8, con los GGUF ya admitidos por Kiani V4. [Rama privada](https://github.com/Edam-glitch/Kiani/tree/codex/validacion-ia-android) · [Commit base](https://github.com/Edam-glitch/Kiani/commit/639a011f7155785c64a0c3adda34f558c2e501a1)

## Cambios comprobados

- El JNI usa la función de limpieza de caché de la revisión fijada. El código anterior fallaba al compilar con sus cabeceras reales. Se reprodujo además el error «V cache quantization requires flash_attn» con pesos reales. La configuración ligera conserva K en Q8 y V en F16 para que funcione con el backend CPU.
- El borrador usa modo de clase, el material y el ejemplo originales del currículo. La gramática acota la generación a objetivo, explicación, ejemplo, actividad y repaso. La ruta descarta resultados sin tokens nativos y borradores que agotan su presupuesto. El motor conserva una sola operación a la vez, libera el modelo al terminar y solicita cancelación al cerrar el flujo.
- El muestreo comprueba primero el token elegido y solo aplica la gramática al vocabulario completo cuando hace falta. La clase usa un máximo de 224 tokens y prescinde de la consulta a RAG porque la fuente curricular ya va en la entrada. La variante privada conserva el control por edad, la comprobación SHA-256, la moderación de salida y el filtro de contactos y datos personales.
- Se corrigió un error de tipos de la rama base al comprobar si una ficha de invitado tenía un repaso pendiente.

## Evidencia de ejecución

### Inferencia nativa en Linux x86_64

Se descargaron dos GGUF del manifiesto existente y se verificaron los bytes y el SHA-256 de ambos. Primero se hicieron 18 generaciones exploratorias con la CLI real de b4855, seis con la instrucción anterior y doce con el primer ajuste estructurado. Después se compiló el JNI de producción para Linux y se lo invocó desde una clase Java de prueba. Las cuatro entradas principales fueron fracciones, energía en un ecosistema, verificación de fuentes y porcentajes. Las muestras de Linux compitieron por CPU con Gradle y el emulador. Sus tiempos describen esa sesión.

| GGUF | Bytes | SHA-256 verificado |
| --- | ---: | --- |
| SmolLM2 360M Q4_K_M | 270 590 880 | `2fa3f013dcdd7b99f9b237717fa0b12d75bbb89984cc1274be1471a465bac9c2` |
| Qwen 2.5 0.5B Q4_K_M | 491 400 032 | `74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db` |

| GGUF | Generaciones con tokens | Tiempo total por generación | RSS máximo del proceso | Cancelación y recuperación |
| --- | ---: | ---: | ---: | --- |
| SmolLM2 360M | 5 | 22,0–206,5 s | 395 MiB | Se canceló después de recibir texto y la siguiente generación devolvió 202 tokens. |
| Qwen 2.5 0.5B | 5 | 25,7–54,6 s | 648 MiB | Se canceló después de recibir texto y la siguiente generación devolvió 186 tokens. |

Cada ejecución usó contexto de 1024, lote de 64, dos hilos, CPU y un límite de 224 tokens. El tiempo incluye carga y decodificación. El RSS de Linux incluye el proceso Java y el mapeo de los pesos. La prueba confirmó cero handles nativos después de cada intento en ambos modelos.

La revisión manual exigió hechos correctos, cinco secciones aprovechables, un ejemplo coherente, una actividad resoluble sin respuesta incluida y un repaso pertinente. Ninguno de los cuatro temas cumplió todos los criterios con los dos pesos ligeros probados. La repetición posterior a la cancelación se usó para medir recuperación, y se excluyó del recuento educativo.

| Caso | SmolLM2 360M | Qwen 2.5 0.5B |
| --- | --- | --- |
| Fracciones | Llamó a la fracción «un entero complejo» y cortó la regla antes de terminarla. | Conservó el ejemplo de la arepa, pero cortó la explicación y el repaso. |
| Ecosistema | Atribuyó al animal la energía que recibe la planta y alcanzó el límite de tokens. | Conservó la dirección del ejemplo, pero produjo un ejemplo cortado y un repaso sobre cómo escribir la clase. |
| Fuentes | Produjo una explicación incoherente y alcanzó el límite de tokens. | Mencionó criterios pertinentes, pero repitió objetivo y actividad, y explicación y repaso. |
| Porcentajes | Conservó el cálculo del ejemplo, repitió secciones y dejó el reto sin una consigna utilizable. | Conservó las cifras del ejemplo, pero afirmó que 25 % equivale a 1/40. |

### Comparación adicional con Qwen 2.5 1.5B

Tras reanudar la sesión, se probó el Qwen 2.5 1.5B Q4_K_M del catálogo. El archivo de 1 117 320 736 bytes coincidió con el SHA-256 `6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e`. La ejecución Linux usó contexto de 1024, lote de 64 y dos hilos. Se hizo con Gradle y el emulador detenidos. Los tiempos de las primeras dos filas se midieron con una carga de trabajo distinta.

Completó cinco generaciones de 174 a 185 tokens, incluida la recuperación después de cancelar una solicitud en la que ya había devuelto texto. Los tiempos totales estuvieron entre 11,0 y 11,6 s y el pico RSS fue de 1 239 MiB. Quedaron cero handles nativos tras cada intento.

Se ejecutó el parser compilado de la aplicación sobre los cuatro borradores principales de cada modelo y se aplicó el límite de tokens. El parser y el límite aceptaron 1/4 con SmolLM2 360M, 3/4 con Qwen 0.5B y 4/4 con Qwen 1.5B. Esta comprobación cubre la estructura y los filtros del parser sobre texto generado en Linux.

La revisión pedagógica del 1.5B aprobó 0/4. El caso de fracciones conservó un ejemplo correcto de 1/2 y 3/6, pero dejó la regla cortada. En ecosistemas truncó la explicación y el ejemplo. En fuentes reprodujo criterios pertinentes, pero dejó incompleto el ejemplo. En porcentajes afirmó que un 25 % reduce el precio a la mitad. El catálogo exige al menos 3000 MiB totales para ese modelo, además del presupuesto de RAM disponible. Su consumo medido y el error educativo mantienen pendiente la validación para celulares de bajos recursos.

### Android

Se ejecutó el mismo código JNI, compilado con NDK para x86_64, dentro de ART mediante `app_process` en un AVD Android 9 (API 28). El AVD tenía 2304 MiB configurados, 2 vCPU y emulación por software sin KVM. ADB confirmó el SHA-256 del GGUF de Qwen 2.5 0.5B dentro de Android. El contexto de 1024 usó 9,19 MiB de caché KV y 37,31 MiB de búfer de cómputo. Con contexto de 512 y lote de 32, el motor reservó 4,59 MiB y 18,66 MiB, respectivamente.

| Sonda Android | Contexto / lote / hilos | Tokens devueltos | Prefill | Tiempo total | Pico RSS |
| --- | ---: | ---: | ---: | ---: | ---: |
| Entrada mínima | 512 / 32 / 1 | 4 | 79,8 s | 213,5 s | 586 MiB |
| Fracciones, entrada abreviada | 1024 / 64 / 2 | 8 | 138,9 s | 335,0 s | 592 MiB |

Ambas sondas devolvieron texto, cerraron sin error y liberaron los handles nativos. El RSS se leyó de `/proc/self/status`. Los intentos se solaparon y las entradas fueron distintas. Los tiempos sirven para describir la ejecución en el AVD y carecen de validez como benchmark de un teléfono.

La corrida de la clase completa quedó sin resultado terminal cuando se pausó el entorno. El arranque del AVD quedó en `vold.decrypt=trigger_post_fs_data` y ADB devolvió `Service package: not found`. Se pudo ejecutar el JNI desde ART, mientras que la instalación y la instrumentación del APK quedaron pendientes. La clase de cinco secciones se observó en la ejecución nativa de Linux.

### Suite y protecciones

- La prueba del JNI con mocks comprobó ensamblado UTF-8, liberación de handles y una carrera de cancelación. También compiló el JNI de diagnóstico. Es una comprobación de regresión separada de las corridas con pesos.
- Firestore ejecutó 8/8 pruebas de reglas con el proyecto demo local. Se usó el puerto 8185 porque 8085 estaba ocupado en este entorno.
- `compile_applet` no está disponible en este entorno de Codex. La compilación se ejecutó con el SDK, NDK y Gradle de Android.
- `:app:assembleDebug` y `:app:assembleDebugAndroidTest` completaron con `-PkianiLocalAi=true`. Se verificó el manifiesto de modelos y las bibliotecas JNI en el APK para ARM64, ARMv7 y x86_64.
- `:app:compileReleaseKotlin` compiló la variante release por defecto con el adaptador local deshabilitado.
- En el primer intento de `:app:testDebugUnitTest` se observaron 81 fallos por falta de espacio temporal. La repetición con almacenamiento temporal en RAM ejecutó 280 pruebas, con 276 aprobadas y 4 fallidas. Pasaron las 17 pruebas de `AdaptiveLessonDraftTest`, `LocalGenerationBoundaryTest`, `LocalInferenceBudgetTest`, `ExperimentalTutorRoutingTest` y `GuestTutorRouterTest`.
- Fallos restantes de la suite general. `GuestAcademicRewardsTest` obtuvo 1255 en vez de 1155. `GuestProgressStoreTest` obtuvo 280 en vez de 180. Dos casos de `LocalMochiActionsTest` esperaban una lista de un elemento y recibieron más de uno.

## Repetir la instrumentación privada

1. Ejecutar `python3 tools/local-ai/import_v4.py` y `bash kiani-local-ai/scripts/setup_llama_cpp.sh`. Preparar Android SDK 36.1, NDK 27.1.12297006, CMake 3.22.1 y Gradle 9.3.1.
2. Ejecutar `python3 kiani-local-ai/scripts/fetch_hf_manifest.py` y colocar el manifiesto en `app/build/generated/local-ai/assets/local-ai/kiani_models_manifest.json`. Compilar e instalar la variante debug con `-PkianiLocalAi=true`.
3. Instalar explícitamente el GGUF elegido y verificar su tamaño y SHA-256 contra el manifiesto. La instrumentación usa el archivo en `files/kiani_models/` del proceso de la aplicación. Para comparar modelos, mantener instalado únicamente el modelo de la corrida o pasar su ID esperado.
4. Ejecutar la prueba con ADB conectado a un dispositivo compatible.

    ```sh
    gradle -PkianiLocalAi=true :app:connectedDebugAndroidTest \
      -Pandroid.testInstrumentationRunnerArguments.class=com.example.data.ai.RealLocalInferenceTest \
      -Pandroid.testInstrumentationRunnerArguments.kianiRealInference=true \
      -Pandroid.testInstrumentationRunnerArguments.kianiExpectedModel=qwen2.5-0.5b-instruct-q4_k_m
    ```

    `KianiRealInference` registra identidad del modelo, tokens, carga y verificación, prefill, decodificación, tiempo total, contexto, lote, hilos y PSS muestreado. El archivo de caché de la prueba guarda los borradores de los casos fijos para revisión factual. Se puede leer con `adb shell run-as com.aistudio.menti.kxrzpm cat cache/kiani-inference-evidence.txt`. La frecuencia de muestreo puede omitir picos breves.

## Pendientes

- Medir el flujo de la aplicación en teléfonos ARM64 físicos, incluido un equipo de aproximadamente 2 GB, con PSS, latencia, repetición, cancelación y comportamiento bajo presión de memoria y temperatura. La admisión actual sigue limitada a procesos de 64 bits.
- Ampliar la evaluación docente por asignatura y nivel. Una respuesta puede cumplir el esquema y conservar un ejemplo correcto mientras incluye una explicación imprecisa, instrucciones copiadas u oraciones cortadas. Mantener la función limitada a pruebas privadas de adultos mientras se verifica su calidad y seguridad.
- Ejecutar la instrumentación del APK en un Android con gestor de paquetes operativo. Queda pendiente comprobar de extremo a extremo en Android una clase completa, el PSS de la aplicación y la recuperación después de cancelar. También quedan los cuatro fallos de la suite general ajenos a inferencia.
