# Plan de integración final · Pendiente de autorización

## Alcance y hallazgo de la tercera fase

La entrada prioritaria es la aplicación **local**. En la base, `MainActivity.kt` crea el modelo local y conserva un acceso histórico separado. [LocalClassicEntry.kt](../../app/src/main/java/com/example/LocalClassicEntry.kt) llama a `LearningTestScreen` después del registro. El segundo punto de entrada en `MainActivity.kt` pertenece al recorrido histórico. Se corrige así el supuesto de la [propuesta de fase 2](CONTRATO-INTEGRACION.md) de que bastaría con intervenir en ese segundo punto.

[El repositorio local](../../app/src/main/java/com/example/data/local/KianiEducationRepository.kt) lee `profile/student.testCompleted` y `diagnostic/analysis`. [El adaptador de sincronización](../../app/src/main/java/com/example/data/sync/KianiRoomSyncStore.kt) admite solo ciertos tipos y exige el análisis anterior cuando esa marca está activa. Guardar P1 como `diagnostic/checkpoint` rompería el lector JSON. Marcar el perfil clásico como terminado sin análisis podría impedir una recuperación. Estos archivos se cotejaron con Code Prime en `ecad64c5`.

**Decisión propuesta para el piloto local.** Usar finalización P1 local separada, derivada del resultado autenticado vigente. Elegir la entrada con [ProfileEntry](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileEntryPolicy.kt) sin modificar `testCompleted`, inventar porcentajes o generar análisis clásicos. Consensuar qué muestra Inicio si faltan datos históricos y qué ocurre al recuperar la cuenta en otro equipo sin su historial local. Hasta resolverlo, el piloto solo admite casos ficticios. La sincronización de P1 permanece fuera del piloto.

## Distribución exclusiva propuesta

Rutas relativas a `app/src/main/java/com/example/`. En esta fase no se tocó ninguno de estos archivos compartidos. Para el piloto se proponen tres archivos existentes, una intervención condicional y un adaptador nuevo. Cada archivo tendrá un único responsable de escritura durante la ventana acordada.

| Responsable | Archivo a intervenir | Cambio mínimo y motivo | Riesgo y reversión |
|---|---|---|---|
| Code Prime | `data/local/KianiEducationRepository.kt` | Exponer desde el repositorio el acceso acotado al titular activo y al almacén nuevo. Revalidar identidad con la transacción y conservar el lector anterior. | Cruce de cuentas o mezcla de formatos. Desactivar proveedor P1 y conservar filas protegidas. |
| Code Prime | `data/local/RoomProfileStore.kt`, nuevo | Implementar `AsyncProfileStore` con la protección aprobada y transacción de revisión. Reusar el DAO si admite las garantías. | Pérdida de acuse, clave o atomicidad. Frenar altas, mantener lectura compatible y recuperar la última copia íntegra. |
| Code 2 | `ui/viewmodel/LocalMentiViewModel.kt` | Crear y cerrar la sesión por apertura, invalidar al cambiar de cuenta, leer el estado de entrada local y retener el resultado para consulta antes de regresar. | Eventos tardíos y salto prematuro a Inicio. Volver al controlador clásico solo para aperturas que le correspondan. |
| Code 2 | `LocalClassicEntry.kt` | Consumir el selector tras el registro, montar la experiencia y preservar la vía clásica y el manejo de Atrás. Salir del primer intento nunca habilita Inicio sin finalización. | Dos recorridos activos o salida sin guardar. Conservar el tipo del borrador y restaurar la ruta anterior para altas nuevas. |
| Code 2 | `MainActivity.kt` | Revisar la construcción local solo si la factoría requiere inyección explícita. Preferencia por inyectar a través del repositorio y dejar este archivo intacto. | Riesgo de alterar el acceso histórico. Mantener la factoría original y retirar solo esa inyección. |

El mínimo efectivo con inyección desde repositorio es **tres archivos compartidos existentes** y un adaptador nuevo. `MainActivity.kt` es la única contingencia de la factoría. Code 2 conserva la propiedad de los subdirectorios independientes del perfil y sus pruebas. Code Prime mantiene la del almacenamiento, gestión de claves y pruebas de transacciones. Dirección visual revisa el contenido y los estados de Mochi sin editar componentes compartidos en esta ventana.

`data/local/KianiDatabase.kt` ya dispone de una clave compuesta y actualización con revisión esperada. Probar primero una categoría local separada, fuera de la lista sincronizada, con índices aislados por perfil, nivel e intento y un manifiesto protegido. No reutilizar identificadores de las categorías actuales. Si se necesita una entidad, índice o migración adicional, detener la activación y acordar ese cambio con Code Prime. Quedan fuera del piloto `data/sync/KianiRoomSyncStore.kt`, `ui/viewmodel/MentiViewModel.kt`, registro, temas, navegación global y tablas. La promoción en el piloto no debe alterar la economía o la ficha sincronizada.

## Secuencia y reversión

1. Congelar los archivos acordados sobre una base revisada por ambos agentes. Acordar claves, retención, protección de menores y el indicador de finalización local. Elegir un responsable único para ensamblar la integración. Ninguna fusión se realiza aquí.
2. Code Prime valida con Room temporal la revisión, titular, claves ausentes, manipulación, interrupciones y aislamiento de copias. Code 2 ejecuta la misma matriz desde el controlador y las pruebas de entrada. Si aún falta un lector seguro, mantener la opción desactivada.
3. Activar solo para nuevas aperturas locales autorizadas. `newP1Enabled` vale falso por defecto. Leer primero ambos indicadores de borrador. Ante dos activos, lectura incompatible o P1 sin lector, `HOLD` impide iniciar un formato distinto. El perfil completado abre Inicio salvo solicitud de reevaluación. El anfitrión mantiene el resultado recién confirmado en pantalla hasta que la persona decida salir.
4. Desactivar altas ante una regresión. Conservar el lector P1 y sus registros íntegros, reanudar los intentos existentes con su edición original o mantenerlos en espera. Volver al acceso clásico para nuevas aperturas. No degradar un perfil completado ni borrar datos para forzar el retorno. Un binario antiguo que desconozca P1 no garantiza esta reversión.
5. Exigir evidencia de registro, cierre forzado antes y después de escribir, cambio de cuenta, reinicio, reevaluación, retorno a Inicio, controles de accesibilidad, uso sin red y conservación de datos históricos. Verificar la ausencia de efectos en la sincronización existente y ensayar conflicto solo cuando sea autorizado. La instalación en Android y la certificación requieren validación posterior.
