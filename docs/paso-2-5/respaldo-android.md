# Recuperación del perfil local de Kiani

El paso 2.5 usa el registro por apodo y nivel educativo y el perfil activo de Room. La aplicación abre primero ese perfil. En una instalación sin perfil intenta recuperar una copia compatible. Si no hay copia válida, presenta el registro de siempre y conserva la recuperación manual. Cloudflare y Turso quedan suspendidos y su implementación se conserva como referencia. Cada celular conserva su propio estado entre restauraciones.

## Datos y compatibilidad

- El archivo lógico solo incluye el perfil activo: apodo, nivel, metas, diagnóstico, checkpoint, progreso de prácticas y manga, Mochi, Koins, transacciones, vestuario, inventario, recompensas y los guardados disponibles de los cinco juegos. Las preferencias de accesibilidad y sonido se respaldan por separado mediante Android y se incluyen también en la copia manual. La importación solo completa los ajustes ausentes.
- Los Koins, las compras y las recompensas funcionan en Room mediante transacciones locales. Las recompensas de práctica se acreditan una sola vez por tema. El respaldo conserva esa deduplicación. El saldo histórico de un proveedor remoto se mantiene separado.
- Las reglas de copia permiten únicamente rutas específicas dentro del espacio privado de Kiani. Excluyen la base Room en bruto, las credenciales de Google y del servidor, Android KeyStore, recursos multimedia originales y modelos de IA.
- Kiani valida la versión, el tamaño y el SHA-256 del archivo lógico y aplica los datos académicos y la identidad en una transacción de Room. La restauración automática solo puede ocupar un espacio vacío. El archivo manual utiliza AES-256-GCM. La llave autocontenida puede quedar demasiado larga para el portapapeles, en cuyo caso se usa el archivo cifrado con su llave separada.
- En Android 9 y posteriores el archivo de progreso es elegible para respaldo en la nube cifrado. Android 12 y posteriores separa las reglas de copia en la nube y transferencia entre dispositivos. Android 7 y 8 conservan la recuperación manual de progreso; las reglas automáticas de esas versiones solo incluyen ajustes de accesibilidad y sonido.
- Android documenta 25 MB por aplicación y usuario sin cargo de almacenamiento. Kiani limita su archivo lógico a 2 MB y a 5.000 registros. Android controla la elegibilidad, el calendario y la disponibilidad de la copia. La reinstalación necesita el mismo paquete y una firma compatible; el resultado depende del transporte, los ajustes, la cuenta que disponga de la copia y la versión de la aplicación. [Android Auto Backup](https://developer.android.com/identity/data/autobackup)

## Validación física pendiente

En una futura instalación autorizada, preparar un perfil ficticio con progreso, una compra y partidas. Comprobar entrada recurrente, generar la copia del sistema y restaurarla en una instalación compatible o en otro teléfono. Comparar el perfil, las cinco partidas disponibles, las preferencias y el saldo. Probar por separado la llave, el archivo manual cifrado y el registro de una instalación sin copia. La ejecución de una prueba con Room y archivos locales no acredita el transporte de Google ni una transferencia entre teléfonos.

## Evidencias locales del 13 de diciembre de 2026

- Código probado en `f32c660102143f2bc13b2b9e818f6546f1c85705`. `gradle :app:testDebugUnitTest` compiló el código y los recursos Android y aprobó 165 pruebas en 45 suites JVM y Robolectric, con cero fallos, errores u omisiones.
- La prueba `automaticBackupRestoresRoomWalletAndFiveGamesWithoutExportingCredentials` verificó el perfil y nivel restaurados en Room, el progreso, la exclusión de credenciales y marcadores de otro titular, el saldo de 70 Koins tras la compra, el objeto de inventario y los cinco archivos de partida. También comprobó rechazo de archivos alterados, conservación del perfil activo y lectura de ambas formas de copia manual. Las pruebas preexistentes cubrieron la recuperación manual del checkpoint y Mochi. Los mecanismos de restauración Android se verificaron con el archivo de intercambio local y el manifiesto fusionado.
- Firestore Emulator 1.19.8 aprobó 33 de 33 pruebas con `demo-kiani` en localhost. Las evaluaciones de rechazo de las reglas históricas todavía emiten diagnósticos sobre el límite de 1.000 expresiones; las escrituras esperadas fueron rechazadas y las pruebas de permisos válidos pasaron. No se cambiaron reglas.
- Se verificaron las listas permitidas de los XML, la exigencia de cifrado para la nube y el bloqueo de los jobs de Cloudflare y Turso. `git diff --check` aprobó. La herramienta histórica `compile_applet` no está disponible en este entorno; Gradle verificó código, manifiesto y recursos sin empaquetar una APK.

[Guía de validación física desde el teléfono](validacion-fisica-android.md)
