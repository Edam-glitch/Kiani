# Matriz de interrupciones · Fase 3

[Pruebas de sesión](../../app/src/test/java/com/example/ui/pedagogy/profile/AsyncProfileSessionTest.kt) · [Doble transaccional en memoria](../../app/src/test/java/com/example/ui/pedagogy/profile/SimulatedProfileStore.kt) · [Pruebas de interfaz](../../app/src/test/java/com/example/ui/pedagogy/profile/AsyncProfileExperienceTest.kt)

Los puntos de espera `beforeRead`, `beforeWrite` y `afterWrite` se controlan con `CompletableDeferred`. La prueba libera cada operación de forma explícita. No depende de dormir una cantidad de tiempo para reproducir una carrera. La operación puede devolver tarde incluso tras cancelar. El doble comprueba apertura, trabajo activo y revisión bajo el mismo monitor y sustituye el conjunto completo. El cierre simulado descarta la sesión, conserva el doble y abre otro controlador.

| Caso | Prueba o comprobación | Comportamiento observado |
|---|---|---|
| 1. Cierre antes de escribir | `closeBeforeWriteReopensSameTurn` | Reabre en pausa, cero respuestas, mismo turno. |
| 2. Cierre después del commit | `closeAfterCommitBeforeCallbackReopensNextTurn` | Tras confirmar en el doble y antes del retorno, la sesión seguía guardando. La reapertura ofrece el turno siguiente. |
| 3. Cierre durante finalización | `finishInterruptedOnBothSidesOfTransaction` | Antes queda el cierre por confirmar. Después hay resultado y ningún borrador. |
| 4. Pérdida de confirmación | `lostReceiptIsReconciledExactlyOnce` | Reintentar contra la revisión anterior recupera el candidato ya escrito. No duplica respuesta ni revisión. |
| 5. Registro incompleto o alterado | `incompatibleCorruptAndCrossBoundRecordsStayUntouched`, `lockedKeyAndIntegrityRefusalNeverFallbackToEmpty` | Rechazo de metadatos y truncamiento, negativa simulada de integridad o clave. Se preserva la copia válida. |
| 6. Versión incompatible | `incompatibleCorruptAndCrossBoundRecordsStayUntouched` | Se bloquean formato heredado en el lector P1, edición E2 y cabecera P2. |
| 7. Revisión antigua | `staleWriterMustReloadTheWinnerAndNeverRollback` | Dos sesiones escriben cambios distintos. Gana una, la otra detecta conflicto y rechaza una recarga anterior a la revisión ya observada. |
| 8. Cambio de cuenta al guardar | `identityMustStillBeActiveInsideCommitEvenAfterSwitchBack` | Revocar una apertura evita confirmar incluso si vuelve a entrar la misma cuenta. La cuenta intermedia sigue vacía. |
| 9. Retorno tardío | `lateReadAndWriteCannotLeakAcrossAccountsOrProfiles` y `controlsStayHiddenUntilCommitAndExitInvalidatesLateDelivery` | Las vistas descartadas siguen cerradas. No hay transferencia al cambiar de perfil, cuenta o nivel. |
| 10. Recuperación de reevaluación | `voluntaryCancellationAndFailedRetakePreserveConfirmedProfile` | Otro controlador reanuda el intento siguiente en el turno confirmado. |
| 11. Conservar perfil | Misma prueba y `emptyRetakeCannotReplacePreviousEvidence` de fase 2 | Un descarte, una ronda vacía o una escritura fallida no destruyen el perfil. Al promover, se retiene el anterior. |
| 12. Envíos simultáneos | `loadingAndSavingDoNotAdvanceWithDuplicateEvents` | Doce corrutinas usan el mismo marco. Una sola respuesta guardada. Pasar y reintentar durante la escritura no alteran el turno. |
| 13. Reinicio | `finishInterruptedOnBothSidesOfTransaction` y `voluntaryCancellationAndFailedRetakePreserveConfirmedProfile` | Se reconstruyen el cierre pendiente, el resultado y la comparación desde los registros confirmados. |
| 14. Error de almacenamiento | `retriesKeepOriginalSelectionUntilSuccessfulSave` y `adultWelcomeRecoverableLockAndReopeningInLandscape` | Lectura fallida, clave inaccesible y escrituras repetidamente fallidas permiten reintento. Se conserva el índice original. |
| 15. Sin Internet | [Ejecución de 46 pruebas sin sockets](PRUEBAS-FASE-3.md) | Funcionan dominio, presentación lógica, selección de vía y simulaciones sin permiso de red. |
| 16. Cancelación voluntaria | `voluntaryCancellationAndFailedRetakePreserveConfirmedProfile` | Pausa y confirmación de descarte eliminan solo el borrador del intento activo. |

Las filas describen escenarios. Algunas comparten un mismo método de prueba y no se suman como casos independientes. Todos los datos son ficticios. La matriz no demuestra persistencia en disco, muerte de proceso Android, autenticación de cifrado, recuperación real entre dispositivos ni corrección de transacciones Room. Esos ensayos quedan en el [plan conjunto](PLAN-INTEGRACION-FINAL.md).
