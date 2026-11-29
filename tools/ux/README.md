# Auditoría visual con unslop-anything

Herramienta de desarrollo, no dependencia de Android. Versión 3.2.0, origen https://github.com/erkamyaman/unslop-anything/tree/ae5d3970fc08d969989150fc4d5a4ec896210c92/skills/unslop-anything. MIT; LICENSE original incluido. Se copian instrucciones, referencias y detector sin modificar. No se ejecuta el instalador npm ni se añaden dependencias.

Requiere Node.js 18 o superior. Desde la raíz de Kiani:

```sh
node tools/ux/unslop-anything/scripts/detect.js app/src/main/java/com/example/ui app/src/main/java/com/example/MainActivity.kt app/src/main/res --platform mobile --json
```

Salida 0: sin hallazgos al umbral; 2: hallazgos; 1: error o escaneo incompleto. El código 2 no implica error de compilación. Verificar cada hallazgo en contexto. No ignorar reglas para ocultar defectos. `--list-rules` enumera reglas. El archivo .unslop-anything/chart.md conserva el contexto del producto. El detector no verifica rendimiento, funcionalidad ni calidad visual de una app ejecutada. Revisar capturas y probar controles antes de cerrar módulos. No instalar globalmente ni enviar datos a terceros.

En ChatGPT web, usar estas referencias como instrucciones del proyecto, no afirmar que se registró una extensión nativa del producto ChatGPT. Codex puede leer AGENTS.md y ejecutar el detector local cuando haga falta; no necesita instalación global.
