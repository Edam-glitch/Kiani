# Paso 3 · Fase 4 · Compose y Room

Code 2 · 13 de diciembre de 2026. [Código probado](https://github.com/Edam-glitch/Kiani/commit/79c5209cd85a61302584e7f061e65e74265b6868) sobre [6efad481](https://github.com/Edam-glitch/Kiani/commit/6efad4813fade63c9f871ca4caaf4000663ad835). El componente sigue aislado de la entrada de Kiani.

<img src="evidencias/reto-room.png" width="260" alt="Actividad 6 con cinco actividades guardadas en Room"> <img src="evidencias/perfil-room.png" width="260" alt="Perfil educativo tras confirmar el recorrido de once actividades">

Capturas de Compose bajo Robolectric API 36. Se usaron datos ficticios y SQLite nativo en archivos exclusivos del ensayo. Se comprobó el cierre del objeto Room, la existencia del archivo y la recuperación mediante otra instancia. Al terminar se eliminaron las bases temporales.

## Uso previsto

1. El anfitrión suministra una apertura `ProfileLease` vinculada al estudiante activo, la base y un protector aprobado. Conservar las dependencias entre recomposiciones. Revocar la apertura al cambiar de cuenta o perfil. El identificador de perfil debe estar autorizado por el anfitrión.
2. Crear `RoomProfileStore(database, protection) { activeLease }`. Consultar `destination(lease, enableNew, retake)` antes de montar. El valor predeterminado conserva la vía clásica para nuevas altas. Mantener una vía específica de revisión del resultado vigente.
3. Para P1, montar `ProfileHost(lease, store, onExit, onResult = ...)`. El resultado observado puede proceder de una reapertura. No conceder premios, marcar `testCompleted` o avanzar por el mero hecho de salir. La categoría local `learning_profile_p1` mantiene separados borrador, perfil y anterior de `diagnostic/checkpoint` y `diagnostic/analysis`. Se revalidan titular, apertura y revisión en la transacción.
4. [Componentes](../../app/src/main/java/com/example/ui/pedagogy/profile/) nuevos — `ProfileHost.kt`, `RoomProfileStore.kt`, `VaultProfileProtection.kt` y `NativeProfileSection.kt`. Se actualizaron `MochiGuide.kt`, `ProfileExperience.kt`, `ProfileQuestions.kt` y `ProfileResults.kt`. Se anuncia el progreso confirmado y la selección múltiple. Atrás cierra el detalle antes de salir. Los gestos se limitan a bienvenida, pausa y celebración cuando el dispositivo y la preferencia de movimiento lo permiten.

## Respaldo pendiente de conexión

Referencia de Code Prime en solo lectura [73793e5](https://github.com/Edam-glitch/Kiani/blob/73793e5284712077efa9811cb72832eba2c7e81d/docs/paso-2-5/respaldo-android.md). La propuesta `learningProfile` añade una sección opcional protegida y versionada al cuerpo lógico v2 antes de su suma de comprobación. Conserva el límite de 2.000.000 bytes y 5.000 registros. Sin sección, la lectura queda a cargo del mecanismo habitual. Solo se acepta la restauración automática en una instalación vacía.

El ensayo usa una representación ficticia v2 y protección autenticada del proyecto con material exclusivo de prueba. La sección todavía no está en el agente de Prime. Hace falta acordar su incorporación en la misma transacción, la apertura válida durante la restauración y el proveedor de protección transferible. No asumir que la clave local de Android viaja entre dispositivos. El respaldo clásico permanece intacto. No se verificaron Android Keystore físico, transporte del sistema, reinstalación, muerte de proceso, TalkBack ni comportamiento en un teléfono.

## Evidencia y reproducción

| Suite | Aprobadas |
|---|---:|
| Regresión anterior | 217 |
| [RoomProfileStoreTest](../../app/src/test/java/com/example/ui/pedagogy/profile/RoomProfileStoreTest.kt) | 8 |
| [ProfileHostTest](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileHostTest.kt) | 4 |
| [NativeProfileSectionTest](../../app/src/test/java/com/example/ui/pedagogy/profile/NativeProfileSectionTest.kt) | 3 |
| Reglas históricas en emulador local | 33 |

**265 casos únicos aprobados.** Gradle registró 232 en 58 clases, sin fallos, errores ni omisiones. [ProfileRoomFixture](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileRoomFixture.kt) crea las bases efímeras. Las pruebas recorren 11 y 12 actividades, reapertura, reevaluación, cambio de titular, concurrencia, rechazo de datos alterados, pérdida de acuse, conflicto y reversión.

```bash
export KIANI_PROFILE_CAPTURES="$(mktemp -d)"
gradle :app:testDebugUnitTest --offline --max-workers=3 --no-configuration-cache --no-build-cache --rerun
```

El puerto local 8085 estaba ocupado y rechazó la inicialización de las reglas. Se repitió la suite contra el emulador propio verificado en 8185 con `demo-kiani`. Pasaron las 33 pruebas. Algunos rechazos siguen registrando el límite de expresiones. En una compilación intermedia KSP emitió una excepción de AWT sin interrumpir la tarea. La ejecución final terminó correctamente. `compile_applet` no está disponible. No se generó APK.

La activación real requiere coordinar con Code Prime la entrada local y su ciclo de vida, el respaldo y la protección de claves. El paso 3 continúa sin certificar.
