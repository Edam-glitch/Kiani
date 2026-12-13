# Paso 3 integrado para validación física

Code 2 · 13 de diciembre de 2026 · `codex/kiani-paso-3-integracion-definitiva`. Base de Prime [93037243](https://github.com/Edam-glitch/Kiani/commit/93037243599b7028f3f24da74c97c75484a6ffd1). Se incorporó el cambio completo de [quinta fase](https://github.com/Edam-glitch/Kiani/commit/cd9a66ee6696532439bd609fa96de799e5c7ad5b) sobre la cuarta, sin fusionar ramas. Esta entrega actualiza el estado de integración pendiente que describían las auditorías anteriores.

**COMENZAR → apodo y nivel → test → perfil educativo → Inicio.** La fábrica local requiere la base protegida de la instalación. El ViewModel retiene ProfileNavigation y revoca la sesión al salir o recuperar datos. ProfileHost usa la cuenta activa, el perfil `student` y el nivel registrado. La lectura de Room decide la pantalla tanto al entrar como al cerrar. Una salida inicial sin resultado vuelve a bienvenida. Un intento pendiente se puede reanudar. Desde Perfil se consulta el resultado y se puede repetir. Una pausa en la reevaluación conserva el resultado vigente y permite volver a Inicio. Un registro incompatible ofrece relectura sin reemplazo.

Los borradores clásicos tienen prioridad y su análisis sigue siendo el único dueño de `testCompleted`. El nuevo resultado P1/E1 conserva los anteriores por nivel y utiliza el [contrato de respaldo de Prime](../paso-2-5/integracion-perfil-educativo.md). Se comprueba la existencia de la mascota antes de Inicio y se crea únicamente si falta. El nuevo perfil evita mostrar un enfoque clásico por omisión o compartir una tarjeta ficticia. Se reutiliza NarrationControl bajo petición con la voz española local disponible, solo para el texto y opciones visibles. Sin cambios de esquema, transporte, economía, registro o acceso histórico con Google.

## Regresión de la entrega

| Prueba | Aprobadas | Fallos | Omitidas |
|---|---:|---:|---:|
| Gradle, 61 clases, incluidas 83 pruebas de perfil | 248 | 0 | 0 |
| Reglas Firestore, emulador en 127.0.0.1 puerto 8185 | 33 | 0 | 0 |
| Registro y actividad académica, emuladores Auth y Firestore locales | 2 | 0 | 0 |
| Servicios de sincronización con dobles y SQLite local | 36 | 0 | 0 |
| Python, herramientas de control de calidad | 4 | 0 | 0 |

**323 pruebas únicas.** Se repitieron 50 del núcleo en una JVM sin permisos de red. El barrido de 59.049 combinaciones incluye los 3.456 recorridos sin omisiones. Se mantienen 105 retos, 24 preguntas clásicas, 12 posiciones y 15 estrategias. En el emulador de reglas algunos rechazos previstos alcanzan el límite de expresiones. Firebase Admin avisó de una consulta de metadatos rechazada con HTTP 403 en las dos pruebas con Auth. Ambas pasaron con proyectos demo y servicios de prueba locales.

[IntegratedProfileTest](../../app/src/test/java/com/example/ui/pedagogy/profile/IntegratedProfileTest.kt) ejercitó el acceso Compose y la fábrica de producción con Room en archivo, SQLite nativo y Robolectric API 36. Sus cinco casos cubren alta y reevaluación con Atrás, restauración del borrador con otra clave y reapertura, rechazo de datos alterados, aislamiento por nivel con conservación de mascota y continuidad del diagnóstico clásico. Se corrigieron en las pruebas los accesos a un perfil anulable y la comparación del intento histórico, cuyo contenido se conserva mientras la revisión y la posición cambian. [EducationBackupIntegrationTest](../../app/src/test/java/com/example/ui/pedagogy/profile/EducationBackupIntegrationTest.kt) cubre también recuperación manual, aislamiento por titular y reversión transaccional.

<img src="evidencias/reto-integrado.png" width="260" alt="Actividad con lectura local y cinco respuestas guardadas"> <img src="evidencias/perfil-integrado.png" width="260" alt="Perfil con secciones y recomendaciones explicables">

Capturas de ProfileHostTest en Robolectric con datos ficticios. Para reproducirlas, definir KIANI_PROFILE_CAPTURES con un directorio de salida existente antes de ejecutar Gradle.

```bash
gradle :app:testDebugUnitTest --offline --max-workers=3 --no-configuration-cache --no-build-cache --rerun
FIRESTORE_EMULATOR_HOST=127.0.0.1:8185 GCP_PROJECT=demo-kiani node --test firestore.test.js
# Con ambos emuladores en ejecución para cada proyecto demo correspondiente
FIRESTORE_EMULATOR_HOST=127.0.0.1:8186 FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9198 node --test tools/dev/registration-emulator.test.cjs
FIRESTORE_EMULATOR_HOST=127.0.0.1:8186 FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9198 node --test tools/koins/academic-emulator.test.cjs
node --test services/kiani-sync/*.test.mjs
python3 -B -m unittest discover -s tools/dev -p 'test_*.py'
git diff --cached --check
```

**Entrega a Prime.** Probar en Android físico una instalación limpia y una actualización con progreso. Comprobar rotación, cierre del proceso y reanudación, reevaluación, TalkBack, texto grande y voz sin red. Verificar Keystore y transferencia real de la copia de Android, además de la restauración manual. Se usaron claves ficticias y un directorio temporal para simular el transporte. Sin APK ni instrumentación en teléfono. Falta `compile_applet` en el entorno. El verificador externo de publicación se detuvo por la ausencia [ya documentada](../../app/src/main/assets/diagnostic/README.md) del ZIP opcional de 96 actividades de práctica, independiente del banco P1. El paso 3 continúa sin certificar. El paso 4 permanece suspendido.

## Inventario de esta entrega

Este registro de la iteración se publica por separado. La revisión automática bloqueó el envío del historial completo de DEVELOPMENT_LOG.md por posible contenido sensible. Se mantiene intacto el archivo compartido de Prime.

- `docs/paso-3/INTEGRACION-DEFINITIVA.md`
- `app/src/main/java/com/example/` · `LocalClassicEntry.kt`, `MainActivity.kt`
- `app/src/main/java/com/example/data/local/` · `KianiEducationRepository.kt`
- `app/src/main/java/com/example/domain/pedagogy/profile/` · `ChallengeBank.kt`, `LearningProfileOutput.kt`, `Recommendations.kt`
- `app/src/main/java/com/example/ui/pedagogy/profile/` · `ProfileContent.kt`, `ProfileEntryPolicy.kt`, `ProfileHost.kt`, `ProfileNavigation.kt`, `ProfileQuestions.kt`, `ProfileResults.kt`, `ProfileSession.kt`, `RoomProfileStore.kt`
- `app/src/main/java/com/example/ui/screens/` · `LearnScreen.kt`, `ProfileRevealAndHatchScreen.kt`, `ProfileScreen.kt`, `ProgressScreen.kt`
- `app/src/main/java/com/example/ui/viewmodel/` · `LocalMentiViewModel.kt`, `MentiUiState.kt`, `MentiViewModel.kt`
- `app/src/test/java/com/example/domain/pedagogy/profile/` · `EducationBandAuditTest.kt`, `LearningProfileOutputTest.kt`
- `app/src/test/java/com/example/ui/pedagogy/profile/` · `IntegratedProfileTest.kt`, `PresentationAuditTest.kt`, `ProfileExperienceTest.kt`, `ProfileHostTest.kt`, `ProfileSessionTest.kt`
- `docs/paso-3/` · `AUDITORIA-FASE-5.md`
- `docs/paso-3/evidencias/` · `perfil-integrado.png`, `repaso-fase-5.png`, `reto-integrado.png`
