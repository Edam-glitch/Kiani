# Paso 3 · Preintegración independiente

Code 2 · 12 de diciembre de 2026 · Rama `codex/kiani-paso-3-perfil-educativo`. Base de continuidad [c97cd2b](https://github.com/Edam-glitch/Kiani/commit/c97cd2bd6d8ac61960762631564e71f5cbb59eb6). El diagnóstico nuevo permanece desconectado de la aplicación real.

[Persistencia](CONTRATO-PERSISTENCIA.md) · [Interrupciones](MATRIZ-INTERRUPCIONES.md) · [Salida educativa](CONTRATO-SALIDA-KALE.md) · [Pruebas e inventario](PRUEBAS-FASE-3.md) · [Plan de integración](PLAN-INTEGRACION-FINAL.md)

## Confrontación de contratos

Se consultó en solo lectura el [contrato de Code Prime](https://github.com/Edam-glitch/Kiani/blob/ecad64c5ec0530b192797cfa14484584d9b5346a/docs/paso-2-5/contrato-integracion-paso-3.md), blob `42bc4bc3be5e7f8f14f3491ebae07e01dbd3ae29`. Su referencia de Code 2 era `be4f967`. Se comparó con la [propuesta posterior de fase 2](CONTRATO-INTEGRACION.md). El análisis de la ruta real incluye seis archivos cuyo SHA de contenido coincidió en ambas ramas al revisar las bases indicadas. Son `MainActivity.kt`, `LocalClassicEntry.kt`, `LocalMentiViewModel.kt`, `KianiDatabase.kt`, `KianiEducationRepository.kt` y `KianiRoomSyncStore.kt`.

| Diferencia detectada | Resuelta en el ámbito independiente | Pendiente de integración |
|---|---|---|
| El puerto previo permitía solo RAM síncrona. | Nuevo puerto suspendible, carga y guardado visibles, acuse confirmado o conflicto. El constructor anterior sigue funcionando. | Implementación transaccional duradera. |
| El alcance de cuenta se confiaba a una instancia no identificada. | Cuenta, perfil y nivel separados del dominio. Apertura diferenciada y comprobación de titular e intento en cada imagen. | Titular real y revocación dentro de la transacción. |
| P1 carecía de discriminador externo y edición visual. | Metadatos independientes de formato, edición E1, intento, etapa, posición y revisión. Las incompatibilidades conservan los registros. | Archivo de lectores antiguos y política de compatibilidad por versión. |
| La forma canónica no autentica las respuestas. | Contrato de protección del conjunto y fallos explícitos de clave e integridad. | Proveedor aprobado, prueba de manipulación del cifrado, recuperación y borrado. |
| Tras una interrupción era posible confundir finalizar las actividades con confirmar el perfil. | Se conserva la distinción entre borrador, confirmación pendiente y resultado. Comparación solo tras escritura confirmada. | Supervivencia física, coordinación con el ciclo de vida y liberación segura al salir. |
| La fase 2 consideraba principalmente el punto de entrada histórico. | Se identificó la puerta local real y se probó una política reversible desconectada. Separar el resultado P1 de la marca de sincronización clásica. | Acordar la proyección de Inicio, recuperación y resolución futura de conflictos sin mezclar formatos. |

## Estado asíncrono y presentación

El camino asíncrono comienza en `Loading`. Abre bienvenida, pausa, resultado o un problema recuperable. Una mutación pasa a `Saving`. No publica el nuevo turno ni las explicaciones mientras espera. Los eventos contra un marco anterior se descartan. La salida invalida el controlador, cancela su trabajo y deja la decisión de recuperación al último compromiso válido. La reapertura reconstruye la actividad y no inventa selecciones provisionales. Se mantienen [las demás transiciones de fase 2](ARQUITECTURA-PRESENTACION.md).

La entrada de la experiencia sigue siendo `ProfileExperience(session, onExit, ...)`. El futuro anfitrión debe retener la instancia durante la recomposición, mostrar la experiencia dentro de `MentiTheme` y ejecutar `detach()` al abandonar definitivamente el ámbito, invalidar la apertura o destruir el propietario. No crear una sesión en cada fotograma.

### Revisión avanzada

- Se conservaron las preguntas, los límites de texto, las opciones y las permutaciones de E1. La auditoría vuelve a comprobar las 105 tarjetas y los 3.456 recorridos. No se justificaron cambios de dificultad ni nuevas preguntas.
- La bienvenida propone organización autónoma o aplicación en proyectos en los niveles pertinentes sin inferir edad. La participación, la búsqueda de ayuda y la revisión de un enunciado reciben mensajes diferenciados. Nunca dependen de una respuesta acertada.
- Se mantiene una sola tarea con número de actividad. Al volver de una pausa se informa de cuántas actividades se guardaron. La actividad 11 se acerca al cierre y la 12 solo se anuncia como última cuando el núcleo realmente la presenta. Sigue siendo posible pasar. Sin reloj ni efectos económicos.
- Se explica cómo explorar las secciones del perfil, consultar motivos y repetir voluntariamente. Cuando solo se declaran hábitos, el agradecimiento refleja esa evidencia. La práctica posterior se mantiene separada del diagnóstico.
- Se conserva la semántica de controles, el desplazamiento, el escalado y el movimiento reducido de la [guía de accesibilidad](ACCESIBILIDAD.md). Se añaden ensayos de carga, espera y salida a 320 × 568 dp, y de clave bloqueada y retorno a 760 × 360 dp. La orientación se simula por configuración. Las capturas de fase 2 son históricas.
- La revisión editorial no demuestra menor fatiga ni comprensión del lenguaje en toda la población. Faltan validación con docentes, adultos y estudiantes independientes, TalkBack, voz local autorizada, rotación física y pruebas de rendimiento.

## Límite de la entrega

No se implementan almacenamiento real, gestión de claves, nueva identidad, sincronización ni IA. Los dos mecanismos de clase comparten únicamente una proyección local por habilidad. No se modificaron el registro certificado, economía, Mochi, biblioteca multimedia, MPAK 2.0 ni estrategias del motor. La fase de preintegración conserva abiertos el paso 3 y sus criterios de certificación.
