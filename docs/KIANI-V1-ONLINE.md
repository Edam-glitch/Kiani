# Kiani V1 — una sola edición conectada
Requisito del propietario: no ofrecer acceso independiente, invitado ni uso sin Internet. Google/Firebase es la única entrada. El registro incompleto abre directamente el formulario; luego el diagnóstico. La pérdida de conectividad validada cierra las pantallas de uso, incluidas las actividades Godot. No se borran bases de datos ni copias de seguridad antiguas; se retira su ruta de acceso independiente en la aplicación. La antigua pantalla se conserva exclusivamente como fixture de pruebas para no perder cobertura del perfil educativo y migración de datos.

## Reutilización
- Now in Android (Android Open Source Project), Apache-2.0: NiaButton, blob 795c88d72d777d7e87112fff936adfeab0ff515a. Adaptado en KianiPrimaryButton (colores, forma y tamaño accesible), conectado a acceso, registro e inicio. Fuente: https://github.com/android/nowinandroid/blob/main/core/designsystem/src/main/kotlin/com/google/samples/apps/nowinandroid/core/designsystem/component/Button.kt . Licencia incluida.
- Se conservan las integraciones anteriores de Material 3, Jetsnack, Lottie, H5P, Firebase, Godot y contenidos originales; conservar un componente no certifica su funcionamiento.

## Validación pendiente
Pruebas unitarias y de interfaz; comprobar con conexión real y cuenta autorizada; comprobar los cinco juegos y Mochi con paquete 3D instalado. No se publica ni fusiona esta rama. El registro y recuperación por Google dependen del servicio Firebase real configurado.

## Checkpoint 19 de diciembre — regresiones
CI 50452622081, revisión 8d314398: compilación Kotlin correcta; 240/244 pruebas aprobadas. Los errores reproducidos apuntan a dos regresiones introducidas en la transición a una edición conectada: la etiqueta del encabezado de Perfil cambió (test de navegación línea 241), y la bienvenida histórica movida a fixture perdió el contenedor desplazable requerido por los recorridos de diagnóstico (IntegratedProfileTest línea 95). Se reincorpora la etiqueta conocida y el contenedor desplazable en el fixture; no se modifican ni deshabilitan las aserciones. CI de esta revisión pendiente. La ruta de producción permanece exclusivamente online. Siguiente: validar pruebas, recuperar respaldo en cuenta conectada y conectar motor de perfil P1 al flujo autenticado.


## Checkpoint 19 de diciembre — recuperación conectada
CI 50454744589 del commit a5b0a715110fdcaecfea184ac0173b91a9b7f32a: **244/244 pruebas, 0 fallos, 0 errores, 0 omitidas**; BUILD SUCCESSFUL, 61 suites. Se corrigieron las cuatro regresiones sin eliminar cobertura.

Esta revisión añade borradores del diagnóstico por UID Google y nivel educativo, preserva el borrador heredado de otros estudiantes y guarda cada respuesta antes de la siguiente petición. Integra respaldo cifrado de Android 9+ cuando el transporte es compatible y recuperación manual por llave o archivo cifrado reutilizando PortableRecoveryKey y PortableBackup. Disponible desde el diagnóstico y Perfil después de autorizar la sesión. Rechaza copias ajenas y no sustituye un borrador existente; no es una segunda cuenta ni una copia completa de la información remota. Añade pruebas de aislamiento, restauración y conflictos. CI pendiente; no se ha verificado restauración física ni una APK. Siguiente: comprobar CI, completar integración del motor educativo P1 en la ruta Google, verificar consistencia transaccional de perfil/Mochi y ampliar pruebas (incluido emulador si disponible).


