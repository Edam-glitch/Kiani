package com.example.data.ai

/** A second, independently worded question for every existing practice concept. */
internal object KnowledgeVariants {
    private fun v(id: String, prompt: String, options: String, right: Int, feedback: String) =
        KnowledgePractice.Exercise(id, prompt, options.split("|"), right, feedback)
    val applied = listOf(
        v("math-place","En 748, si el 7 cambia a 9, ¿cuánto aumenta el número?","2|20|200",2,"Cambia dos centenas, es decir 200."),
        v("math-area","Un jardín rectangular mide 6 m por 2 m. ¿Cuánta superficie cubre?","12 m²|16 m²|8 m²",0,"Multiplica base por altura."),
        v("math-equation","Tres cuadernos iguales más 2.000 pesos cuestan 11.000. ¿Precio de cada cuaderno?","2.000|3.000|4.000",1,"Resta 2.000 y divide entre tres."),
        v("math-derivative","Si f(x) = 3x², ¿cuál es su pendiente en x = 2?","6|12|24",1,"f'(x)=6x; al sustituir 2 resulta 12."),
        v("uni-integral","Integral de 3x² entre 1 y 2:","7|8|3",0,"Evalúa x³: 8 menos 1."),
        v("science-cell","Una bacteria carece de núcleo membranoso. ¿Cómo se clasifica?","Eucariota animal|Procariota|Virus necesariamente",1,"Las bacterias son procariotas."),
        v("science-force","La fuerza neta sobre 4 kg es 12 N. ¿Aceleración?","48 m/s²|8 m/s²|3 m/s²",2,"Divide fuerza entre masa."),
        v("career-medicine","Al aumentar la temperatura, el cuerpo suda. ¿Qué función ilustra?","Regulación interna|Pérdida total de control|Producción ilimitada de calor",0,"La sudoración contribuye a disipar calor."),
        v("career-nursing","Dos pacientes tienen nombres parecidos. ¿Qué principio reduce errores?","Elegir por apariencia|Identificación según protocolo|Suponer por cama",1,"Se requiere identificación conforme al protocolo."),
        v("career-industrial","Una línea procesa 12, 7 y 9 piezas por hora en tres etapas. ¿Capacidad máxima sostenida?","28|9|7",2,"La etapa de menor capacidad limita el flujo."),
        v("career-electrical","En un circuito teórico, I=2 A y R=5 ohmios. ¿Voltaje?","10 V|2,5 V|7 V",0,"V=I×R."),
        v("uni-complexity","Dos bucles completos recorren los n elementos uno dentro del otro. ¿Orden habitual?","O(n)|O(n²)|O(1)",1,"Se realizan n por n iteraciones."),
        v("career-admin","Una cooperativa quiere reducir retrasos. ¿Qué indicador es pertinente?","Color del uniforme|Número de letras del nombre|Porcentaje de entregas a tiempo",2,"Mide un resultado asociado al objetivo."),
        v("life-budget","Ingresos de 950.000 y gastos de 700.000. Reserva 100.000. ¿Saldo libre?","150.000|250.000|350.000",0,"Resta gastos y reserva."),
        v("life-business","Costos fijos 90.000; precio 8.000 y costo variable 5.000. ¿Unidades de equilibrio?","20|30|45",1,"Margen 3.000; divide 90.000 por 3.000."),
        v("uni-accounting","Activos 200, patrimonio 80. ¿Pasivos?","280|80|120",2,"Pasivo = activo menos patrimonio."),
        v("life-phishing","Un supuesto banco exige actuar en cinco minutos. ¿Cómo compruebas el mensaje?","Abre tu app bancaria por separado|Usa el enlace urgente|Envía un código de acceso",0,"Verifica mediante un canal independiente."),
        v("career-architecture","Una biblioteca quiere ser accesible. ¿Qué alternativa considera distintas necesidades?","Solo escaleras|Entrada sin barreras y señalización legible|Retirar señales",1,"Reduce obstáculos físicos y de orientación."),
        v("civic-equality","Dos estudiantes tienen igual derecho a asistir, pero uno enfrenta una barrera física. ¿Qué ayuda a hacerlo efectivo?","Ignorar la barrera|Negar acceso a ambos|Proporcionar acceso adecuado",2,"Igualdad material implica considerar obstáculos reales."),
        v("civic-policy","Dos programas reducen tiempos de viaje, pero uno excluye zonas rurales. ¿Qué falta comparar?","Distribución de beneficios, costos y alternativas|Solo los lemas|Preferencias de partido",0,"El impacto distributivo importa junto con la eficacia."),
        v("civic-budget","Dos proyectos de agua tienen costos distintos. ¿Qué datos permiten una decisión fundamentada?","Solo el nombre|Cobertura, costo, necesidad y sostenibilidad|Solo opiniones sin evidencia",1,"Compara beneficios, recursos y resultados esperados."),
        v("civic-pluralism","Un compañero discrepa de tu propuesta de transporte. ¿Qué respuesta es deliberativa?","Impedirle hablar|Etiquetarlo por sus ideas|Pedir razones y contrastar datos",2,"Se evalúan argumentos sin castigar diferencias."),
        v("career-education","Una clase falla en un ejercicio de fracciones. ¿Qué respuesta es formativa?","Cambiar el apoyo y comprobar de nuevo|Etiquetar a la clase|Ignorar los errores",0,"La evidencia permite ajustar la enseñanza."),
        v("english-simple","Elige: My brother ___ breakfast at seven.","eat|eats|eating",1,"Con tercera persona singular se usa eats."),
        v("language-argument","Una propuesta afirma que ahorrar agua es útil. ¿Qué la fortalece?","Un ataque personal|Una frase repetida|Datos pertinentes sobre consumo",2,"Una evidencia relevante apoya la tesis.")
    ).associateBy { it.conceptId }

    val transfer = listOf(
        v("math-equation","Dos paquetes iguales y un envío de 5.000 cuestan 23.000. ¿Cuánto vale un paquete?","9.000|14.000|11.500",0,"El modelo es 2x+5.000=23.000."),
        v("math-derivative","Si s(t)=2t²+t, ¿qué tasa instantánea tiene en t=3?","12|13|7",1,"s'(t)=4t+1."),
        v("life-business","Costos fijos 120.000, precio 10.000, costo variable 6.000. ¿Qué ventas cubren costos y dejan 40.000?","30|40|16",1,"Divide 160.000 por el margen unitario de 4.000."),
        v("uni-integral","Si una tasa es 4t por hora, ¿qué acumulación produce de t=1 a t=3?","16|12|8",0,"La antiderivada es 2t²: 18 menos 2.")
    ).associateBy { it.conceptId }
}
