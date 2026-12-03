# Seguridad de Koins y validación privada en Android

## Compras en Firestore

Cada compra escribe en una sola transacción el débito en `users/{uid}`, una unidad en `inventory/{catalogId}` y un recibo inmutable en `transactions/{receiptId}`. Las reglas verifican el artículo y el precio del catálogo, el saldo anterior y posterior, la cantidad exacta, la fecha del servidor y los beneficios que correspondan. La prueba de paridad compara los 20 artículos con `ShopCatalog.kt`. Se mantienen los precios y unidades enteras de la rama clásica. El contrato v3 de puntos sigue siendo un borrador.

Las compras permanentes usan `koin_buy_<catalogId>`. Las apilables usan `koin_buy_<catalogId>_<32 caracteres hexadecimales>`. Android conserva el identificador pendiente de una compra apilable hasta confirmar el resultado. Reutilizar un identificador confirmado no origina otro débito. Las reglas comprueban la titularidad verificada de los cosméticos y de las ventajas de vivienda y animación de Mochi.

## Recompensas por estudio

Android sigue guardando resultados educativos, XP, rachas y misiones. Un cliente puede aportar resultados para revisión. Los resultados y las rachas escritos por el cliente carecen de autoridad para emitir Koins. Android observa los abonos aprobados en el saldo y en el historial.

Un operador o validador de confianza debe comprobar la evidencia real antes de crear `users/{uid}/reviewedStudy/{id}` con `userId`, `kind`, `sourceKey`, `approved: true` y `reviewRef`. `sourceKey` identifica de forma estable el hecho académico verificado, como la lección o la fecha de una misión. Debe provenir del proceso de revisión y conservarse ante reintentos. `reviewRef` es una referencia de auditoría sin datos personales. Las reglas impiden que el cliente lea o escriba estos expedientes.

`tools/koins/credit-reviewed-study.cjs` genera el ID con `rewardKey(kind, sourceKey)`. El importe se toma de la tabla de recompensas clásica. El crédito y el recibo se registran en la misma transacción. Repetir una aprobación conserva el saldo y el recibo ya registrados. Las tres recompensas por hitos de racha se identifican por hito y se abonan como máximo una vez por cuenta.

El ejecutable requiere `firebase-admin`, una base explícita, un proyecto `demo-*` y el emulador de Firestore. Con Firebase Admin disponible en el entorno local y la aprobación ya registrada en ese mismo proyecto:

```sh
FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node tools/koins/credit-reviewed-study.cjs \
  credit demo-kiani '(default)' UID ID_EVIDENCIA
```

El abono automático queda pendiente de conectar una fuente académica de confianza. Conceder Koins por una calificación local permitiría al cliente fabricarlos. Las pruebas locales cubren la concesión legítima por revisión previa y no requieren funciones administradas ni habilitar facturación.

## Conciliación de cuentas anteriores

Antes de activar las reglas en un entorno con datos históricos, exportar y verificar una copia restaurable de perfiles, inventario y recibos. Los saldos e inventarios emitidos bajo las reglas anteriores requieren revisión independiente. Las cuentas nuevas tienen `koinPolicy: 1`. Las anteriores pueden estudiar y quedan en espera de conciliación para comprar.

La herramienta acepta una aprobación protegida en `users/{uid}/koinReconciliation/approval` con `userId`, `approved`, `reviewRef`, `observedBalance`, `balance` verificado y una lista `stock` de objetos `{itemId, quantity}`. Cada ficha reconcilia como máximo 20 entradas. Incluir con cantidad cero los artículos históricos no demostrables que deban quedar disponibles para volver a comprarse. La conciliación comprueba que el saldo histórico aún coincide, activa la cuenta una sola vez y reinicia las ventajas y la apariencia que podían haberse manipulado. Los documentos omitidos se conservan sin validación. Las prendas y los accesorios validados pueden volver a equiparse. La herramienta local también admite `reconcile demo-kiani '(default)' UID` sobre una aprobación existente. Validar el inventario, los plazos y la recuperación en QA antes de considerar el despliegue.

## Validación privada de inicio de sesión

1. Usar un dispositivo Android con Google Play Services y una cuenta adulta de prueba. Confirmar la presencia del dispositivo con `adb devices -l`.
2. Recuperar del canal privado de QA el `app/google-services.json` con el cliente OAuth del paquete `com.aistudio.menti.kxrzpm`. Confirmar que genera `default_web_client_id`, usa la base con nombre esperada y que el proveedor de Google está habilitado en el proyecto de QA. Registrar únicamente en QA las huellas del certificado que devuelve `apksigner verify --print-certs <APK>`. Mantener el almacén de claves de la rama. Si QA exige App Check, usar el proveedor de depuración ya integrado y registrar el secreto solo en QA.
3. Instalar el APK de depuración con `adb install -r <APK>`. Verificar cancelación y éxito del selector de Google, cierre de sesión y nuevo ingreso. Usar dos cuentas QA para verificar el aislamiento de saldo e inventario.
4. Completar una lección y aprobar su evidencia por el canal de QA. Volver a abrir la aplicación y comprobar un único abono. Comprar un artículo, repetir la solicitud e iniciar sesión de nuevo para comprobar saldo, inventario y recibo persistentes. Documentar solo identificadores de prueba anonimizados. Para validar Google Sign-In se requiere la configuración OAuth auténtica de QA. El emulador de Firestore sirve para validar las reglas de datos por separado.

Referencias de configuración de la rama en [entorno de desarrollo](entorno-desarrollo.md) y [Firebase App Check](android-public-release-firebase-app-check.md).

### Comprobar la configuración del APK de QA

Ejecutar desde el checkout con el SDK existente. Usar la configuración privada del proyecto de pruebas y el nombre autorizado de la base. El preflight compara los valores compilados con la configuración y omite los identificadores del informe.

```sh
python3 tools/dev/check-google-qa.py --apk /ruta/Kiani-debug.apk \
  --config /ruta/privada/google-services.json --project-id PROYECTO_QA_AUTORIZADO \
  --database-id NOMBRE_BASE_QA
```

Antes de instalar, verificar que la huella de la firma corresponde al cliente Android de QA, que el APK contiene el cliente OAuth web de ese proyecto y que la base con nombre apunta a QA. El preflight también comprueba si ADB tiene un dispositivo autorizado. Mantener el proveedor Google y App Check activos en la configuración de pruebas.

En el dispositivo, cancelar el primer selector y confirmar que Kiani permanece en la pantalla de acceso. Entrar con la cuenta adulta de QA, completar el registro universitario y reabrir la aplicación para comprobar que se conservan edad, nivel y progreso. Cerrar la sesión y entrar con una segunda cuenta de QA para confirmar el aislamiento. Registrar los estados y mensajes visibles sin exponer credenciales ni identificadores de cuenta. Un fallo de escritura requiere cotejar reglas efectivas y App Check en QA antes de atribuirle una causa.
