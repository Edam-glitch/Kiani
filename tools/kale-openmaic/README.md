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

### Comprobación en Android de Presupuesto mensual

El compilador extrae ingresos, gastos y reserva del ejemplo de `budget.scene.json`.
Valida los totales y que queden al menos 50 disponibles para el ejercicio.
Si cambia la redacción, actualizar la plantilla de `finance.mjs`. Si cambian
los importes, revisar las expectativas de `OpenMaicBudgetUiTest` y esta guía.

1. Con TalkBack activo, abrir el ejemplo y comprobar que se leen juntos la reserva de 70 y el disponible de 150.
2. Pulsar «Reservar 50 más». Comprobar que se anuncian 120 y 100 y que la barra de reserva pasa a ser la más larga.
3. Girar el dispositivo y comprobar que se mantiene el reparto. Pulsar «Volver al ejemplo» y verificar que se recuperan 70 y 150.

`OpenMaicBudgetUiTest` comprueba los textos y la restauración de estado en Robolectric.
La locución de TalkBack y el giro físico requieren verificación en dispositivo.
