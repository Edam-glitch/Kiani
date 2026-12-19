# Integración de los ocho formatos — MPAK 2.0

## Release revisada
96 actividades (12 por formato), 55 pruebas Python aprobadas en el ZIP Kiani_Diagnostic_Bank_Complete_96.zip. SHA-256 e8014b65d3e899f02c8d597ea0e869d365ccadb0ee942d9838c32c68b13c49ab.

## Interfaz
AdaptiveBankReader recibe un JSONObject validado de actividad, sessionId, callback (activityId, version, optionId) -> Boolean y parámetros de envío/reintento. Manga conserva su lector. Lectura segmentada, debate por turnos y reflexión local, simulación con estados discretos, exploración de elementos y conexiones, juego de selección/orden, expediente de caso, guion audiovisual con navegación por escenas.

Las evaluaciones no muestran material de estudio durante la pregunta; las preferencias no son correctas/incorrectas. La retención diferida necesita autorización real de exposición anterior e intervalo calculado con tiempo confiable. El booleano de UI no es un mecanismo de seguridad.

DiagnosticBankArchive comprueba la huella del ZIP y de cada banco y carga las 96 actividades sin ejecutar los scripts contenidos. DiagnosticBankLab se abre desde Perfil y permite importación por selector de archivos o carga de un asset empaquetado. No registra evidencias académicas ni recompensa práctica. Las actividades diferidas están bloqueadas en el laboratorio.

## Pendientes para AI Studio
1. Copiar el ZIP completo exacto a app/src/main/assets/diagnostic/Kiani_Diagnostic_Bank_Complete_96.zip para empaquetado de práctica. Conservar la copia fuente revisada del lado técnico; no modificar claves, IDs o versiones.
2. Conectar AdaptiveBankReader al selector determinista oficial en LearningTestScreen/MainActivity. Persistir UID, sessionId, activityId, bankVersion, activityVersion, optionId, exposición y evidencias, con transacciones idempotentes y separación de preferencias.
3. No tomar la práctica como prueba de dominio ni calificar por tiempo. Validar elegibilidad diferida antes de construir la presentación. El backend debe evaluar la opción con la rúbrica fijada, no Gemini.
4. Producir y vincular ilustraciones, clips y voces. El audiovisual actual presenta guiones/transcripción, no archivos de video. El diagrama actual presenta elementos y relaciones; las escenas gráficas completas requieren más recursos.
5. Ejecutar CI y pruebas en Android con el ZIP real. Verificar Firebase OAuth/App Check/Firestore con credenciales del propietario.

No se ha fusionado en main ni completado integración oficial de Firebase.