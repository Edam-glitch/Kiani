# Paso 3 — Test de perfil educativo
## Estado: iniciado, auditoría técnica y primera regresión
Autorización expresa del propietario. Base certificada de paso 2: 6112e35941e511637fadd3c8ef8d60f973466b2d. Mantener COMENZAR → apodo y nivel → diagnóstico → interfaz clásica; conservar identidad, datos, accesibilidad, recuperación, Mochi, Koins y cinco juegos. No crear APK, gastos, fusiones ni despliegues por esta intervención.

## Inventario comprobado en código
- LocalDiagnosticQuestions: 24 preguntas en 12 posiciones (dos variantes por posición). Tres posiciones de preferencias y nueve de retos objetivos; la ruta local normal termina tras 11 respuestas (3 preferencias y 8 retos). Elección de variante por nivel/contexto y diversidad de preferencias; no es todavía un test de dificultad adaptativa validado por grado ni cubre las quince metodologías.
- DynamicDiagnosticController: ramas de parada 4–12 para evidencias de otros proveedores y regla local de cobertura. Su confianza es un índice heurístico, no probabilidad estadística ni diagnóstico psicológico. El total estimado inicial y la ruta local difieren.
- LocalLearningRecommendation: preferencias separadas de aciertos; ocho enfoques de presentación, no equivalentes a las quince estrategias pedagógicas de la visión. Las preferencias orientan participación, no determinan capacidad ni prueban causalidad. Los resultados deben ser provisionales, revisables por materia.
- LocalMentiViewModel: Room guarda checkpoint antes de avanzar; al completar, guarda análisis y limpia checkpoint. El reintento llamaba a next sin comprobar autenticidad, a diferencia de apertura/repetición. Primera corrección: validar secuencia consecutiva, máximo y pertenencia al banco en next para todas las rutas, sin borrar respuestas. Prueba de secuencias válidas, faltantes, duplicadas, alteradas y desordenadas.
- Banco externo MPAK 2.0 de 96 actividades: laboratorio y lector existen; la documentación registra integración oficial pendiente, no se presume que esté empaquetado o que la ruta actual lo utilice. Revisar disponibilidad y licencia, no sustituir automáticamente el banco existente.

## Puertas de calidad del paso 3
1. Auditar banco, claves correctas, sesgos, niveles educativos y cobertura real de formatos; separar preferencias, comprensión y conocimientos previos.
2. Diseñar selección adaptativa reproducible y límites de carga, sin inferir estilos fijos ni usar velocidad como calificación. Preservar checkpoints existentes y permitir repetir sin perder perfil previo.
3. Verificar recomendaciones provisionales, explicación entendible, ausencia de etiquetas de inteligencia o porcentajes de certeza engañosos, accesibilidad e interfaz aprobada.
4. Pruebas reales unitarias, Room y Compose: inicio, interrupción, recuperación, reintento, duplicados, resultado, repetición, identidad y no modificación de saldos. Validar casos sintéticos por nivel. Auditoría física solo cuando autorizada.
5. Registrar evidencia y limitaciones antes de certificar. No activar IA remota ni concluir eficacia psicométrica sin estudios reales.

## Paso 4 reservado — idea del propietario
Investigar KALE + OpenMAIC completo (C) frente a KALE + componentes seleccionados (D), comparando con KALE solo y sustitución como controles. OpenMAIC v1.6.1, paquetes generation, dsl, renderer, geometry y editor; candidato Qwen3-4B-Instruct-2507 con llama.cpp. No se ha demostrado inferencia conjunta. Comparar con mismas lecciones sintéticas, precisión, adecuación por nivel y español colombiano, tokens de entrada/salida y reintentos, RAM, latencia, concurrencia, privacidad de menores, licencias de dependencias/recursos y coste operativo real. Sin gastos ni despliegues; no adoptar ni combinar antes de pruebas y decisión explícita. No ejecutar paso 4 durante paso 3.
