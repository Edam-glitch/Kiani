# Paso 2 — preparación del esquema Turso QA

Estado: revisión estática; ninguna ejecución remota autorizada. Esquema de referencia: `services/kiani-sync/schema.sql`, blob `ee56dee0b8fdfe4ab5d89e594f4f408a5c51e4fe`. Conservar el esquema completo y sus catálogos; no crear una versión reducida.

## Validación local sin credenciales
Desde la raíz del repositorio, ejecutar `python3 services/kiani-sync/recovery_sql_test.py` y, con Node 22, `node --test services/kiani-sync/*.test.mjs`. Comprobar también creación del esquema completo en SQLite en memoria, `PRAGMA integrity_check`, `PRAGMA foreign_key_check`, 20 artículos y 12 recompensas, ausencia de cuentas iniciales y repetición del esquema en una copia desechable. No ejecutar workflows de pago ni despliegue.

## Puerta de autorización remota (pendiente)
- Confirmar plan gratuito y destino exacto `kiani-qa` en la organización del propietario; no utilizar otra base. Confirmar que no contiene objetos de usuario mediante consulta de solo lectura a sqlite_schema. Si contiene objetos, detenerse; no aplicar esquema inicial como migración.
- Revisar el SHA del esquema nuevamente. Contiene DROP TRIGGER para wallet_operation_atomic; por ello no aplicarlo sobre una base existente. Usar ejecución transaccional compatible con libSQL, preservando cuerpos BEGIN/END de triggers; no dividir por punto y coma ni usar pipeline sin rollback. Verificar soporte de transacción y claves foráneas antes de escribir.
- Tras autorización separada, aplicar exclusivamente a la base QA vacía, verificar objetos, catálogos y ausencia de cuentas; detenerse ante cualquier error. No importar datos reales. No exponer SQL mediante Worker público.
- Secretos esperados: TURSO_URL, TURSO_AUTH_TOKEN, KIANI_RECOVERY_PEPPER (32 bytes hex). No copiar valores al repositorio, Android, logs o chat. Verificar vigencia del token y conservar el pepper de forma privada.
- La plantilla wrangler.toml conserva workers_dev=false y preview_urls=false. No cambiarla ni desplegar en esta fase. El Worker Hello World creado por el propietario no constituye una prueba de recuperación.
- Antes de activar el cliente, revisar contrato del Worker, protección de logs, cuotas, prueba de alta/copia/recuperación con identidad sintética y revocación del dispositivo anterior. Solicitar autorización independiente para cada cambio remoto.

Sin ejecución de pruebas en esta revisión documental; no certificar compatibilidad real hasta completar las verificaciones.
