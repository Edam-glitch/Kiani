# Kiani — Documento rector del proyecto

Aprobación de la visión: propietario, 3 de diciembre de 2026. Documento de referencia para ChatGPT, Codex, DeepSeek y demás colaboradores.

## Propósito
Kiani es una plataforma educativa personalizada para estudiantes independientes, colegios y universidades. Busca despertar la curiosidad, facilitar la comprensión y equilibrar estudio, descanso y entretenimiento.

## Ciclo obligatorio
1. Inicio de sesión con Google y entrada automática a la única interfaz principal clásica una vez autorizado el tratamiento de identidad aplicable. La creación del perfil sincronizado y la selección del nivel se ofrecen desde esa interfaz con los permisos de tratamiento que correspondan.
2. Test de perfil educativo: preferencias, capacidades y necesidades; no diagnóstico psicológico ni clasificación fija.
3. Adaptación de la interfaz clásica al perfil, con accesibilidad y elección de modalidades de estudio. Las cuentas con el registro y el test completos recuperan directamente su espacio.
4. Selección de un tema o recomendación de una clase.
5. KALE genera una clase estructurada, adecuada al nivel y metodología.
6. Mochi Profesor imparte la clase con recursos pertinentes.
7. Mochi Evaluador comprueba comprensión y adapta las siguientes actividades.
8. Koins y recompensas por aprendizaje verificado.
9. Descanso voluntario, mascota Mochi y videojuegos.
10. Regreso al aprendizaje, sin mecanismos compulsivos ni penalización por descansar.

## Registro automático obligatorio

- Los usuarios elegibles deben poder completar el registro y recuperar su perfil sin aprobaciones manuales por cuenta ni operaciones del administrador en Firebase. El recorrido de registro no incluye colas de revisión individual. Los datos ficticios de los emuladores se reservan para pruebas.
- Los permisos se asignan por función. El acceso básico al inicio clásico depende de la identidad Google y del tratamiento legítimo de esa identidad. El perfil y el progreso sincronizados, las recompensas y el tutor remoto tienen controles propios. Se solicita evidencia de edad o consentimiento donde corresponda. Para menores se protege su interés superior y se exige la autorización aplicable de su representante, con derecho del menor a ser escuchado.
- La aplicación tiene un solo recorrido de entrada. El estado de sincronización se muestra donde corresponde y no impide usar las funciones cuyo permiso ya está establecido. El perfil local independiente y la entrada alternativa a la biblioteca quedan retirados por decisión del propietario. Las cachés técnicas y los recursos educativos siguen disponibles dentro de la interfaz clásica.
- Kiani debe admitir estudiantes independientes. No se impone una institución educativa ni un proveedor de verificación externo sin cobertura, privacidad y gratuidad comprobadas. Una declaración de edad o una afirmación de la APK dejan sin acreditar los requisitos que necesitan una prueba confiable. [Arquitectura y evidencias de registro](registro-permisos-por-funcion.md)
- Los datos secundarios de Mochi, inventario, evaluaciones y temas se cargan dentro de la interfaz. La biblioteca y el banco pedagógico se abren desde la aplicación principal. La edición externa del banco se empaqueta en la APK cuando está disponible su fuente revisada. La interfaz del estudiante carece de un importador de archivos ZIP.

## KALE
Kiani Adaptive Learning Engine es una arquitectura propia por implementar, no un producto externo validado. Genera cuestionarios, clases, actividades, guiones para manga y audio, y evaluaciones estructuradas. No ofrece conversaciones abiertas. Validar exactitud, seguridad para menores, privacidad, coste cero autorizado y condiciones del proveedor antes de integrarlo. Reutilizar clases verificadas; no enviar datos personales innecesarios. Conservar alternativas educativas sin IA y verificadores objetivos.

## Quince enfoques iniciales
Experiencial, visual, lectura y escritura, auditivo, narrativo/manga, gamificación, basado en problemas, basado en proyectos, socrático, descubrimiento, microaprendizaje, colaborativo, práctica de recuperación, repetición espaciada y aprendizaje por dominio. Combinar según contenido y rendimiento; no afirmar que estilos fijos predicen eficacia.

## Conocimientos para la vida y ciudadanía
Finanzas, economía, empleo, hojas de vida, derechos laborales, trámites, derecho de petición, tutela, instituciones colombianas, salud, primeros auxilios, seguridad digital, convivencia, pensamiento crítico y medioambiente.
Valores: bien común, dignidad, solidaridad, justicia social, igualdad de oportunidades y respeto a la libertad de conciencia. Estudiar izquierda y derecha, capitalismo, marxismo (plusvalía y explotación como conceptos de su teoría), socialismo, comunismo, movimientos obreros y feministas, jornada de ocho horas, maternidad y derechos de las mujeres. Presentar aportaciones, críticas, diversidad interna, hechos históricos y fuentes contrastadas sin caricaturas ni adoctrinamiento partidista. Distinguir teoría de experiencias históricas. Incluir tradiciones éticas y religiosas, entre ellas las enseñanzas de solidaridad de Jesucristo, respetando pluralismo y libertad religiosa.

