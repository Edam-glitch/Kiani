# Kiani — publicación Android sin tokens de depuración para estudiantes

## Objetivo y situación actual
La autenticación de usuarios (Firebase Auth) **no** sustituye Firebase App Check.
Desde 2026-11-02 Firebase AI Logic exige App Check: una app distribuida con
`DebugAppCheckProviderFactory` no puede atender a usuarios normales salvo que
alguien registre tokens de desarrollo, lo cual **no** es un modelo de publicación.

En código Android:
- `BuildConfig.DEBUG == true`: solo pruebas internas, `DebugAppCheckProviderFactory`.
- `BuildConfig.DEBUG == false`: `PlayIntegrityAppCheckProviderFactory` automáticamente.
- La verificación de App Check sucede en segundo plano; **no** se solicita ningún
  token de desarrollo a estudiantes, clientes ni usuarios finales.
- **No compartir `kiani-debug-apk` como si fuera la edición pública**.

La rama por sí sola **no habilita** el servicio en tu proyecto Firebase, no
verifica la certificación de firma, no firma un APK público y no publica la app.

## Requisito de propietario: proyecto Firebase y firma de distribución
1. Localiza la cuenta de Google propietaria del proyecto de Firebase asociado
   con `app/google-services.json`, guardado como secreto en la integración
   de GitHub. **No copies el JSON, ninguna clave ni contraseñas a chats.**
   Si no tienes acceso de propietario/editor, recupera acceso en la consola
   mediante el titular; el repositorio no concede permisos de Firebase.
2. En [Firebase Console](https://console.firebase.google.com/) selecciona
   el proyecto correcto. En Ajustes del proyecto > Tus aplicaciones, confirma
   el paquete Android `com.aistudio.menti.kxrzpm` (no cambiarlo sin plan
   de migración, porque las instalaciones y firmas existentes dependen de él).
3. Prepara y conserva **una identidad estable de firma de lanzamiento**
   (keystore de subida). No reutilices una keystore efímera generada por CI.
   En Play Console > Integridad de la aplicación, identifica el certificado
   de **firma de la aplicación** de Google Play; es diferente del certificado
   de subida y es el que firma las versiones entregadas por Play.
4. En Firebase > Seguridad > App Check > Aplicaciones registra la aplicación
   Android con **Play Integrity** e introduce el SHA-256 del certificado
   apropiado para cada canal admitido. Revisa además la API Play Integrity y
   la vinculación del proyecto Google Cloud/Play Console.
5. Las restricciones avanzadas de App Check dependen de cómo distribuyas:
   - **Solo Google Play:** PLAY_RECOGNIZED requerido, LICENSED requerido,
     sin exigir expresamente nivel de integridad del dispositivo.
   - **Solo fuera de Google Play:** PLAY_RECOGNIZED no requerido,
     LICENSED no requerido, exigir integridad del dispositivo.
   - **Google Play y fuera de Google Play:** PLAY_RECOGNIZED requerido,
     LICENSED no requerido, sin exigir expresamente integridad del dispositivo.
   Estos son los valores iniciales recomendados en la documentación de Firebase
   (revísalos en la consola para tu caso). Una APK aún no publicada podría no
   obtener PLAY_RECOGNIZED y fallar si se configura como solo Play.
6. Verifica que **Firebase AI Logic** esté habilitado para el proyecto correcto,
   que la clave de API usada por ese Android permita `firebasevertexai.googleapis.com`
   cuando esté restringida, y que las credenciales/permisos/cuotas estén
   configurados. Mantén Firebase Auth para identificar a cada estudiante.
   Los errores 401/403 pueden venir de autenticación, App Check o restricciones
   de servicios: la pantalla por sí sola no identifica cuál fue.
7. Establece cuotas, monitorización, presupuesto y alertas de costes antes de
   abrir las funciones de IA al público.

## Validación / lanzamiento
1. Configura un proceso de firma de **release** que no incluya certificados
   privados en el repositorio (Gradle usa `KEYSTORE_PATH`, `STORE_PASSWORD`
   y `KEY_PASSWORD`, con alias de firma `upload`). Conserva copias seguras.
2. Genera un paquete firmado **release**, distinto del debug que produce CI.
3. Prueba con un equipo que nunca haya registrado tokens de depuración.
   Abre sesión, responde el diagnóstico completo, guarda el resultado,
   personaliza a Mochi, cierra y abre sesión, y prueba conexión limitada.
4. Verifica en Firebase App Check > Métricas que las solicitudes de
   Firebase AI Logic se acepten, y consulta los códigos de rechazo si no.
5. Distribución previa: Google Play prueba interna/cerrada permite usuarios
   invitados que instalan normalmente. También puedes estudiar distribución
   externa firmada, con la configuración de veredictos indicada arriba;
   asegúrate de cubrir las reglas de verificación de desarrolladores Android.
6. Después de probar distintas marcas/versiones Android, preparar la ficha
   de Google Play, la política de privacidad, manejo de datos, cuentas y
   eliminación de cuenta y cumplimiento infantil cuando aplique.
7. No modificar reglas para permitir llamadas sin App Check ni insertar
   tokens de depuración universales en el cliente. No almacenar claves
   privadas de servicios de IA dentro del APK.

## Límites de esta implementación
- El APK descargado actualmente desde GitHub Actions es un **debug APK**.
  Seguirá utilizando el proveedor de depuración; no sirve para verificar
  que la edición pública resuelve el error de autorización.
- La compilación CI valida código y pruebas unitarias, pero no autentica en
  Firebase con el certificado de Google Play ni comprueba App Check en móviles
  de terceros.
- Un Android modificado, sin servicios requeridos o sin integridad reconocida
  podría no pasar Play Integrity; ningún proveedor garantiza todos los
  dispositivos posibles. Diseña mensajes claros de compatibilidad.

## Referencias oficiales
- https://firebase.google.com/docs/app-check/android/play-integrity-provider
- https://firebase.google.com/docs/ai-logic/production-checklist
- https://firebase.google.com/docs/ai-logic/app-check
- https://developer.android.com/google/play/integrity/setup
