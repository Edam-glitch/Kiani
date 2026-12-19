# Kiani — Integración del lector de manga

Componentes creados en ui/components: MangaDiagnosticReader.kt y MangaBankPresentation.kt. El lector recibe un MangaDiagnosticContent sin claves, rúbricas ni notas de evaluación. Su callback emite únicamente el ID de opción; la calificación y persistencia corresponden al motor.

## Contrato con AI Studio

- Validar el banco revisado antes de incorporarlo. Fuente: Kiani_Diagnostic_Bank_01_revisado.zip (12 actividades y 13 pruebas Python aprobadas). Mantener IDs y versiones exactos, no reescribir las actividades ni alterar las respuestas.
- Seleccionar actividad mediante el motor y conservar sessionId, activityId y activityVersion. Usar MangaBankPresentation.fromActivity(item) para construir la presentación de actividades inmediatas. Para diferidas verificar primero exposición registrada, intervalo mínimo y hora de servidor; solo entonces pasar authorizedDeferredRetrieval=true. Este parámetro no es una garantía de seguridad por sí solo: el backend debe comprobar la elegibilidad.
- Invocar MangaDiagnosticReader(content, sessionId, onSubmit = {...}) desde la ruta del diagnóstico cuando el motor seleccione manga. Mantener intacta la ruta actual hasta completar esta conexión. El callback devuelve true si el motor acepta el envío; para errores asíncronos incrementar retryRevision y actualizar submitting. No usar el texto ni el índice de opción para calificar. Persistir los identificadores, versión y evidencia; preferencias sin puntuación.
- No entregar al cliente claves de respuesta si se requiere evaluación autoritativa. El adaptador local transforma datos validados, pero no protege secretos contenidos en un JSON distribuido. En producción es preferible servir la proyección autorizada desde backend.
- Retención diferida: se omiten las viñetas y las afirmaciones temporales ficticias del guion. El contexto de pregunta debe revisarse para que no contenga la respuesta. Retención inmediata: las viñetas desaparecen al abrir la pregunta; todavía requiere controlar ayudas y pistas del enunciado.
- Recursos: imageFor recibe clave activityId/activityVersion/panel-N. Solo vincular arte aprobado. Sin arte, se presenta explícitamente escena narrada, acción y diálogos; no es manga ilustrado definitivo.

## Estado

Componentes y cuatro pruebas Robolectric añadidos. No se ha conectado el lector al selector del diagnóstico ni subido el banco íntegro a GitHub en esta intervención. No se ha ejecutado el lector en Android real. Mantener la calibración empírica pendiente.