## Alcance y conservación
Conservar interfaz clásica aprobada, mascota, Koins, cinco videojuegos, audio narrativo, manga y avances educativos comprobados. El propietario autoriza retirar chatbot, conversaciones abiertas y modelos locales descartados; auditar dependencias y probar regresiones antes de retirar. Consultar otras eliminaciones. No autorizar gastos, despliegues públicos ni fusiones sin permiso.

## Plan maestro y puertas de calidad
1. Auditoría y limpieza.
2. Registro.
3. Test de perfil educativo.
4. KALE.
5. Quince metodologías.
6. Interfaz adaptativa.
7. Mochi Profesor.
8. Mochi Evaluador.
9. Motores multimedia.
10. Conocimientos para la vida.
11. Mochi, cinco videojuegos, recompensas y descanso.
12. Integración, APK y validación Android.
Cada etapa requiere evidencia reproducible, pruebas reales y registro de pendientes. No declarar concluida una etapa por una propuesta o compilación parcial. Coordinar ramas aisladas, preservar trabajo ajeno y comprobar seguridad de menores. Este documento no certifica funcionalidades existentes ni activa agentes.

## Seguimiento obligatorio
Cada informe al propietario debe terminar con el estado del plan maestro, paso y fase actuales, número de pasos certificados y restantes, prioridad inmediata y acción «Continuar con paso X». No avanzar sin evidencias de las puertas de calidad.


## Continuidad del paso 2 — 2026-12-06
El propietario establece un único chat principal. Requisitos: autorización aplicable antes del intercambio de credenciales Google; protección de menores y representación cuando corresponda; registro automático sin aprobaciones administrativas individuales; interfaz clásica única sin exigir perfil educativo completo para acceso básico; revocación efectiva de permisos. No perfil local independiente, gastos, fusiones, despliegues, publicación de reglas Firebase, cambios de secretos ni nuevas APK mientras P0 siga abierto.
Evidencia: ejecución https://github.com/Edam-glitch/Kiani/actions/runs/47611968123, commit 18e86f548daf2931d1aa272f2c6422e4c17bc0ca: compilación exitosa, 140 pruebas JVM/Robolectric, 41 suites, cero fallos, errores u omisiones. No prueba OAuth real, consentimiento previo ni revocación remota. Paso 1 certificado; paso 2 abierto; 11 pasos restantes. No repetir pruebas sin cambio relevante; notificar novedades verificadas.


## Corrección del paso 2 — acceso propio de Kiani
La instrucción más reciente del propietario sustituye el requisito anterior de Google obligatorio y la prohibición de identidad local independiente. COMENZAR crea o recupera una identidad propia en Room sin exigir correo, edad, género, apodo ni nivel antes de entrar. El apodo inicial genérico y nivel autodidacta son editables en Perfil; no son evidencia de edad ni diagnóstico. El acceso clásico no depende de completar el test. Se conserva el test existente como opción, sin avanzar al paso 3. El acceso histórico de Google es voluntario y separado, conserva sus comprobaciones de consentimiento, autorización y revocación. Nunca se mezclan automáticamente cuentas ni saldos. La recuperación cifrada requiere código y autorización aplicable; si la nube no está configurada se informa sin simular acceso. Sin gastos, APK, fusiones ni despliegues.


## Rectificación del recorrido aprobado del paso 2
La instrucción posterior del propietario restaura COMENZAR → apodo y nivel educativo → diagnóstico existente → interfaz clásica. Sustituye exclusivamente el acceso sin formulario y diagnóstico opcional de la sección precedente. Una cuenta Room ya registrada no repite el formulario: si falta diagnóstico continúa desde el checkpoint; si está completo entra al shell clásico. No se crea una identidad por omisión ni se repiten registros por recuperar un perfil previo. Se mantienen identidad propia, alias seguro, recuperación cifrada, consentimiento aplicable y consulta histórica voluntaria. El motor diagnóstico se conserva sin cambios; la comprobación de su navegación no constituye avance ni certificación del paso 3.


## Aceptación física R3 y último ajuste de paso 2
El propietario aprueba el funcionamiento de la R3 y pide concluir paso 2 tras colocar Copia de seguridad como opción grande al inicio de Perfil y ajustes, con texto breve y llave única. Mantener autorización, privacidad, progreso local, recuperación compatible y rechazo de conflictos; no modificar el test educativo. El cierre queda condicionado al resultado de la regresión del último ajuste; no avanzar al paso 3 sin instrucción posterior. No generar otra APK, gastos, fusiones ni despliegues por esta instrucción.


