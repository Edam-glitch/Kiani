# Contrato de integración · Propuesta sin activar

El componente está aislado en la rama de Code 2. El flujo real sigue atendido por `LearningTestScreen`. La prueba de referencia se encuentra en [ProfileExperienceTest.kt](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileExperienceTest.kt). No se requiere cambiar Gradle, la navegación, las reglas remotas ni la base de datos para repetirla.

## Ensayo local con una persona ficticia

```kotlin
// El anfitrión de prueba retiene este almacén en RAM solo para este caso.
val memory = MemoryProfileStore()
val session = ProfileSession("secundaria", memory)

// Dentro de la composición del ensayo
MentiTheme {
    ProfileExperience(
        session = session,
        onExit = { /* retirar esta instancia de la composición */ },
        reduceMotion = true,
        reader = null
    )
}
```

Crear el controlador una vez por apertura fuera de la recomposición. La entrada de nivel es una clave vigente de `EducationLevels`. `onExit` indica que se cerró la vista. **Salir no implica haber completado el diagnóstico.** Para reabrir, crear otra sesión con el mismo almacén del caso ficticio. Si existe un borrador válido se ofrece reanudar. Al cambiar de persona, llamar a `detach()`, detener la lectura, retirar la composición y proporcionar un almacén separado. No reutilizar el mismo registro aunque coincidan los niveles.

Se consumen `frames` y acciones vinculadas al estado visible. No volver a emitir eventos contra un estado más reciente. El detalle de `SessionRecord`, revisiones y errores está en [Arquitectura](ARQUITECTURA-PRESENTACION.md). Un borrador solo contiene respuestas confirmadas. Los controles de resultado, posición de lectura y selección provisional son estado transitorio de presentación.

## Requisitos antes de conectar datos reales

1. **Code Prime y Code 2** deben acordar el vínculo a la cuenta existente, nivel, tipo de registro, versión de checkpoint y edición de presentación. No crear otra identidad. Rechazar registros de otro ámbito antes de entregarlos al controlador. Mantener las versiones incompatibles sin borrado automático.
2. **Code Prime** debe especificar la transacción y protección de datos. Guardar revisión, borrador, resultado vigente y anterior como una unidad. La operación debe distinguir un fallo antes de escribir de pérdida del acuse. Comparar contra la revisión esperada y reconciliar una coincidencia exacta. Al confirmar un resultado útil, promover el borrador y actualizar el estado de finalización en una sola operación. No marcar completado por pausa, descarte, solo omisiones o error.
3. **Code 2** adaptará la presentación a una operación asíncrona con estado de guardado y exclusión de eventos hasta recibir confirmación duradera. El contrato de RAM es inmediato. Nunca ejecutar Room ni bloquear el hilo de UI dentro de `read` o `replace`. No simular confirmación durable con una caché y una escritura posterior. Invalidar los retornos asíncronos tras cambiar de cuenta.
4. **Propietario y coordinación central** definirán minimización, conservación de historial, tratamiento de menores, integridad, copias, exportación y borrado. No enviar a registros, sincronización o servicios de terceros los textos P1, perfiles, pantallas o eventos. La edición E1 no añade identidad, demografía, tiempo ni texto libre. Los checkpoints siguen siendo información educativa sensible.
5. **Dirección visual y docente** revisarán textos, orden, selección provisional del avatar, accesibilidad, uso de voz y comparación. Ninguna modalidad de apoyo puede penalizar automáticamente el desempeño. Si se desea distinguir evidencias de lectura asistida, hará falta un contrato versionado y aprobado antes de habilitar esa interpretación.

## Archivos compartidos que requieren coordinación previa

Rutas relativas a `app/src/main/java/com/example/` salvo indicación contraria. Ninguna se modificó en esta fase.

| Superficie | Intervención propuesta tras autorización |
|---|---|
| `MainActivity.kt`, condición `ClassicEntry.DIAGNOSTIC` | Seleccionar la implementación después del registro. Mantener cambio de cuenta, retorno y reevaluación sin duplicar navegación. |
| `ui/viewmodel/MentiViewModel.kt` y, si corresponde al modo local, `ui/viewmodel/LocalMentiViewModel.kt` | Ser propietarios del ciclo de vida, coordinar operaciones asíncronas y confirmar resultados. Conservar las protecciones de envío del diagnóstico anterior. |
| `data/local/KianiDatabase.kt` y DAO, migraciones y pruebas que designe Code Prime | Aislar el almacenamiento P1 y la edición visual por cuenta e intento. Acordar atomicidad, recuperación e integridad. No escribir P1 sobre el campo del diagnóstico heredado. |
| `data/local/KianiRegistration.kt` y `ui/screens/OnboardingScreen.kt` | Mantener el contrato de salida del registro. Solo considerar un cambio si la validación conjunta descubre una dependencia indispensable. |
| `ui/screens/LearningTestScreen.kt`, `ui/theme/`, `ui/components/` y `app/src/main/res/values/strings.xml` | Conservar como referencia y vía de retorno. La integración propuesta permite dejarlos intactos. Toda edición visual compartida o traslado de textos requiere aprobación de la dirección visual. |

## Activación reversible

1. Empezar con el selector local de versión desactivado en el punto de entrada. No requiere infraestructura remota. Probar primero un anfitrión interno con perfiles ficticios.
2. Reservar P1/E1 para intentos nuevos habilitados expresamente. Mantener una sesión heredada con su tipo original, `LegacyDiagnostic`, `LocalDiagnosticQuestions`, `DynamicDiagnosticController` y `LocalLearningRecommendation`. Nunca intentar interpretar un fallo P1 como una sesión antigua.
3. Para cada intento iniciado, fijar su tipo y versión. Al desactivar nuevas altas, mantener los borradores P1 aislados y reanudables con su lector compatible o aplazados hasta recuperar una versión segura. Mantener disponible el perfil anterior. Evitar abrir simultáneamente dos recorridos de distinto tipo para la misma persona.
4. Verificar con el anfitrión real la ruta completa desde el registro hasta el regreso, inicio y reevaluación, cambio de cuenta, cierre durante escritura, migración, pérdida de acuse y vuelta a la opción clásica. Confirmar que no cambian saldos, juegos, Mochi ni progreso ajeno al diagnóstico.
5. Exigir autorización posterior para generar un artefacto de prueba y efectuar [validación física](ACCESIBILIDAD.md). Mantener el paso 3 abierto hasta completar y revisar las evidencias.

La compatibilidad con `AdaptivePedagogyEngine` se limita a estrategias y evidencias existentes. `DiagnosticBankLab`, `MangaDiagnosticReader` y MPAK 2.0 siguen por su vía actual. No se incluyeron medios nuevos, KALE, ejecución del paso 5 ni sincronización.

**Solicitud conjunta para la siguiente fase.** Autorizar en una ventana coordinada los cambios mínimos de entrada, ViewModel y almacenamiento con Code Prime, la revisión visual y docente, y un plan de ensayo integrado y físico separado de cualquier publicación. Delimitar los archivos compartidos antes de editarlos. Este documento no activa esa autorización.
