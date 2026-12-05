# Paso 2 · Autorización de registros y QA de Google

## Autorización privada por UID

El equipo autorizado de Kiani verifica el tramo de edad y, para menores, la autorización aplicable del representante legal antes de habilitar un registro. El equipo verifica el control de la cuenta Google y coteja su UID con Firebase Authentication del proyecto de QA. Vincula la aprobación a ese UID y guarda en el canal privado la referencia de la verificación, el tramo, el operador, la fecha, el vencimiento y las decisiones de revocación. La información del representante, los documentos de identidad y los tokens quedan fuera de Firestore y GitHub. El operador se rige por el procedimiento de privacidad autorizado para comprobar la representación, el alcance del consentimiento y su retirada.

1. Abrir el proyecto Firebase de **QA**, comprobar su ID y la base con nombre. Usar una identidad administrativa autorizada desde una estación privada con el Admin SDK o la consola de Firestore según corresponda. Confirmar el UID Google. Una edad escrita en la APK, cambiar de cuenta o conocer un UID ajeno carecen de valor probatorio.
2. Para un menor autorizado, gestionar desde Firebase Admin el claim booleano `kiani_minor_registration_authorized: true` del UID. Mantener los demás claims y coordinar la escritura con el único operador responsable, ya que `setCustomUserClaims` sustituye el mapa completo. El registro de adulto tampoco otorga el claim independiente `kiani_adult_ai_qa`.
3. Crear en la **misma base de QA que usa la APK** el documento `registrationAuthorizations/{UID}` con `ageBand` de tipo string y valor `minor` o `adult`, y `expiresAt` de tipo Firestore Timestamp posterior al momento de la prueba. Usar la ventana mínima necesaria para completar el piloto. Si falta el documento, expira o el tramo difiere de la edad declarada, la escritura se rechaza. Un menor necesita tanto el documento como el claim. La APK carece de permisos de lectura y escritura sobre la colección. Las aprobaciones de un UID no se trasladan a otro.
4. Pedir a la cuenta de prueba que cierre sesión y vuelva a entrar por Google para obtener un token actualizado. Para revocar el permiso de registro, retirar primero el documento de autorización y después retirar el claim de menor preservando los demás. Registrar la retirada por el canal privado. Un token anterior con el claim ya no permite crear o finalizar el registro. Los perfiles ya finalizados se conservan y esta revocación únicamente controla las transiciones de registro y los cambios de edad que requieren revisión.
5. Si hay una corrección de edad, verificarla de nuevo por el canal privado. Un borrador previo solo pasa a adulto con una aprobación adulta vigente para su mismo UID. Un perfil de menor ya finalizado requiere revisión administrativa para reclasificarse. La retirada del consentimiento para otros tratamientos requiere su trámite independiente.

El procedimiento utiliza recursos existentes. La aprobación real y el uso de reglas nuevas en un entorno remoto requieren autorización separada. Las pruebas documentadas usan Firestore Emulator y fixtures de UID ficticios.

## Solicitar revisión cuando aparece REG-PERM

La versión con **Solicitar revisión** registra una solicitud en `registrationRequests/{UID}` después de un bloqueo de autorización. El UID es la clave del documento y su único campo es la hora de creación del servidor. El solicitante puede consultar solo su documento. Las reglas impiden listar solicitudes, modificar sus datos o usarlas para generar una autorización. Si la primera solicitud ya existe, reintentar confirma la misma sin crear duplicados.

El operador revisa las solicitudes desde el canal privado de QA y aplica la verificación de edad y consentimiento indicada arriba. Después de resolver la solicitud, puede retirar el documento de la cola para evitar reprocesarlo. No debe añadir expedientes ni notas al documento de solicitud porque el solicitante puede leerlo. Una solicitud registrada no constituye consentimiento ni aprobación.

Una cuenta verificada puede pulsar **Guardar mi perfil** otra vez. Si el permiso de menor aún no está en el token local, Kiani intenta actualizarlo una vez en ese intento y vuelve a exigir la identidad Google y el claim correcto. Firestore comprueba la aprobación vigente al guardar. Un adulto con autorización vigente puede guardar directamente. El perfil terminado se recupera al volver a entrar con la misma cuenta.

En la APK anterior, una cuenta de prueba legítima se desbloquea con la aprobación del UID en `registrationAuthorizations` descrita arriba. La cola requiere una APK que muestre **Solicitar revisión** y las reglas que incluyen `match /registrationRequests/{userId}`. La actualización conserva la biblioteca sin conexión durante la espera.

## Lo que debe estar disponible para la prueba física

