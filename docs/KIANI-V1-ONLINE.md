# Kiani V1 — una sola edición conectada
Requisito del propietario: no ofrecer acceso independiente, invitado ni uso sin Internet. Google/Firebase es la única entrada. El registro incompleto abre directamente el formulario; luego el diagnóstico. La pérdida de conectividad validada cierra las pantallas de uso, incluidas las actividades Godot. No se borran bases de datos ni copias de seguridad antiguas; se retira su ruta de acceso independiente en la aplicación. La antigua pantalla se conserva exclusivamente como fixture de pruebas para no perder cobertura del perfil educativo y migración de datos.

## Reutilización
- Now in Android (Android Open Source Project), Apache-2.0: NiaButton, blob 795c88d72d777d7e87112fff936adfeab0ff515a. Adaptado en KianiPrimaryButton (colores, forma y tamaño accesible), conectado a acceso, registro e inicio. Fuente: https://github.com/android/nowinandroid/blob/main/core/designsystem/src/main/kotlin/com/google/samples/apps/nowinandroid/core/designsystem/component/Button.kt . Licencia incluida.
- Se conservan las integraciones anteriores de Material 3, Jetsnack, Lottie, H5P, Firebase, Godot y contenidos originales; conservar un componente no certifica su funcionamiento.

## Validación pendiente
Pruebas unitarias y de interfaz; comprobar con conexión real y cuenta autorizada; comprobar los cinco juegos y Mochi con paquete 3D instalado. No se publica ni fusiona esta rama. El registro y recuperación por Google dependen del servicio Firebase real configurado.

## Checkpoint 19 de diciembre — regresiones
CI 50452622081, revisión 8d314398: compilación Kotlin correcta; 240/244 pruebas aprobadas. Los errores reproducidos apuntan a dos regresiones introducidas en la transición a una edición conectada: la etiqueta del encabezado de Perfil cambió (test de navegación línea 241), y la bienvenida histórica movida a fixture perdió el contenedor desplazable requerido por los recorridos de diagnóstico (IntegratedProfileTest línea 95). Se reincorpora la etiqueta conocida y el contenedor desplazable en el fixture; no se modifican ni deshabilitan las aserciones. CI de esta revisión pendiente. La ruta de producción permanece exclusivamente online. Siguiente: validar pruebas, recuperar respaldo en cuenta conectada y conectar motor de perfil P1 al flujo autenticado.
