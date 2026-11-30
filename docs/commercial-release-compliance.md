# Control de licencias y lanzamiento comercial de Kiani

Revisión inicial: 2026-11-27. Estado: NO APROBADO para lanzamiento público. No constituye dictamen jurídico ni auditoría completa de la cadena de suministro.

## Política obligatoria
- Toda dependencia, recurso artístico, voz, fuente, modelo, corpus, paquete educativo y código importado requiere origen, versión/commit, licencia concreta, permisos de redistribución y uso comercial, obligaciones de aviso y revisión de dependencias transitivas. Registrar también hash de binarios externos y derechos de voz/imagen cuando corresponda.
- Preferir MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause, CC0 y, para recursos, CC-BY-4.0 con atribución. No incorporar material NC, sin licencia o con procedencia dudosa. Copyleft no significa prohibición comercial, pero no incorporar GPL/AGPL ni otros términos potencialmente incompatibles con distribución propietaria sin revisión jurídica y autorización explícita.
- Una licencia de repositorio no cubre automáticamente modelos, corpus, fuentes, ilustraciones o dependencias; una descarga gratis tampoco otorga derechos de redistribución. Las plataformas y APIs se revisan separadamente por condiciones, privacidad, público permitido, costes y uso de resultados.
- No copiar marcas, personajes, música, interfaces o contenido protegido de otros productos. No usar nombres o voces de terceros de manera que implique patrocinio; verificar marca Kiani/Koins/Mochi antes de registro/publicación.

## Inventario inicial de componentes incorporados
| Componente | Versión/origen | Licencia o régimen | Estado |
|---|---|---|---|
| QuizApp assessment drawables | KeyboardException/QuizApp f35857e3b1cc01cb846346f4e7ee8d0335a55180 | MIT | Three original XML drawables verified identical by Git blob hashes; MIT notice in assets/licenses/quizapp-mit.txt; native palette at runtime; no server, accounts, third-party brand or demo questions imported |
| Lottie Compose | 6.6.7; https://github.com/airbnb/lottie-android | Apache-2.0 | Licencia empaquetada en assets/licenses/lottie-apache-2.0.txt; avisos transitivos pendientes |
| Jetsurvey (adapted survey source) | android/compose-samples v2024.05.00 | Apache-2.0 | Original copyright notices retained; license in assets/licenses/jetsurvey-apache-2.0.txt; not the standalone sample app |
| Adaptive personality engine (Kotlin specialization) | davidcagoh/mbti-quiz-adaptive-engine at 543d94e7eb62359f3ee51429dc3ec184c2843d17 | MIT | Upstream Bayesian math and variance/information selection adapted for local preference probes; original MIT notice in assets/licenses/adaptive-engine-mit.txt; no original questions, MBTI labels, Python or remote runtime; not calibrated psychometrics |
| Konfetti Compose | 2.2.0; DanielMartinus/Konfetti | ISC | License in assets/licenses/konfetti-2.2.0.txt; dependency resolution and transitive audit pending |
| Kenney UI Audio | click4.wav, rollover2.wav, switch12.wav from Calinou/kenney-ui-audio | CC0 | Original Git blob hashes verified; bundled WAV and license; playback/official pack listening review pending |
| CommonMark Java | 0.24.0; https://github.com/commonmark/commonmark-java | BSD-2-Clause | Licencia empaquetada en assets/licenses/commonmark-bsd-2-clause.txt |
| Kenney Interface Sounds | 3 Ogg; docs/mochi-asset-licenses.md | CC0 declarado por origen y manifiesto | Procedencia y huellas blob registradas; revalidar con paquete oficial antes de publicar |
| Compose/AndroidX, coroutines Kotlin | gradle/libs.versions.toml | Principalmente Apache-2.0 | Inventario de artefactos resueltos y avisos pendiente |
| Firebase Android SDK, Google Identity/Play Integrity | Gradle y SDK de sistema | Mezcla de software abierto y servicios con términos propios | Revisar cada artefacto; no clasificar toda la plataforma como software libre |
| Android TextToSpeech/SoundPool | API del dispositivo | API de plataforma; motor de voz instalado por usuario | No redistribuye pesos ni voces de terceros; verificar términos del proveedor antes de cualquier exportación comercial de audio |
| Código/arte local Mochi, Koins, cómic y preguntas originales | repositorio Kiani | Contenido propio del proyecto, sujeto a revisión de derechos | Revisar procedencia de todos los activos anteriores y banco importado antes de publicar |

