# Evidencia de ejecución y rendimiento

Validación del 30 de noviembre de 2026, Godot oficial `4.6.stable.official.89cea1439` para Linux x86-64. El juego usó Compatibility (OpenGL) y Mesa llvmpipe 25.0.7 con Xvfb, sin aceleración de GPU. VSync no estaba disponible en esa configuración.

| Ejecución | Tamaño | Resultado |
|---|---:|---|
| Estuario y HUD al inicio, sombras activadas | 1280 × 720 | 3 FPS observados y 173 llamadas de dibujo |
| Cuaderno sobre el estuario, sombras activadas | 1280 × 720 | 4 FPS observados y 191 llamadas de dibujo |
| Estuario y HUD con gráficos ligeros | 960 × 540 | 24 FPS observados y 67 llamadas de dibujo |
| PCK de Godot 4.6, incluido el aviso KayKit | 96 676 bytes | 22 entradas verificadas por inventario REA |
| Arranque del PCK headless desde un directorio externo durante seis fotogramas | 116 360 KiB de RSS máximo | 0,608 s por reloj de pared y salida 0 |

Las tasas de fotogramas son lecturas puntuales de `Engine.get_frames_per_second()` durante la captura y comparan dos resoluciones. El modo de gráficos ligeros desactiva sombras y es el ajuste inicial en Android. La gráfica usa una escena 3D, materiales compartidos y agrupaciones por material. Los sonidos son muestras mono comprimidas internamente. Se limita el número de cápsulas activas a 18. El host abre el motor solo al lanzar un juego y lo ejecuta en su proceso separado.

Capturas del framebuffer `mochi-heist-estuary.png`, `mochi-heist-journal.png` y `mochi-heist-light.png`, incluidas como evidencia. El test headless ejecutó 53 comprobaciones de modelo, persistencia y escena real con salida 0; la traza de una prueba con audio simulado registró un aviso de liberación de un recurso durante la salida. Las capturas usaron audio simulado. Auditoría UI del lanzador Kotlin antes y después: un archivo, 0 hallazgos del detector en ambas corridas. El HUD de Godot se revisó en las capturas.

REA 6.10.1 inspeccionó el PCK local por CLI y MCP. La huella SHA-256 del archivo inspeccionado es `9f5e4c0170d38d7a6bbb3f519faec9aa0204309a4c7027d4192905faa3c88678`. El inventario observa entradas e integridad del contenedor. Las pruebas de Godot aportan la evidencia de comportamiento.

La compilación Kotlin del host con `-PkianiArcade3d=true` pasó. En la suite Android pasaron 307 de 308 pruebas. `ExperimentalTutorRoutingTest.minorNeverInvokesExperimentalGeneration` falló con una aserción en las rutas del tutor. Los registros `gradle.log` y `android-tests.json` recogen ese resultado.

Pendientes de aceptación en teléfono: inicio desde Kiani, botón Atrás, giro de orientación, salida y reanudación, multitoque, audio, TalkBack, RAM máxima, estabilidad térmica y fotogramas en un equipo de gama baja. El FPS de llvmpipe solo describe este entorno.
