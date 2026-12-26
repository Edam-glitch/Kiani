# OpenMAIC selectivo para autoría KALE (no servidor, no IA remota)

Esta herramienta valida la estructura Quiz/Scene del SDK oficial [OpenMAIC DSL](https://github.com/THU-MAIC/OpenMAIC/tree/e381647b94f6cca53a8b7dafba4dc1537900df04/packages/@openmaic/dsl) usando el paquete publicado **@openmaic/dsl 0.14.0**, con licencia MIT incluida. La revisión upstream consultada es `e381647b94f6cca53a8b7dafba4dc1537900df04`; el artefacto instalado está fijado por versión + integridad SHA-512 en package-lock.json, tiene cero dependencias de ejecución adicionales y un tamaño de tarball de 137361 bytes (575179 bytes descomprimido, 90 entradas), según npm pack. Es una herramienta de desarrollo, no se incorpora Node, el paquete, modelos o React en Android.

`fractions.scene.json` contiene **el contenido original de Kiani ya revisado** que estaba escrito en `OfflineLearningLibrary`; se transfiere a una escena Quiz de OpenMAIC sin alterar preguntas, respuestas ni explicaciones. El validador oficial verifica el contrato; un adaptador más estricto permite solo la escena y preguntas simples de respuesta única sin acciones, código, URLs, puntos, agentes o imágenes. Genera Kotlin nativo reproducible, consumido directamente por OfflineLearningLibrary y el lector existente. No acepta archivos del estudiante ni llama a servicios. No se confía en puntuación de terceros, no hay notas, Koins ni PII.

Reproducir desde la raíz del proyecto:
```sh
cd tools/kale-openmaic
npm ci --ignore-scripts --no-audit --no-fund
node --test *.test.mjs
node compile.mjs --check
```
Para regenerar el contenido, ejecuta `node compile.mjs`, revisa los cambios y ejecuta las pruebas Android. El compilador admite once escenas para diez cursos de KALE. Porcentajes usa `fractions` y Comprensión lectora usa `main-idea`. La práctica de Agua abre `water_cycle` desde su botón de estudio y mantiene `ecosystem` como ampliación y repaso programado. `PracticeReviewTest` verifica los enlaces de repaso e `IntegratedProfileTest` comprueba el acceso a ambas escenas desde Agua.
