# Agente independiente Kiani — DeepSeek
Estado inicial: configurado en Git, sin ejecución ni credencial verificada.
Modelo único: opencode/deepseek-v4.1-flash-free. OpenCode CLI 2.4.3.
Rama: agente/deepseek-kiani. Base: c433974bcdae35d26f051e2e106c933c6c98b744. No modificar main.
No se dispara por comentarios: GitHub exige el workflow en la rama predeterminada para issue_comment.
En su lugar, una modificación explícita de tools/agente/orden.json en esta rama inicia el agente.
No crear esa orden hasta confirmar el presupuesto de Actions con bloqueo de cobros y el acceso gratuito del proveedor.
El secreto OPENCODE_API_KEY se añade en GitHub, nunca en el repositorio ni en el chat.
No activar créditos, recargas ni sustitutos de pago. Si el modelo no está disponible, parar.
Primera orden: probe, sin copia de Kiani, respuesta KIANI_DEEPSEEK_OK.
Después: develop, con instrucciones completas del propietario. El agente debe leer AGENTS.md y CLAUDE.md; la autorización del propietario sustituye la división de roles de AGENTS.md para esta rama.
La copia de trabajo no contiene el historial Git ni los archivos de configuración sensibles identificados. El agente no recibe secretos de Firebase o firma, ni permisos de escritura GitHub. En esta primera configuración, no puede ejecutar shell, usar subagentes ni llamadas web. Puede leer y editar código. Las propuestas se guardan por un trabajo separado que valida rutas y modos sin ejecutar el código.
ChatGPT revisa el commit, solicita pruebas y corrige mediante nuevas órdenes. Las modificaciones del agente no activan automáticamente otras pruebas (GitHub no dispara push workflows con GITHUB_TOKEN); la rama aislada tampoco está incluida en los triggers originales. Tras revisar los cambios, integrar en rama de QA autorizada para activar CI. Nunca ejecutar código no revisado con secretos.
Si no se puede probar alguna función físicamente o faltan permisos de Firebase, declarar el bloqueo. No presentar compilación ni reglas locales como prueba de funcionamiento real.
