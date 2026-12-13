# Integración de respaldo y perfil educativo

La rama de integración parte de `73793e5284712077efa9811cb72832eba2c7e81d` e incorpora el historial de Code 2 hasta `20a4819cc53b68a65526e770c2e7e69ffc6d56f2`. Los cambios de Code 2 entraron sin conflictos de archivos. El registro conserva el apodo y el nivel educativo. La integración de interfaz, el punto de entrada y la navegación pertenecen a Code 2.

## Almacenamiento y claves

- Room conserva su esquema. El almacén P1 usa AES-256-GCM y autentica propósito, formato, cuenta, perfil, nivel y revisión. Se preservan la revisión, el borrador, el resultado vigente y el resultado anterior. Los resultados de niveles previos se respaldan por separado.
- Los registros de diagnóstico clásico, temas y evaluaciones de práctica se cifran en Room. El primer arranque del perfil activo migra las filas históricas en una transacción y registra la migración. Después se rechaza una fila de esas categorías que pierda su envoltura. Las nuevas escrituras usan cifrado desde el principio. El apodo, el nivel y el puntero de registro mantienen su formato anterior.
- La aplicación conserva la clave no exportable en el alias `kiani_educational_v1` de Android Keystore. Una lectura con el alias ausente falla sin crear otra clave. La clave de recuperación manual protege únicamente la copia portable. La clave de la instalación de origen nunca se exporta. El dispositivo de destino cifra con su propio alias.
- El cifrado cubre las filas activas. La migración no certifica borrado forense de páginas SQLite o bloques de la instalación que hayan contenido el formato antiguo.

## Respaldo y restauración

El cuerpo lógico v2 admite una sección opcional `learningProfile` de versión 2 y formato `P1/E1`. La sección contiene los intentos canónicos por perfil y nivel del titular activo. Comparte el límite de 2 MB y 5.000 registros con el resto de la copia. Los archivos v1 y v2 sin esta sección conservan su lector. El ensayo independiente de Code 2 con la sección de versión 1 nunca formó parte de las copias de Kiani.

En la nube, la política de Android exige el transporte cifrado. La copia manual usa la envoltura AES-256-GCM existente. La suma SHA-256 del archivo temporal verifica integridad accidental; la protección del transporte de Android depende del sistema. El agente retira el archivo de intercambio tras entregarlo al sistema, y la aplicación lo retira tras restaurar con éxito. El transporte y la transferencia entre teléfonos requieren validación física. [Respaldo Android](respaldo-android.md)

La restauración valida los intentos P1 y confirma en una sola transacción de Room la identidad, el progreso, el diagnóstico clásico y todos los intentos P1. Una copia de otro titular, una revisión divergente, un intento inválido o una clave que no pueda cifrar provocan rechazo. Una copia idéntica puede volver a leerse sin reemplazar el progreso activo. La sección P1 no altera el marcador clásico `testCompleted`.

## Entrega técnica a Code 2

Usar `KianiDatabase.open(context)` y crear `RoomProfileStore.forInstallation(database) { activeLease }`. Usar el ID del registro local como cuenta estable, `student` como identificador del perfil del titular y la clave de nivel que está en Room. Conservar una apertura `ProfileLease` por titular, perfil y nivel. Revocarla al salir o al cambiar cualquiera de esos tres valores. Consultar `destination` y conectar `ProfileHost` desde la capa de navegación. El resultado P1 no concede recompensas ni modifica el resultado clásico por sí solo.

## Verificación local

- `gradle :app:testDebugUnitTest` en `6c610b4051598ae82b56d1db6e1da28865fdc4d5` aprobó 237 pruebas en 59 clases, con cero fallos, errores u omisiones. La prueba de integración usó archivos Room con SQLite nativo bajo Robolectric en API 36 y material criptográfico ficticio.
- Los cuatro casos de `EducationBackupIntegrationTest` aprobaron la restauración automática del archivo de intercambio y la restauración manual con una nueva clave local, la conservación de diagnóstico clásico y respuestas pendientes, la preservación de resultados de niveles anteriores, el aislamiento por titular y la reversión de la identidad y los registros ante datos inválidos o fallo de cifrado. Se reabrió la base restaurada para verificar que el intento continuó en la actividad esperada.
- Firestore Emulator 1.19.8 aprobó 33 de 33 casos en el proyecto local `demo-kiani`. El código de reglas y pruebas conserva la revisión de la base. No se contactó con servicios de producción.
- `git diff --check` pasó. No se generó una APK instalable. `compile_applet` no está disponible en el entorno. El proveedor Android Keystore real y el transporte de Auto Backup quedan pendientes de validación en un dispositivo físico.
