# Rescate Kiani: revisión de segunda propuesta DeepSeek

- Ejecución 46831306273: agente completó; guardado rechazado por firebase-blueprint.json protegido. Parche recuperado íntegro del artefacto 15580771203 y revisado.
- Se conserva el cambio de Material3 a 1.5.0-alpha04 con BOM 2025.10.00, sin cambiar SDK, y la regresión de perfil incompleto 22 años/universidad (timestamps de servidor explícitos).
- No se aplica el cambio de strings.xml ni el test de configuración propuesto: firestore_database_id ya existe en firebase_applet_config.xml, que fue excluido de la copia del agente. Duplicarlo podría romper el merge de recursos. No se modifica blueprint ni se afirma causa en Firebase real.
- Se mantienen firma, reglas, credenciales y producción intactas. Pruebas pendientes de nueva CI. El resultado anterior Android 46830391637 falló por 1.4.1 inexistente; Firestore 46830391657 pasó.
