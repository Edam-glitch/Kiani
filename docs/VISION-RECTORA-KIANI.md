# Kiani — Documento rector del proyecto

Aprobación de la visión: propietario, 3 de diciembre de 2026. Documento de referencia para ChatGPT, Codex, DeepSeek y demás colaboradores.

## Propósito
Kiani es una plataforma educativa personalizada para colegios y universidades, no un chatbot. Busca despertar la curiosidad, facilitar la comprensión y equilibrar estudio, descanso y entretenimiento.

## Ciclo obligatorio
1. Registro automático con Google y perfil educativo local desde el primer acceso. El estudiante puede elegir su nivel académico y guardar sus resultados y repasos sin depender de una institución. La sincronización requiere la verificación de elegibilidad correspondiente.
2. Test de perfil educativo: preferencias, capacidades y necesidades; no diagnóstico psicológico ni clasificación fija.
3. Adaptación de la interfaz clásica al perfil, con accesibilidad y posibilidad de elegir otras modalidades.
4. Selección de un tema o recomendación de una clase.
5. KALE genera una clase estructurada, adecuada al nivel y metodología.
6. Mochi Profesor imparte la clase con recursos pertinentes.
7. Mochi Evaluador comprueba comprensión y adapta las siguientes actividades.
8. Koins y recompensas por aprendizaje verificado.
9. Descanso voluntario, mascota Mochi y videojuegos.
10. Regreso al aprendizaje, sin mecanismos compulsivos ni penalización por descansar.

## Registro automático obligatorio

- Los usuarios elegibles deben poder completar el registro y recuperar su perfil sin aprobaciones manuales por cuenta ni operaciones del administrador en Firebase. El recorrido de registro no incluye colas de revisión individual. Los datos ficticios de los emuladores se reservan para pruebas.
- La identidad de Google acredita la cuenta. La verificación de edad y el consentimiento aplicable de menores requieren evidencia confiable e independiente, vinculada a la misma cuenta. Una edad declarada, el acceso a una cuenta Google o una afirmación emitida por la propia APK no habilitan el perfil sincronizado.
- Si falta evidencia o el método de verificación no está disponible, el perfil local arranca en Aprendizaje independiente y funciona con el nivel elegido, el resultado de las prácticas y un calendario de repasos. Los logros locales se obtienen por evidencia de práctica. Las evaluaciones oficiales y los Koins requieren las comprobaciones del servidor. El perfil local no requiere apodo, edad, género ni afiliación.
- Las pruebas firmadas de edad y consentimiento pueden venir de distintos tipos de emisor según la cobertura comprobada. La integración debe vincularlas con la cuenta Google, aplicar caducidad y revocación y pedir la menor información posible. La integración previa con un centro educativo es opcional. Kiani no debe hacer de una institución un requisito para aprender o crear un perfil local. Antes de activar una fuente real, verificar cobertura, privacidad y coste en QA. [Contrato de integración](registro-autorizacion-qa.md)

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