H5P e Ink todavía no tienen runtime incorporado; hay adaptador limitado de datos H5P. No se aprueba ningún paquete de terceros solo por la licencia del runtime.

## Voz neuronal: no autorizada para empaquetado todavía
- Sherpa-ONNX: proyecto Apache-2.0, pero versiones anteriores incluyen dependencias GPL (eSpeak NG/piper-phonemize); issue https://github.com/k2-fsa/sherpa-onnx/issues/3731 y releases. Verificar binario Android exacto, componentes y modelo compatible antes de decidir.
- Piper es_MX claude high: ficha https://huggingface.co/rhasspy/piper-voices/blob/main/es/es_MX/claude/high/MODEL_CARD declara dataset Apache-2.0. La procedencia final de las grabaciones/consentimiento y cadena de entrenamiento no está acreditada por la ficha sola. No descargar ni distribuir pesos todavía.
- El runtime piper1-gpl es GPL, lo cual permite uso comercial pero añade obligaciones de distribución; no incorporar en Kiani propietaria sin decisión específica. Ver https://github.com/OHF-Voice/piper1-gpl/blob/main/docs/COMMERCIAL_USE.md y LICENSING.md.
- Mantener narración local del dispositivo mientras se evalúan alternativas y realizar escucha comparativa real. Una voz más natural no debe introducir restricciones legales ni datos personales enviados a servicios no aprobados.

## Bloqueador de producto: IA y menores
- Gemini API Additional Terms (vigentes desde 23-03-2026): https://ai.google.dev/gemini-api/terms ; requisitos de edad prohíben uso en aplicaciones dirigidas o probablemente accesibles por menores de 18.
- Firebase AI Logic: https://firebase.google.com/docs/ai-logic/data-governance ; aplica términos de Google Cloud y proveedor de modelo. Google Cloud https://cloud.google.com/terms/service-terms sección 17(d) contiene restricción equivalente. Cambiar de Spark a Blaze o de Gemini Developer API a Agent Platform no resuelve por sí solo.
- NO publicar ni distribuir para público escolar/menores con la integración actual. No considerar un control de edad dentro de la aplicación como autorización suficiente. Conservar pruebas privadas del propietario adulto, sin incorporar menores, mientras se estudia reemplazo de IA generativa por proveedor/modelo y despliegue con términos compatibles, o experiencia local independiente. Revisar todas las rutas IA (clases, tutor, diagnóstico alternativo y mascota), privacidad y seguridad antes de lanzamiento. No retirar Firebase Auth/Firestore indiscriminadamente; son servicios distintos.
- No se han modificado las condiciones de cuenta ni habilitado cobros, y no se ha migrado aún Gemini.

## Puertas de publicación
- [ ] Resolver restricción de IA para el público previsto con evidencia de términos aplicables.
- [ ] Revisar árbol resuelto releaseRuntimeClasspath, licencias de cada artefacto y avisos completos incluidos en distribución; generar inventario SBOM si procede.
- [ ] Comprobar derechos del banco de contenido, fuentes, imágenes, voces, sonidos y cualquier binario; registrar evidencias.
- [ ] Revisar privacidad colombiana (Ley 1581 de 2012, interés superior y autorización en tratamiento de menores; https://sedeelectronica.sic.gov.co/publicaciones/boletin-juridico/concepto/tratamiento-excepcional-y-autorizacion-del-representante-legal-con-interes-superior), consentimiento, acceso y eliminación, transferencias, proveedores y retención.
- [ ] Revisar términos de usuario, política de privacidad, comercio y marcas. Para compras digitales en Play aplicar reglas de facturación y excepciones regionales: https://support.google.com/googleplay/android-developer/answer/9858738.
- [ ] Verificar compilación, pruebas, accesibilidad, experiencia física y peso del APK firmado. APK de prueba privada no equivale a autorización de distribución.
- [ ] Revisión jurídica previa a lanzamiento comercial. Ningún documento garantiza ausencia absoluta de reclamaciones.