| Elemento | Requisito |
| --- | --- |
| Proyecto Firebase | Proyecto privado de QA independiente de producción. Google habilitado en Authentication. Base Firestore con nombre igual a `firestore_database_id` compilado y reglas de registro correspondientes. Confirmar esas reglas al preparar QA con autorización separada. |
| Archivo privado | `google-services.json` actual del proyecto de QA, correspondiente a `com.aistudio.menti.kxrzpm`. Debe contener cliente OAuth web de tipo 3 y cliente Android de tipo 1 para el paquete y la SHA-1 del certificado debug usado por la APK. El complemento Google Services debe generar `default_web_client_id`. |
| Certificado y App Check | Mantener el almacén de depuración de la rama. Comparar las huellas SHA-1 y SHA-256 mediante `apksigner verify --print-certs`. Si App Check se exige en QA, registrar en ese proyecto el token de depuración del dispositivo mediante el procedimiento privado existente. Mantener la protección de App Check y evitar exponer tokens en capturas, argumentos publicados o registros compartidos. |
| Dispositivo | Teléfono Android físico con Android 7.0 o superior (API 24), ABI `arm64-v8a` para la APK con Mochi en un teléfono ARM64, Google Play Services actualizado, conexión a Internet y depuración USB. Aceptar en pantalla la huella RSA del equipo de pruebas. `adb devices -l` debe mostrarlo como `device`. Documentar modelo y API sin publicar el número de serie. |
| Cuentas | Dos cuentas Google de pruebas controladas por personas adultas, con UID diferentes, en el proyecto de QA. Preparar los casos de tramo como fixtures de QA con datos ficticios. Evitar datos de menores reales. |

El recurso actual `firestore_database_id` contiene `ai-studio-android-menti-7c76bbea-dc3b-43b6-8b11-1e1922534184`. El proyecto Firebase de QA debe tener esa base con nombre o la compilación QA debe apuntar explícitamente a su nombre de base autorizado. La huella SHA-1 del certificado debug es `c1233b470036d560259d0a6322d8ee0b9c3f8a3c` y la SHA-256 es `3671177518c86fe2887a6bd7d74808890132ee1c43b023d799e6a966db52ec79`.

Guardar la configuración en el canal privado y colocarla como `app/google-services.json` para la compilación local en un checkout privado de QA. Mantener el archivo fuera de los commits. El preflight exige el ID de proyecto y el nombre de base aprobados por el propietario. Comprueba paquete, firma, clientes OAuth, selección ADB, versión Android y presencia de Google Play Services. Rechaza los indicadores comunes de emulación. El operador confirma que tiene el teléfono físico en mano y que Play Services está actualizado.

```sh
python3 tools/dev/check-google-qa.py --apk /ruta/privada/Kiani-qa.apk \
  --config /ruta/privada/google-services.json --project-id PROYECTO_QA_AUTORIZADO \
  --database-id BASE_QA_AUTORIZADA
adb devices -l
```

Si hay varios dispositivos, seleccionar el teléfono con `--serial` en la estación privada. El informe de preflight omite el serial y los identificadores OAuth. Los nombres de secretos del workflow de GitHub identifican entradas de compilación, pero su presencia en el código no acredita que tengan valores ni que pertenezcan a QA. Usar únicamente una configuración cuyo proyecto haya confirmado el propietario.

## Criterios de aceptación en el teléfono

- Cancelar el selector y comprobar que Kiani sigue en acceso. Elegir luego la cuenta A. Verificar el selector real, la recuperación tras cerrar la aplicación, el cierre de sesión y la elección explícita de la siguiente cuenta.
- Con A y un fixture de menor, confirmar que declarar 18 años no autoriza el registro. Probar sin aprobación, con aprobación vencida y con el documento retirado antes de guardar. Con documento y claim vigentes para A, confirmar alta y recuperación de su propio nivel. Verificar el bloqueo de IA remota.
- Cambiar a B y comprobar que el formulario y el perfil de A se liberan. Intentar dar de alta B sin aprobación propia y verificar el rechazo, aunque A tenga aprobación. Habilitar a B con un fixture adulto verificado y comprobar que los datos de B se guardan por separado.
- Volver a A. Confirmar que se recuperan los datos de A y que editar la edad o repetir el registro no cambia su tramo. Con datos ficticios, verificar el rechazo al usar la aplicación con reglas de QA incompatibles y registrar el mensaje sin volcar tokens ni respuestas de OAuth.

Anotar commit, SHA-256 del APK, versión del dispositivo, fecha, caso, resultado esperado y resultado observado. Redactar nombres, cuentas, UID y configuración de cualquier captura. La certificación requiere ejecutar estos casos en el teléfono, además del preflight y las pruebas automatizadas.
