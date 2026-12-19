# Paso 2 · Registro automático y QA de Google

## Integración con un emisor confiable

Kiani entra por Google y abre el registro sincronizado para las cuentas nuevas. Después del test educativo se abre la interfaz principal clásica. Las cuentas con ambos pasos completos recuperan directamente su espacio. El banco, las clases y el manga se acceden desde la interfaz principal.

Las credenciales digitales de Android permiten solicitar un atributo de edad cuando el usuario dispone de una credencial compatible. La disponibilidad depende de emisor y billetera. El atributo de edad tampoco acredita la representación ni el consentimiento aplicable de un menor. Play Age Signals depende de Play y de las señales que el usuario comparte. El alta sigue protegida hasta disponer y probar una fuente con cobertura adecuada. [Credenciales digitales en Android](https://developer.android.com/identity/digital-credentials) · [Play Age Signals](https://developer.android.com/google/play/age-signals/v4/overview)

El inicio de sesión con Google verifica la identidad de la cuenta. El emisor de edad y consentimiento debe comprobar por separado el rango admitido y, para personas de 10 a 17 años, el consentimiento aplicable del representante legal. También debe acreditar el control del mismo identificador `sub` de Google. Solo el emisor autorizado puede firmar. La edad escrita en la APK y el correo de la cuenta carecen de valor probatorio para este propósito.

`tools/dev/apply-registration-attestation.cjs` se ejecuta en la infraestructura existente del emisor, como parte de su flujo automático, cuando la cuenta ya existe en el proyecto Firebase de QA. Usa el SDK Admin con una identidad de servicio autorizada y una clave pública Ed25519 del emisor, configuradas una vez. La integración determina el UID por el identificador de proveedor de Google, sin aceptar un UID declarado por el cliente. El ejecutable está limitado a `kiani-qa/(default)` o a `demo-kiani-registration/(default)` si ambos emuladores están activos. Su operación en QA real requiere autorización y un acuerdo con el emisor. El proyecto puede seguir en Spark y no necesita desplegar Cloud Functions. El coste cero depende de reutilizar infraestructura existente y mantenerse dentro de las cuotas gratuitas.

El emisor transmite por un canal privado los bytes UTF-8 de un objeto JSON y su firma Ed25519 en el formato `base64url(bytes).base64url(firma)` por entrada estándar. No hay endpoint público.

| Campo | Valor |
| --- | --- |
| `purpose` | `kiani-registration/v1` |
| `projectId`, `databaseId` | Destino autorizado y base `(default)` |
| `googleSubject` | Identificador `sub` acreditado por el emisor |
| `issuedAt`, `sequence` | Emisión en milisegundos Unix y revisión entera positiva creciente por cuenta |
| `action` | `grant` o `revoke` |
| Solo para `grant` | `ageBand`: `minor` (10–17) o `adult` (18–120). `guardianConsent`: `true` para menores, `false` para adultos. `expiresAt`: expiración Unix en milisegundos |

La prueba debe llegar dentro de cinco minutos de la emisión y el permiso de alta puede durar hasta 24 horas. Una entrega idéntica es idempotente durante esa ventana. Las revisiones anteriores y los conflictos de revisión se rechazan. Si la entrega no se puede aplicar porque la cuenta aún no existe, el emisor puede emitir el estado actual con una revisión superior después del primer inicio de sesión. Durante esta fase se admite un único emisor por integración. Debe usar secuencias persistentes y dejar de firmar cuando pierde autorización para verificar esa cuenta.

Solo se guardan el tramo, la caducidad y los datos de control de repetición. La prueba, el identificador de Google y los documentos familiares no se guardan en Firestore a través del procesador. El claim de menores conserva los demás claims y por sí solo no permite el alta. Una revocación sustituye la autorización por un registro vencido con su revisión. Esto impide el alta o la finalización de un borrador incluso con un token anterior. En las reglas candidatas, ese mismo marcador suspende las escrituras de datos del perfil en las rutas protegidas y en la API académica, también para perfiles completos. La recuperación de datos del titular y el procedimiento para la retirada de consentimiento en otros tratamientos siguen sujetos a sus propios controles. [Autorización por función](registro-permisos-por-funcion.md) No borrar los registros de control mientras se acepten eventos de ese emisor.

Ejemplo para el operador técnico del emisor, con la credencial en un canal privado. El usuario de Android solo inicia sesión con Google y completa el formulario cuando su verificación está disponible.

```sh
node tools/dev/apply-registration-attestation.cjs kiani-qa '(default)' /ruta/privada/clave-publica.pem < /ruta/privada/evento-firmado
```

Si el emisor no está configurado o la cuenta carece de evidencia, el alta se detiene en el formulario con un mensaje de verificación. Una declaración del cliente carece de valor probatorio. La cola individual `registrationRequests` se retiró del cliente y su acceso se deniega en las reglas nuevas. En instalaciones con versiones anteriores de las reglas, coordinar la actualización de QA por separado.

`tools/dev/registration-emulator.test.cjs` requiere Firebase Admin SDK y los emuladores Auth y Firestore activos bajo `demo-kiani-registration`. Usar una configuración local que cargue `firestore.rules` en `(default)`. Ejecutar `node --test tools/dev/registration-emulator.test.cjs` con `firebase emulators:exec --only auth,firestore --project demo-kiani-registration`. La prueba genera claves efímeras y usa identidades ficticias.

## Lo que debe estar disponible para la prueba física

| Elemento | Requisito |
| --- | --- |
| Proyecto Firebase | Proyecto privado de QA independiente de producción. Google habilitado en Authentication. Base Firestore con nombre igual a `firestore_database_id` compilado y reglas de registro correspondientes. Confirmar esas reglas al preparar QA con autorización separada. |
| Archivo privado | `google-services.json` actual del proyecto de QA, correspondiente a `com.aistudio.menti.kxrzpm`. Debe contener cliente OAuth web de tipo 3 y cliente Android de tipo 1 para el paquete y la SHA-1 del certificado debug usado por la APK. El complemento Google Services debe generar `default_web_client_id`. |
| Certificado y App Check | Mantener el almacén de depuración de la rama. Comparar las huellas SHA-1 y SHA-256 mediante `apksigner verify --print-certs`. Si App Check se exige en QA, registrar en ese proyecto el token de depuración del dispositivo mediante el procedimiento privado existente. Mantener la protección de App Check y evitar exponer tokens en capturas, argumentos publicados o registros compartidos. |
| Dispositivo | Teléfono Android físico con Android 7.0 o superior (API 24), ABI `arm64-v8a` para la APK con Mochi en un teléfono ARM64, Google Play Services actualizado, conexión a Internet y depuración USB. Aceptar en pantalla la huella RSA del equipo de pruebas. `adb devices -l` debe mostrarlo como `device`. Documentar modelo y API sin publicar el número de serie. |
| Cuentas | Dos cuentas Google de pruebas controladas por personas adultas, con UID diferentes, en el proyecto de QA. Preparar los casos de tramo con eventos firmados de un emisor de QA y datos ficticios. Evitar datos de menores reales. |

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
- Con A y un fixture de menor, confirmar que declarar 18 años no autoriza el registro. Probar antes de la verificación, con autorización vencida y después de un evento de revocación. Con una prueba firmada vigente para A, confirmar alta y recuperación de su propio nivel. Verificar el bloqueo de IA remota.
- Cambiar a B y comprobar que el formulario y el perfil de A se liberan. Intentar dar de alta B sin evidencia propia y verificar el rechazo, aunque A haya completado su verificación. Aplicar un evento firmado de adulto para B y comprobar que los datos de B se guardan por separado.
- Volver a A. Confirmar que se recuperan los datos de A y que editar la edad o repetir el registro no cambia su tramo. Con datos ficticios, verificar el rechazo al usar la aplicación con reglas de QA incompatibles y registrar el mensaje sin volcar tokens ni respuestas de OAuth.

Anotar commit, SHA-256 del APK, versión del dispositivo, fecha, caso, resultado esperado y resultado observado. Redactar nombres, cuentas, UID y configuración de cualquier captura. La certificación requiere ejecutar estos casos en el teléfono, además del preflight y las pruebas automatizadas.

## Base de datos con nombre: prueba adicional de integración
La herramienta `apply-registration-attestation.cjs` admite la base exacta indicada en firebase.json además de `(default)`, sin ampliar la lista aprobada de proyectos. El nuevo job **registration-named-emulator** arranca Auth y Firestore en loopback dentro de `demo-kiani-registration`, usando identidades Google ficticias y una clave efímera Ed25519; comprueba la recepción y revocación del consentimiento, la autorización institucional y el aislamiento respecto a otras identidades y a la base (default). No se confunde con la prueba de OAuth físico ni con un emisor institucional operativo. No se ha cambiado ningún secreto ni desplegado nada. El estado verificable de este job figura en docs/KIANI-V1-ONLINE.md.
