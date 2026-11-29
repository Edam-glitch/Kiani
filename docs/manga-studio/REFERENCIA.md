# PanelView e Ink en Manga Studio

El punto de partida fue la revisión `ba86994fd8b8c99b62e960bccbeb51a576772f03` de PanelView. REA analizó los módulos JavaScript del lector, la detección de viñetas, el ingreso de obras y la recuperación de progreso. La evidencia de resumen lleva el identificador `ev_826f60f097c9b8146e5a9f6dfdc928924d0a57ceb748501f499b17e599277876`. [PanelView](https://github.com/wenn-id/panelview)

- `reader.js` gestiona la edición del libro, el foco, las URL y sus lecturas en curso. Un contador invalida resultados asíncronos de lectores cerrados. El modo cine ajusta una página completa y proyecta la máscara fuera del rectángulo seleccionado.
- `detect.js` usa luminancia ponderada RGB. Recorre bandas y columnas con umbrales de varianza y brillo, descarta regiones demasiado pequeñas y exige una cobertura mínima antes de aceptar los resultados. El storyboard tiene prioridad sobre esta heurística.
- `main.js` traduce teclado, zonas de toque y deslizamiento en intención de navegación, y descarta el clic producido al terminar un gesto. `comicsol.js` relaciona los números de página y escala los rectángulos al tamaño real. `zip.js` limita la expansión de los archivos y `sw.js` conserva la aplicación y la demo para uso sin conexión.
- La implementación nativa usa un cargador asociado al ciclo de vida de Compose, arte de tamaño acotado y almacenamiento local por huella de contenido. Los límites de entrada de archivos externos de PanelView se estudiaron con su suite, mientras Android acepta exclusivamente el catálogo instalado.

| Comportamiento | Referencia ejecutada | Implementación Android |
| --- | --- | --- |
| Encuadre | Ajuste al viewport con 4,5 % de margen y centro en la región. Máscara que oscurece el resto de la página. | Ajuste equivalente sobre el arte decodificado. Cada escena puede declarar una región de cámara y una región de máscara. |
| Movimiento | Paneo y zoom de 850 ms mediante curva cúbica 0,33 / 0 / 0,15 / 1. Desactivación con movimiento reducido. | Misma duración y curva para los cambios cinematográficos. Lluvia y resplandor son opcionales y se reducen en el nivel de ahorro. |
| Geometría | Prioridad a los rectángulos del storyboard. Como alternativa, calcula luminancia y detecta franjas con varianza baja. Devuelve la página completa si el resultado es insuficiente. | Coordenadas de autor normalizadas, detección acotada a 640 × 2048 y alternativa de página completa. |
| Navegación | Página, vertical y guiada. Tap, swipe, dirección de lectura y miniaturas. | Vista de página, tira vertical de viñetas visitadas y encuadre guiado. Pinza, paneo, gestos horizontales, dirección reversible y salto a viñetas leídas. |
| Progreso | `localStorage` recupera libro, modo, página y viñeta por huella de edición. | Guardado privado por perfil y edición. Recupera rama, viñeta, respuestas, evaluación y opciones de lectura. |
| Memoria | URLs compartidas entre peticiones y precarga de la página siguiente. | Carga fuera del hilo principal, caché LRU por bytes, precarga y WebP de dos resoluciones. El nivel económico se aplica automáticamente cuando Android señala poca memoria. |
| Narrativa | Modo motion comic opcional con arte sin texto y superposiciones. | Arte separado de los diálogos y efectos sobre la imagen. El runtime de Ink ejecuta las decisiones. La evaluación y el contenido curricular se validan por separado. |

Los capítulos usan exclusivamente sus páginas instaladas. Las decisiones y actividades se resuelven antes de continuar y el alumno puede releer su ruta sin alterar los resultados previos. La importación genérica de CBZ y la compatibilidad completa con proyectos de Comic Sol quedan fuera de la integración Android.

Se ejecutaron las comprobaciones de la referencia en Chromium. También se compilaron los capítulos con inklecate original y se ejecutaron los diez recorridos con Blade Ink Java. En la entrega se conserva el resultado de cada ejecución y la comparación gráfica con el mismo capítulo original en ambos lectores. [Demo de PanelView](https://wenn-id.github.io/panelview/) · [Ink](https://github.com/inkle/ink) · [Blade Ink Java](https://github.com/bladecoder/blade-ink-java)
