# Persistencia futura de P1/E1

[Contrato Kotlin](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfilePersistence.kt) · [Controlador](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileSession.kt) · [Doble de prueba](../../app/src/test/java/com/example/ui/pedagogy/profile/SimulatedProfileStore.kt)

## Separación y datos

El primer constructor de `ProfileSession` conserva `ProfileSessionStore` inmediato para ensayos en RAM. No se permite colocar E/S bloqueante en ese puerto. La sobrecarga `ProfileSession(lease, store)` acepta `AsyncProfileStore` y ejecuta tanto `read` como `commit` en `Dispatchers.IO`. El controlador conserva el estado de UI y su selección. El puerto externo aporta el compromiso de durabilidad. La única implementación asíncrona de esta entrega vive en pruebas.

| Campo | Invariante |
|---|---|
| `ProfileOwner` | Cuenta estable, perfil y clave de nivel, procedentes del anfitrión. Su representación de depuración se oculta. P1 solo recibe nivel y respuestas. |
| `ProfileLease` | Se crea por apertura. La instancia distingue dos sesiones consecutivas del mismo titular. Es una referencia de ciclo de vida, sin función de autenticación. |
| `ProfileSnapshot` | Un titular, revisión monotónica del conjunto, borrador, resultado vigente y anterior. Vacío inicial en revisión cero. Un descarte no reinicia el contador. |
| `Binding` | Une a cada checkpoint el titular completo, intento, revisión del conjunto, posición, estado, formato independiente de la cabecera y edición visual. |
| `BoundAttempt` | P1 canónico de hasta 1.024 caracteres. Al leer se vuelve a calcular la ruta, se comprueba el nivel y se reconstruye la vinculación esperada. |
| `DRAFT`, `AWAITING_CONFIRMATION`, `FINISHED` | Un borrador sin más preguntas todavía necesita confirmación. Solo un intento completo con alguna selección puede promoverse a resultado. Pasar todo permite cerrar sin reemplazar el anterior. |

Cada actualización vuelve a vincular **todos** los campos presentes a la revisión nueva. Una misma respuesta conservada en el historial puede tener otra posición y revisión. El intento anterior debe ser menor que el vigente. Un borrador es el siguiente intento tras el vigente o el cero si aún no hay resultado. El intento de P1 elige una forma pedagógica. Descartar permite reutilizar ese número. Para evitar que un mensaje tardío lo confunda con el intento anterior, la operación incluye revisión y apertura activa. Agotar el contador bloquea la escritura.

El adaptador deberá elegir el lector por metadato explícito. `DiagnosticFormat.LEGACY` queda reservado al lector histórico. El controlador asíncrono solo abre P1 con presentación E1. Rechaza vinculaciones cruzadas, campos incompatibles e intentos incompletos en el espacio de resultados. Una versión desconocida se conserva para su lector, sin reconversión automática.

## Transacción exigida al adaptador real

1. Leer únicamente el ámbito acreditado por el anfitrión. Verificar que la apertura sigue vigente. Reservar una respuesta vacía para ausencia real. Una clave inaccesible, datos dañados o lectura fallida producen error.
2. Preparar el nuevo conjunto con `revision = expectedRevision + 1`. Dentro de la transacción, volver a comprobar el titular activo, la apertura, la revisión leída y los vínculos. Verificar la cancelación antes del punto de compromiso. Solo puede ganar una operación por revisión.
3. Proteger y reemplazar de forma atómica el manifiesto y los intentos. Al confirmar, mover el vigente a anterior, el borrador a vigente y vaciar el borrador. La finalización local se deriva del vigente confirmado. Mantener intacto el análisis clásico.
4. Devolver únicamente la imagen ya comprometida. Ante una revisión distinta devolver la ganadora autenticada sin escribir. El controlador acepta una coincidencia completa con el candidato incluso si la confirmación anterior se perdió. Si difiere, `CHANGED` solicita recarga. Una revisión inferior a la última observada se rechaza. La protección contra restauraciones antiguas entre procesos depende de una referencia de revisión confiable del anfitrión.
5. Ante `IOException` el desenlace puede ser incierto. El reintento manual conserva exactamente el candidato y su revisión esperada. No hay cola, confirmación optimista, repetición automática ilimitada ni sobrescritura forzada. El adaptador traducirá los errores recuperables de su proveedor a este contrato.
6. Al cambiar de cuenta, invalidar primero la apertura en el anfitrión, ejecutar `detach()`, retirar la vista y eliminar cualquier proyección entregada. Abrir otro ámbito. Cancelar después de un commit no lo deshace. La siguiente apertura recupera la última imagen válida.

## Protección pendiente

`SnapshotProtection` declara sellado y apertura, sin implementación. El adaptador deberá usar el mecanismo aprobado por Code Prime para cifrado autenticado y gestión de claves, cubrir también las posiciones vacías y verificar los datos contra cuenta, perfil, nivel y revisión confiables. Proteger los metadatos relevantes de versión, intento, estado y posición. Una comprobación de sintaxis P1 por sí sola acepta cambios que siguen siendo respuestas válidas. No usar el texto P1 ni su hash simple como prueba de autenticidad.

`LOCKED` permite reintentar sin sustituir contenido, `INTEGRITY` bloquea la interpretación e `INACTIVE` cierra el controlador. Un fallo no autoriza borrar la última copia íntegra, acceder a la de otra persona o sustituirla por valores por defecto. Los registros de depuración deben excluir claves, tokens, eventos, respuestas y resultados. La política de conservación, revocación, borrado, recuperación de claves y tratamiento de menores requiere aprobación. Sin escritura real, criptografía o sincronización en esta fase.