## Checkpoint — consistencia de finalización del diagnóstico
Recuperación conectada: commit 64e953505a06a7bf4e1e73c4f7fd4bf7a3a30dc7, CI 50455441114 en ejecución. Esta revisión hace transaccional la finalización del diagnóstico y creación de Mochi: si una escritura falla, no queda un perfil falsamente finalizado; si ya existe el compañero no se reinicia. La insignia se actualiza leyendo el perfil vigente y no debe revertir una finalización aceptada. Se añade una prueba de rollback y reintento en el emulador Firestore e incorpora el trabajo existente de pruebas de reglas al CI de esta rama pública, solo con proyecto demo aislado, sin tocar reglas ni producción. Validación pendiente. Siguiente prioridad: conectar el motor P1 y conservar borradores clásicos existentes, luego comprobar APK privada.


## Checkpoint — P1 conectado
CI 50455441114 del commit 64e953505a06a7bf4e1e73c4f7fd4bf7a3a30dc7: **246/246, 0 fallos/errores/omitidas**, BUILD SUCCESSFUL. CI 50455669387 del commit 7d180a9a629977469b4cbdfe1e54e31a73a22205: emulador aislado Firestore aprobado; unitarias aún en ejecución.

Esta revisión integra el motor P1, sus actividades, sesión, resultados y validación existentes dentro del flujo Google. Los borradores clásicos existentes siguen en el recorrido anterior sin borrado; los nuevos diagnósticos usan P1. Constata conexión, sesión y consentimiento del servidor antes de abrir/escribir la caché Room cifrada de P1; separa UID y nivel de las identidades históricas. Reutiliza las transiciones, revisión y protección existentes y prueba aislamiento. Solo al confirmar el usuario se sincroniza un resumen pedagógico real y se prepara Mochi; no se infiere un estilo fijo ni se inventa confianza. **Pendiente:** CI de esta revisión y correcciones, ampliar la copia de seguridad manual y Android Auto Backup para incluir los registros P1 nuevos (la recuperación clásica está aprobada, no cubre todavía P1), probar flujo conectado y preparar APK privada firmada si hay acceso. No declarar terminados los pasos 2.5 ni 3 todavía.


## Checkpoint — copia manual P1
CI 50455669387 del commit 7d180a9a629977469b4cbdfe1e54e31a73a22205: ambos trabajos aprobados (unitarias y emulador Firestore). CI 50456063504 del commit e70e960df3fcb64239b7d043cc4e55000b09f9d7: el emulador pasó; la compilación inicial no arrancó por resolución transitoria del plugin Gradle Foojay 1.0.0, antes de ejecutar pruebas. Se reintentó el trabajo fallido. 

Esta revisión amplía la pantalla conectada de recuperación a P1: borrador, resultado vigente y anterior, revisión y nivel, usando los mismos formatos criptográficos existentes de llave y archivo. Valida UID Google y consentimiento vigente, no sobreescribe ningún perfil ya guardado, no confunde una llave P1 con un borrador clásico, y conserva los formatos previos. Se añade prueba de exportación/importación real con cifrado y rechazo de cuenta/nivel ajenos. Pendiente CI, transporte Android Auto Backup de P1, validación física y APK privada.


## Checkpoint — Android Auto Backup P1
Copia manual P1: commit 04ee3edd5a3ce0ea4327207079d5efe7862fd41e, CI 50474571949: emulador Firestore aprobado; unitarias en ejecución. Reintento CI de e70e960d sigue en curso.

La revisión integra las tres ranuras P1 y revisión en el BackupAgent existente con archivo temporal privado incluido únicamente en reglas compatibles (Android 9+ con cifrado del transporte, Android 12+ cloud deshabilitado si no permite cifrado; también transferencia del dispositivo). No exporta Room ni Keystore. Tras restaurar, re-cifra los registros con la bóveda del dispositivo destino en una zona pendiente y adopta solo la cuenta Google/nivel autorizados; conserva variantes incompatibles y nunca sustituye progreso. Añade recorrido de comprobación al entrar, estados de reintento/conflicto y pruebas de copia a otra base con otra clave, aislamiento y archivo corrupto. La copia de las restantes áreas sincronizadas sigue dependiendo de Firebase, no es un respaldo íntegro de toda la aplicación. Pendiente: CI, revisión del recorrido real con cuenta y transporte Android, firma/compilación privada QA. No certificar restauración física sin prueba.
