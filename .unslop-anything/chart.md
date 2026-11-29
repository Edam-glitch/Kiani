# Kiani — contexto de auditoría visual

- Android nativo Kotlin / Jetpack Compose Material 3. Público educativo, con menores únicamente tras superar las puertas de seguridad y publicación. No distribuir el APK privado.
- Tareas principales: entrar como invitado o Google, completar perfil y diagnóstico, estudiar un tema, usar tutor, cuidar a Mochi y personalizarlo. Mantener paridad local salvo respaldo opcional de Google.
- Dirección visual: identidad propia, cálida, lúdica y educativa; no convertir toda la app en un panel de tarjetas, ni en una plantilla minimalista genérica. Mantener arte original válido y controles de accesibilidad. El dueño rechazó el huevo antiguo, el inicio y las clases de la APK probada el 29/11/2026.
- Prioridad de auditoría: entrada, nacimiento de Mochi, inicio, clases y lector; después mundo, tienda, arcade, tutor y perfil. Respetar saldo, persistencia, seguridad y reglas pedagógicas. No eliminar funciones para reducir hallazgos.
- Evidencia: la APK anterior 7dcb6fa abrió en el teléfono y la narración funcionó. Manga Studio y registro posterior aún no se verificaron juntos en teléfono. No inventar métricas ni tratar el detector como certificado de calidad.
- Herramienta: tools/ux/unslop-anything, versión 3.2.0, MIT. Desde raíz: node tools/ux/unslop-anything/scripts/detect.js app/src/main/java/com/example/ui app/src/main/java/com/example/MainActivity.kt app/src/main/res --platform mobile --json
- Registrar diagnóstico, contexto de hallazgos, correcciones, capturas antes/después, comprobaciones efectivas y pendientes. No enviar código privado a servicios adicionales. No consumir créditos Codex para un escaneo estático.

- Aprobado Jetsnack con paletas Kiani intactas. No importar degradados ornamentales, datos de demostración o imágenes de terceros. Reservar a REA interfaces pedagógicas, tienda y Mochi Heist.
