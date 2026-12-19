# Evaluación de motores educativos libres — fase 2

Objetivo: clases realmente adaptativas, evaluaciones de estilo juego, cómics con viñetas reales, narrativas ramificadas y simulaciones, con identidad original de Kiani. No hay límite rígido de 35 MB; medir rendimiento y tamaño real.

| Componente | Proyecto | Licencia | Decisión |
|---|---|---|---|
| Actividades interactivas | [H5P](https://h5p.org/licensing) | MIT en núcleo y numerosos módulos; revisar cada dependencia y recurso | Prioridad para prototipo de tipos de ejercicio |
| Reproducción H5P sin servidor | [h5p-standalone](https://github.com/tunapanda/h5p-standalone) | MIT | Candidato a prueba local aislada con paquete propio |
| Resultados de actividad | [H5P xAPI](https://h5p.org/documentation/x-api) | Especificación/interfaz; verificar implementación | Convertir eventos a contrato existente, sin conceder saldo ni escribir notas desde JS |
| Narrativa ramificada | [Ink](https://www.inklestudios.com/ink/), [Blade Ink Java](https://github.com/bladecoder/blade-ink-java) | MIT | Prioridad para historias y casos; evaluar runtime JVM y compatibilidad Android |
| Novela visual | [Ren'Py](https://www.renpy.org/) | Open source; revisar licencias de componentes | Referencia de UX, no empaquetar motor completo por ahora |
| Viñetas guiadas | [PanelView](https://github.com/wenn-id/panelview) | MIT | Referencia de lectura por panel; evaluar código específico y licencia al importar |
| Gráficas matemáticas | [JSXGraph](https://jsxgraph.uni-bayreuth.de/) | MIT o LGPL | Evaluar variante MIT para geometría y gráficas interactivas |
| Simulaciones PhET | [Licencia vigente](https://phet.colorado.edu/en/licensing) | HTML regular CC BY-NC 4.0; uso comercial requiere licencia aparte | No incorporar distribuciones oficiales bajo el requisito comercial libre |

## Integración propuesta

- Conservar LessonPlayerScreen, evaluación y persistencia actuales. H5P es HTML5, no un SDK nativo Compose: empezar por un solo tipo de ejercicio y contenido propio. Si se usa WebView, aislar recursos locales, bloquear orígenes y navegación externos, no exponer un puente con permisos generales, validar eventos y respuestas en código nativo. No confiar en score xAPI del cliente para notas o Koins. No instalar un LMS completo.
- MangaBankPresentation y MangaDiagnosticReader ya contienen contrato de viñetas, diálogos, narración, efectos y recursos de imagen opcionales. Reutilizar esa base, con ilustración original o licencias verificadas, imágenes locales, lectura por viñetas y globo legible. Ink aporta elecciones y consecuencias, no genera ilustraciones por sí solo. Mantener acceso a texto alternativo.
- Modalidades: aprendizaje observacional (ejemplos y viñetas), activo y experiencial (arrastre, simulación y práctica), significativo (casos relacionados con conocimientos previos), descubrimiento (ramificaciones y pistas), problemas (casos y simulaciones), reflexivo (explicar y revisar), multisensorial (texto, audio, visual con controles). No asumir estilo fijo; contrastar comprensión, aplicación y retención, por materia.
- Los resultados del prototipo deben comprobar fidelidad de contenido, accesibilidad, latencia, tamaño, funcionamiento sin conexión cuando el paquete esté instalado y consistencia de la calificación. No reutilizar contenido protegido de Duolingo, manga comercial ni recursos sin licencia.
- Investigación y decisión arquitectónica solamente: no se han incorporado H5P, Ink, PanelView ni JSXGraph en esta intervención. No se han cambiado Firebase, firma ni economía. No afirmar que estén operativos hasta integración y pruebas.