## Certificación definitiva del paso 2 — Registro
Estado vigente: **CERTIFICADO**, por aprobación expresa del propietario de la auditoría física de R3 y éxito de la regresión del ajuste final de presentación. Plan maestro: pasos 1 y 2 certificados, 2/12; 10 restantes. Paso 3 (Test de perfil educativo) no iniciado y requiere instrucción posterior.

Evidencias:
- R3: código `cc3b7c97500502c1e067616feddc31e64b795fcd`, [CI 48224494095](https://github.com/Edam-glitch/Kiani/actions/runs/48224494095), 162/162 Android y 33/33 Firestore. [QA 48225401269](https://github.com/Edam-glitch/Kiani/actions/runs/48225401269), firma v2, integridad, instalación y ejecución en Android 15 (API 35), COMENZAR, entrada de llave única y diagnóstico inicial sin Volver a bienvenida. APK de QA aislada. El propietario comunicó que R3 funciona perfectamente y autorizó el cierre después de mejorar la visibilidad de Copia de seguridad.
- Ajuste final: código `0e986a2f0fcbea457b75d1bf5d898659a1bee90c`, [CI 48227553133](https://github.com/Edam-glitch/Kiani/actions/runs/48227553133), jobs 148042955139 y 148042955455 ambos success; 45 suites, 162/162 JVM/Robolectric, 33/33 Firestore emulado, 195 pruebas aprobadas, 0 fallos, errores de prueba u omisiones. Se registró una NullPointerException no bloqueante en el hilo AWT-EventQueue-0 de KSP, sin fallo de compilación ni de pruebas; no se modifica código por esta incidencia. El acceso grande Copia de seguridad al comienzo de Perfil y ajustes y el panel breve se verifican mediante regresión Compose; no se ha instalado esta revisión posterior a R3 en un teléfono.
- Alcance certificado: registro local independiente, recorrido COMENZAR → apodo/nivel → diagnóstico existente → interfaz clásica, reanudación de identidad y progreso, recuperación local por llave única con consentimiento y sin sobrescribir cuentas/progreso divergente, preservación de archivos de respaldo anteriores y acceso histórico separado. No se altera el algoritmo de diagnóstico ni la autoridad de saldos o credenciales remotas.
- Límites: la aprobación física global corresponde a la R3 instalada, no acredita individualmente casos históricos sin evidencia ni recuperación remota, OAuth real, migración de cuentas históricas o la presentación posterior en dispositivo físico. La llave autocontenida requiere guardarse en privado fuera del teléfono y renovarse al avanzar; no es una contraseña corta ni sincronización automática. Estos límites quedan registrados sin simular resultados.
- Esta certificación es documental; no se cambia código ni pruebas después de la ejecución aprobada. Sin gastos, APK nuevas, fusiones, despliegues ni inicio del paso 3. Se preservan los avances previos.


## Inicio del paso 3 y reserva de investigación para el paso 4
El propietario autoriza iniciar el test de perfil educativo. Pasos 1 y 2 certificados; paso 3 abierto. Ver [auditoría y puertas del paso 3](auditoria-paso-3-test-educativo.md). La investigación OpenMAIC se reserva para paso 4: comparar especialmente C (KALE y OpenMAIC completo) y D (KALE y componentes selectivos), con A/B como controles, mismo Qwen3 y mediciones reales de calidad, tokens, recursos, seguridad y coste. No hay decisión de integración ni sustitución; no iniciar paso 4 todavía. No se modifica la arquitectura del registro certificado ni se autorizan gastos, APK, fusiones o despliegues.

## Paso 2.5 — Respaldo del perfil local en Android

El registro certificado por apodo y nivel educativo, Room y la entrada automática al perfil existente son el recorrido principal. Kiani restaura en una instalación vacía la copia compatible que Android entregue, con copia en la nube cifrada donde el dispositivo la permita. También ofrece recuperación manual por llave o archivo cifrado y registro nuevo cuando no haya una copia recuperable. El respaldo protege los datos educativos, las preferencias y los avances locales de Mochi, la tienda, el inventario, los Koins, las recompensas y los juegos. Quedan excluidos credenciales, secretos, recursos multimedia originales y modelos de IA. Se suspende Cloudflare y Turso, conservando el trabajo previo como referencia. El alcance de este paso termina en la recuperación de una copia y no incluye sincronización simultánea entre dispositivos. [Contrato de respaldo](paso-2-5/respaldo-android.md)
