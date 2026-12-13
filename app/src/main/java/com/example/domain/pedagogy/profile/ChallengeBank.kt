package com.example.domain.pedagogy.profile

import com.example.domain.pedagogy.profile.Skill.*

internal data class Challenge(
    val skill: Skill,
    val difficulty: Int,
    val concept: String,
    val form: Int,
    val prompt: Prompt,
    val key: Int,
    val explanation: String
)

/** Original contexts, grouped by difficulty from introductory to advanced.
 * The key is authored as text. Position is assigned separately before display.
 */
internal object ChallengeBank {
    private data class Item(
        val position: Int, val text: String, val answer: String, val alternatives: List<String>, val why: String
    )

    private fun item(position: Int, text: String, answer: String, b: String, c: String, d: String, why: String) =
        Item(position, text, answer, listOf(b, c, d), why)

    private class Rung(val concept: String, vararg val forms: Item)

    // Within a rung the three forms share a task objective, not calibrated difficulty.
    private val items = mapOf(
        READING to listOf(
            Rung("hechos del relato",
                item(3, "Lina tapó el canasto porque empezó a llover. ¿Qué pasó primero?",
                    "Empezó a llover", "Lina tapó el canasto", "Salió el sol", "Se rompió el canasto",
                    "La lluvia hizo que Lina cubriera el canasto."),
                item(0, "El balón quedó en el techo. Para bajarlo, Nico llamó a una persona adulta. ¿Por qué pidió ayuda?",
                    "El balón estaba en el techo", "Perdió un zapato", "Terminó la clase", "Quería comprar un balón",
                    "Nico necesitaba recuperar el balón."),
                item(1, "Al oír el timbre, Luz salió al recreo. ¿Qué oyó antes de salir?",
                    "El timbre", "Un tambor", "Un pájaro", "Una moto", "El timbre fue la señal para salir.")
            ),
            Rung("sentido de un aviso",
                item(1, "El club lee los lunes. Solo esta semana leerá el jueves porque están pintando el salón. ¿Cuándo se reunirá la próxima semana?",
                    "El lunes", "El jueves", "El viernes", "El domingo",
                    "El cambio al jueves solo aplica esta semana."),
                item(2, "El aviso dice «Cerramos el sábado por inventario. El domingo volvemos al horario habitual». ¿Qué se puede afirmar?",
                    "El cierre del sábado es temporal", "Cierran todos los sábados", "El domingo hacen inventario", "Cambian de sede",
                    "El domingo se retoma el horario de siempre."),
                item(3, "La cancha está cerrada hoy por obras. Mañana vuelve a abrir. ¿Por qué no se puede usar hoy?",
                    "Hay obras", "Está lloviendo", "Hay un partido", "Es de noche", "El aviso menciona obras en la cancha.")
            ),
            Rung("hechos e hipótesis",
                item(3, "En la huerta, las hojas estaban caídas. Tras regar, se levantaron. Eva anotó que tal vez faltaba agua. ¿Cuál es la hipótesis?",
                    "Quizás faltaba agua", "Eva escribió una nota", "Las hojas se levantaron", "Se regó la huerta",
                    "La posible falta de agua es la explicación propuesta, aún por comprobar."),
                item(2, "El mural recibió muchas visitas. El comité cree que influyeron sus colores, pero no preguntó a nadie. ¿Qué falta comprobar?",
                    "La influencia de los colores", "La existencia del mural", "Que hubo visitas", "Que el comité tiene una idea",
                    "Se observaron visitas, pero se desconoce por qué fueron."),
                item(0, "Aumentó la asistencia al cine del barrio. Dani piensa que fue por el nuevo horario. ¿Qué es una interpretación?",
                    "El horario atrajo más público", "Hay un cine", "Cambió el horario", "Asistieron más personas",
                    "El aumento es un dato. Dani propone una posible causa.")
            ),
            Rung("condiciones de una afirmación",
                item(3, "«Abrir la biblioteca de noche sería útil, siempre que se garantice el regreso seguro». ¿Qué postura expresa la frase?",
                    "Apoyo con una condición", "Rechazo absoluto", "Aprobación sin condiciones", "Confirmación del nuevo horario",
                    "La expresión «siempre que» señala una condición."),
                item(2, "«Aunque el piloto costó más, evitó desperdicios. Conviene repetirlo si baja el costo». ¿Qué propone el texto?",
                    "Repetirlo si cuesta menos", "Suspenderlo para siempre", "Repetirlo a cualquier costo", "Ignorar los desperdicios",
                    "La recomendación depende de reducir el costo."),
                item(0, "«Recomiendo la ruta corta salvo cuando el río crece». ¿Cuándo deja de aplicar la recomendación?",
                    "Cuando crece el río", "Siempre que amanece", "Cuando baja el río", "Todos los días",
                    "La palabra «salvo» introduce la excepción.")
            ),
            Rung("alcance de una conclusión",
                item(1, "Una reseña dice «Ningún informe consultado documenta daños». ¿Qué conclusión respeta el alcance de la revisión?",
                    "Esos informes no registran daños", "Se descartó todo daño", "No existen otros informes", "Se probaron todas las condiciones",
                    "El alcance se limita a los documentos revisados."),
                item(0, "«Los resultados son compatibles con la explicación A, aunque también con B». ¿Qué se puede concluir?",
                    "Estos resultados no distinguen A de B", "A es la única explicación", "B fue refutada", "A y B son igual de probables",
                    "Compatibilidad con ambas explicaciones no establece probabilidades."),
                item(2, "«En esta muestra no se detectaron diferencias». ¿Qué afirmación conserva la cautela del texto?",
                    "Aquí no se observaron diferencias", "Se probó igualdad universal", "Se descartó cualquier efecto", "La muestra es representativa",
                    "El informe limita su conclusión a lo observado en la muestra.")
            )
        ),
        MATH to listOf(
            Rung("sumas y restas",
                item(3, "En la tienda hay 8 arepas. Se venden 3. ¿Cuántas quedan?",
                    "5", "3", "6", "11", "Al quitar 3 de 8 quedan 5."),
                item(1, "En el recreo se prestaron 4 balones y luego 3 más. ¿Cuántos se prestaron en total?",
                    "7", "1", "8", "12", "Sumamos los dos grupos, 4 más 3."),
                item(2, "En el parque vuelan 9 cometas y bajan 2. ¿Cuántas quedan en el aire?",
                    "7", "11", "6", "8", "Nueve menos dos da siete.")
            ),
            Rung("grupos iguales",
                item(2, "Para la feria hay 6 bolsas con 4 mandarinas cada una. ¿Cuántas mandarinas hay?",
                    "24", "10", "20", "28", "Seis grupos de cuatro suman 24."),
                item(0, "Se reparten 35 semillas en 5 materas por igual. ¿Cuántas van en cada una?",
                    "7", "5", "6", "8", "Cinco grupos de siete completan 35."),
                item(1, "Para el bazar hay 7 mesas con 3 vasos en cada una. ¿Cuántos vasos hay?",
                    "21", "10", "18", "24", "Siete veces tres son 21.")
            ),
            Rung("fracciones de una cantidad",
                item(3, "Un cuaderno cuesta 8.000 pesos. Le descuentan la cuarta parte. ¿Cuánto pagas?",
                    "6.000 pesos", "2.000 pesos", "4.000 pesos", "7.000 pesos",
                    "La cuarta parte son 2.000 pesos. Se restan del precio."),
                item(2, "Se usa un tercio de una cinta de 90 centímetros. ¿Cuántos centímetros quedan?",
                    "60", "30", "45", "75", "Se usan 30 centímetros y quedan dos tercios."),
                item(1, "De un rollo de 80 metros se usa la cuarta parte. ¿Cuántos metros quedan?",
                    "60", "20", "40", "70", "Se usan 20 metros y quedan 60.")
            ),
            Rung("porcentajes sucesivos",
                item(0, "Una bicicleta de 500.000 pesos baja un 20 % y luego sube un 20 % sobre el nuevo precio. ¿En cuánto queda?",
                    "480.000 pesos", "500.000 pesos", "460.000 pesos", "520.000 pesos",
                    "El precio baja a 400.000 y luego sube 80.000 pesos."),
                item(1, "Un tanque con 200 litros pierde el 10 % de su contenido cada hora. Sin entradas, ¿cuántos litros quedan tras dos horas?",
                    "162", "160", "180", "198", "Quedan 180 litros y luego se pierden otros 18."),
                item(2, "Una caja tiene 400 hojas. Se usa el 25 % y luego el 10 % de las que quedan. ¿Cuántas quedan al final?",
                    "270", "260", "300", "290", "Primero quedan 300 y después se usan otras 30.")
            ),
            Rung("promedio ponderado",
                item(2, "En un taller, 12 piezas promedian 5 gramos y otras 8 promedian 10. ¿Cuál es el promedio en gramos de las 20 piezas?",
                    "7", "7,5", "8", "6", "El peso total es 60 más 80 gramos. Se divide entre 20."),
                item(1, "Un grupo de 30 personas viaja en promedio 20 minutos y otro de 10 personas viaja 40 minutos en promedio. ¿Cuál es la media conjunta en minutos?",
                    "25", "30", "35", "20", "Los 1.000 minutos acumulados se dividen entre 40 personas."),
                item(0, "Tres parcelas producen en promedio 12 kilos cada una y otras dos promedian 7 cada una. ¿Cuál es la media en kilos de las cinco?",
                    "10", "9,5", "11", "8", "En total producen 36 más 14 kilos. Al dividir entre cinco se obtiene 10.")
            )
        ),
        LOGIC to listOf(
            Rung("descarte",
                item(3, "La llave está en la caja o en la bolsa. La caja está vacía. ¿Dónde está la llave?",
                    "En la bolsa", "En la caja", "En la mesa", "En el piso", "Se descartó la caja y solo queda la bolsa."),
                item(0, "Solo hay dos rutas, río o bosque. La del río está cerrada y la otra está abierta. ¿Cuál puedes tomar?",
                    "Bosque", "Río", "Ambas", "Ninguna", "La ruta del bosque está abierta."),
                item(2, "El lápiz está en el bolso o en el cajón. No está en el bolso. ¿Dónde está?",
                    "En el cajón", "En el bolso", "En el patio", "En la silla", "Solo queda la opción del cajón.")
            ),
            Rung("orden entre tres elementos",
                item(3, "Sara llegó antes que Juan. Juan llegó antes que Luis. ¿Quién llegó de último entre los tres?",
                    "Luis", "Sara", "Juan", "Llegaron juntos", "El orden es Sara, Juan y Luis."),
                item(1, "El árbol es más alto que el muro. El muro es más alto que la banca. ¿Qué es lo más bajo?",
                    "La banca", "El árbol", "El muro", "Tienen igual altura", "La banca queda por debajo de ambos."),
                item(2, "La caja pesa más que el libro. El libro pesa más que el sobre. ¿Qué pesa más de los tres?",
                    "La caja", "El libro", "El sobre", "Pesan lo mismo", "El libro supera al sobre y la caja supera al libro.")
            ),
            Rung("condiciones necesarias",
                item(2, "Todas las fichas del equipo llevan estrella. Una ficha no tiene estrella. ¿Qué se deduce?",
                    "No es del equipo", "Es del equipo", "Tiene un número", "Es redonda", "Una ficha del equipo tendría estrella."),
                item(0, "Todo pase válido tiene sello. Este pase tiene sello. ¿Qué sabemos de su validez?",
                    "Falta información", "Es válido con seguridad", "Es inválido con seguridad", "Está vencido",
                    "El sello es necesario, pero la regla no dice que baste."),
                item(3, "Todos los mapas del museo llevan código. Este mapa no lo tiene. Según la regla, ¿qué se deduce?",
                    "No es del museo", "Es del museo", "Es antiguo", "Es nuevo", "Un mapa del museo tendría código.")
            ),
            Rung("deducción con dos premisas",
                item(2, "Ningún taller gratuito exige pago inicial. Algunos talleres de arte son gratuitos. ¿Qué se sigue?",
                    "Algún taller de arte no exige pago inicial", "Todo taller de arte cobra", "Todo taller es de arte", "Ningún taller cobra",
                    "Los talleres de arte gratuitos cumplen la primera regla."),
                item(3, "En este archivo solo hay informes. Cada informe aprobado tiene firma. Ningún borrador tiene firma. ¿Qué es imposible?",
                    "Un borrador aprobado", "Un informe firmado", "Un borrador sin firma", "Un informe sin aprobar",
                    "Un borrador aprobado necesitaría firma y a la vez no podría tenerla."),
                item(0, "Todo libro prestado está registrado. Algunos libros nuevos están prestados. ¿Qué se deduce?",
                    "Algún libro nuevo está registrado", "Todo libro nuevo está prestado", "Ningún libro está registrado", "Todo préstamo es nuevo",
                    "Los libros nuevos prestados cumplen la regla de registro.")
            ),
            Rung("contraejemplos",
                item(1, "Se afirma que toda muestra estable y seca pasa la prueba. ¿Qué observación refutaría la afirmación?",
                    "Estable y seca que falla", "Estable y húmeda que falla", "Inestable y seca que pasa", "Estable y seca que pasa",
                    "Un contraejemplo cumple las dos condiciones y falla."),
                item(3, "La regla dice que al menos una estación opera cada día. ¿Qué registro basta para refutarla?",
                    "Un día sin estaciones operando", "Una estación cerrada un día", "Una estación abierta todos los días", "Dos estaciones abiertas hoy",
                    "Se necesita un día en el que fallen todas."),
                item(2, "La hipótesis exige que cada ensayo tenga al menos una lectura válida. ¿Qué registro la contradice?",
                    "Un ensayo sin lecturas válidas", "Una lectura inválida entre tres válidas", "Dos lecturas válidas por ensayo", "Un ensayo con una lectura válida",
                    "La hipótesis falla si para un ensayo no hay ni una lectura válida.")
            )
        ),
        DATA to listOf(
            Rung("comparación de cantidades",
                item(1, "Préstamos de libros. Lunes, 3. Martes, 6. Miércoles, 4. ¿Qué día hubo más?",
                    "Martes", "Lunes", "Miércoles", "Los tres por igual", "Seis es la mayor cantidad."),
                item(2, "Canastas de fruta. Mango, 5. Mora, 2. Piña, 4. ¿De cuál hay menos canastas?",
                    "Mora", "Mango", "Piña", "Hay igual cantidad", "Dos es la menor cantidad."),
                item(3, "Votos por canción. Río, 4. Valle, 7. Mar, 6. ¿Qué canción ganó?",
                    "Valle", "Río", "Mar", "Hubo empate", "Siete votos superan a seis y a cuatro.")
            ),
            Rung("diferencias",
                item(2, "En la ciclovía contaron 18 bicicletas y 11 patinetas. ¿Cuántas bicicletas más que patinetas había?",
                    "7", "29", "8", "11", "La diferencia entre 18 y 11 es 7."),
                item(0, "En la huerta nacieron 14 plantas de fríjol y 9 de maíz. ¿Por cuántas supera el fríjol al maíz?",
                    "5", "23", "6", "9", "Se restan 9 de 14."),
                item(3, "El lunes se recogieron 27 latas y el martes 19. ¿Cuántas más se recogieron el lunes?",
                    "8", "46", "9", "7", "La diferencia es 27 menos 19.")
            ),
            Rung("comparación de proporciones",
                item(1, "Llegaron a tiempo 8 de 10 buses de la ruta A y 15 de 20 de la B. ¿Qué ruta tuvo mayor proporción puntual?",
                    "A", "B", "Igual proporción", "No se puede comparar", "Ocho de diez equivalen a 16 de 20, más que 15."),
                item(3, "Germinaron 6 de 12 semillas del lote A y 9 de 15 del B. ¿Dónde fue mayor la proporción?",
                    "B", "A", "Fue igual", "Faltan los totales", "En A germinó la mitad y en B más de la mitad."),
                item(2, "En el grupo A completaron el reto 5 de 8 y en el B, 9 de 16. ¿Cuál tuvo mayor proporción de finalización?",
                    "A", "B", "Igual proporción", "Faltan los totales", "Cinco de ocho equivalen a diez de dieciséis.")
            ),
            Rung("mediana",
                item(1, "Tiempos de espera en minutos, ordenados de menor a mayor, 2, 3, 3, 4 y 38. ¿Cuál es la mediana?",
                    "3", "4", "10", "38", "El tercer dato es el central de los cinco."),
                item(2, "Ventas diarias ordenadas de menor a mayor, 1, 4, 6, 8 y 31 unidades. ¿Cuál es la mediana?",
                    "6", "8", "10", "31", "La mediana es el dato central, 6."),
                item(0, "El número de páginas leídas por cinco personas fue 7, 2, 20, 4 y 6. ¿Cuál es la mediana?",
                    "6", "20", "4", "7", "En orden quedan 2, 4, 6, 7 y 20. El dato central es 6.")
            ),
            Rung("límites de una muestra",
                item(0, "Un curso voluntario tuvo mayor aprobación que otro obligatorio. No se midió el nivel inicial. ¿Qué limita atribuir la diferencia al curso?",
                    "La posible selección de participantes", "La existencia de dos cursos", "El nombre del curso", "El orden del informe",
                    "Los grupos podrían diferir desde antes del curso."),
                item(2, "Una encuesta solo incluyó usuarios de la biblioteca digital. ¿Qué limita extrapolar los resultados a toda la comunidad?",
                    "Se excluyó a quienes no la usan", "Hay preguntas escritas", "Se usó una biblioteca", "Hay respuestas distintas",
                    "Las personas que no usan el servicio no estuvieron representadas."),
                item(1, "Se midió el tráfico solo en días festivos para estimar una semana común. ¿Cuál es la principal limitación?",
                    "Faltan días laborales habituales", "Se midieron vehículos", "Se usó una semana", "Hubo más de un festivo",
                    "La selección de días no representa todos los tipos de jornada.")
            )
        ),
        PATTERN to listOf(
            Rung("ciclos",
                item(0, "Se repite la pareja sol y luna. Ves sol, luna, sol, luna. ¿Qué sigue?",
                    "Sol", "Luna", "Nube", "Estrella", "La pareja vuelve a empezar por el sol."),
                item(3, "La cinta repite hoja, flor y fruta. Ves hoja, flor, fruta, hoja. ¿Qué sigue?",
                    "Flor", "Hoja", "Fruta", "Tallo", "Después de la hoja siempre va la flor."),
                item(1, "Una pulsera repite estrella y círculo. Ves estrella, círculo, estrella. ¿Qué sigue?",
                    "Círculo", "Estrella", "Luna", "Triángulo", "Después de la estrella va el círculo.")
            ),
            Rung("cambio constante",
                item(0, "Cada parada suma la misma cantidad de pasajeros. Van 3, 7, 11 y 15. ¿Cuántos habrá en la siguiente?",
                    "19", "16", "18", "20", "En cada parada suben cuatro."),
                item(2, "Una tira pierde la misma longitud por corte. Mide 32, 27, 22 y 17 centímetros. ¿Cuánto medirá después del siguiente corte?",
                    "12", "11", "13", "22", "Cada corte quita cinco centímetros."),
                item(1, "La altura aumenta siempre igual. Va en 6, 9, 12 y 15 centímetros. ¿Qué medida sigue?",
                    "18", "16", "17", "21", "Se suman tres centímetros por paso.")
            ),
            Rung("reglas alternadas",
                item(2, "Una máquina alterna sumar 2 y duplicar. Muestra 3, 5, 10, 12 y 24. ¿Qué sigue?",
                    "26", "48", "25", "28", "Después de duplicar 12 toca sumar 2."),
                item(1, "Un marcador alterna triplicar y restar 1. Muestra 2, 6, 5, 15 y 14. ¿Qué sigue?",
                    "42", "13", "28", "41", "Después de restar toca triplicar 14."),
                item(0, "Una serie alterna sumar 4 y restar 1. Empieza en 3, 7, 6 y 10. ¿Qué sigue?",
                    "9", "14", "11", "6", "Después de sumar cuatro toca restar uno.")
            ),
            Rung("series recurrentes",
                item(1, "Cada término suma los dos anteriores. La serie empieza en 2, 5, 7 y 12. ¿Cuál es el sexto término?",
                    "31", "19", "24", "26", "El quinto vale 19 y el sexto suma 12 y 19."),
                item(0, "Cada término duplica el anterior y suma 1. La serie empieza en 1, 3 y 7. ¿Cuál es el quinto término?",
                    "31", "15", "29", "32", "El cuarto vale 15 y el quinto duplica 15 y suma 1."),
                item(3, "Cada paso suma los dos números anteriores. La lista empieza en 3, 4, 7 y 11. ¿Cuál es el sexto número?",
                    "29", "18", "22", "25", "El quinto es 18 y el sexto suma 11 y 18.")
            ),
            Rung("equilibrio de una serie",
                item(3, "Cada periodo se conserva la mitad del saldo anterior y se agregan 12 unidades. ¿Qué saldo inicial permanece igual?",
                    "24", "6", "12", "36", "La mitad que se retira debe equivaler a las 12 unidades que entran."),
                item(1, "Una reserva conserva tres cuartas partes al día y recibe 5 litros al final del día. ¿Con cuántos litros permanece estable?",
                    "20", "10", "15", "25", "El cuarto que sale debe igualar los 5 litros que entran."),
                item(2, "Quedan dos tercios de un inventario cada semana y llegan 9 unidades. ¿Qué cantidad permanece constante?",
                    "27", "18", "9", "36", "El tercio que sale equivale a nueve unidades.")
            )
        ),
        APPLICATION to listOf(
            Rung("uso de señales",
                item(2, "En la biblioteca, el sello de pez indica cuentos y el de árbol indica poemas. Buscas un poema. ¿Qué sello eliges?",
                    "Árbol", "Pez", "Casa", "Sol", "El árbol identifica los poemas."),
                item(1, "La señal con un libro lleva a lectura y la de una nota a música. Quieres cantar en música. ¿Cuál sigues?",
                    "La nota", "El libro", "La pelota", "La bicicleta", "La nota señala el camino a música."),
                item(0, "El cartel dice que la fila uno es para frutas y la dos para verduras. Quieres comprar una manzana. ¿Qué fila eliges?",
                    "La uno", "La dos", "Las dos", "Ninguna", "La manzana es una fruta.")
            ),
            Rung("proporción directa",
                item(3, "Por cada dos vasos de pulpa se agrega uno de agua. Si usas seis vasos de pulpa, ¿cuántos de agua necesitas?",
                    "3", "2", "6", "12", "Hay tres grupos de dos vasos de pulpa."),
                item(1, "Cada bandeja lleva tres panes y dos quesos. Para cuatro bandejas iguales, ¿cuántos quesos hacen falta?",
                    "8", "6", "12", "20", "Dos quesos por cuatro bandejas dan ocho."),
                item(0, "Por cada tres flores se usa una cinta. Para 12 flores, ¿cuántas cintas se necesitan?",
                    "4", "3", "9", "36", "Doce flores forman cuatro grupos de tres.")
            ),
            Rung("escalas y razones",
                item(0, "En un mapa, cada centímetro equivale a 4 kilómetros. Dos pueblos están a 14 kilómetros. ¿Qué distancia los separa en el mapa?",
                    "3,5 centímetros", "4 centímetros", "10 centímetros", "56 centímetros",
                    "Se dividen 14 kilómetros entre 4 kilómetros por centímetro."),
                item(3, "Una guía indica una cucharada de abono por cada 2 litros de agua. Para 5 litros, ¿cuántas cucharadas necesitas?",
                    "2,5", "2", "3", "10", "Cinco litros contienen dos grupos y medio de dos litros."),
                item(1, "En una maqueta, un centímetro representa 6 metros. ¿Cuántos centímetros representan 15 metros?",
                    "2,5", "3", "9", "90", "Cada centímetro representa 6 metros. En 15 metros caben dos grupos de 6 y medio grupo más.")
            ),
            Rung("costos fijos y variables",
                item(1, "Alquilar una bici cuesta 3.000 pesos de base y 2.000 por hora completa. Con 12.000 pesos, ¿cuántas horas completas puedes pagar como máximo?",
                    "4", "5", "6", "3", "Tras pagar la base quedan 9.000 pesos, suficientes para cuatro horas."),
                item(3, "Un taller cobra 7.000 pesos de base y 3.000 por pieza. Con 23.000 pesos, ¿cuántas piezas puedes hacer como máximo?",
                    "5", "6", "7", "4", "Quedan 16.000 pesos tras la base. Se pagan cinco piezas."),
                item(0, "El envío cuesta 4.000 pesos más 1.500 por paquete. Con 11.000 pesos, ¿cuántos paquetes puedes enviar como máximo?",
                    "4", "5", "7", "3", "Quedan 7.000 pesos. Cinco paquetes costarían 7.500 sin contar la base.")
            ),
            Rung("filtros sucesivos",
                item(2, "Un proceso acepta el 80 % de las piezas y otro acepta el 75 % de las aceptadas por el primero. De 200 piezas, ¿cuántas pasan ambos?",
                    "120", "150", "155", "160", "Del primer filtro salen 160. Tres cuartas partes de 160 son 120."),
                item(3, "De 500 registros, el 60 % tiene respaldo. Del grupo con respaldo, el 90 % pasa la revisión. ¿Cuántos tienen respaldo y pasan?",
                    "270", "300", "450", "240", "Hay 300 con respaldo y nueve décimos de 300 son 270."),
                item(0, "De 400 solicitudes, el 75 % cumple los requisitos. Solo se entrevista al 80 % de las que cumplen. ¿Cuántas llegan a entrevista?",
                    "240", "300", "320", "220", "Cumplen 300 y de esas pasan cuatro quintas partes.")
            )
        ),
        SITUATION to listOf(
            Rung("cantidades faltantes",
                item(2, "Hay 5 personas y 4 sillas. Cada persona necesita una silla. ¿Cuántas sillas más hacen falta?",
                    "Una", "Dos", "Cuatro", "Cinco", "Una silla más completa las cinco."),
                item(1, "Tienes 6 vasos y llegan 8 personas. Cada una necesita un vaso. ¿Cuántos vasos faltan?",
                    "Dos", "Uno", "Seis", "Ocho", "Con dos más se completan ocho."),
                item(3, "Hay 9 plantas y solo 6 materas. Cada planta necesita una. ¿Cuántas materas faltan?",
                    "Tres", "Dos", "Seis", "Nueve", "Se necesitan tres más para llegar a nueve.")
            ),
            Rung("planificación de horarios",
                item(0, "La función empieza a las 4 de la tarde. El camino toma 20 minutos. ¿A qué hora debes salir a más tardar para llegar al inicio?",
                    "3 y 40 de la tarde", "3 y 50 de la tarde", "4 de la tarde", "4 y 20 de la tarde",
                    "Se cuentan 20 minutos hacia atrás desde las cuatro."),
                item(3, "El bus sale a las 9 de la mañana. Caminas 15 minutos y necesitas 5 más para subir. ¿A qué hora debes empezar a caminar a más tardar?",
                    "8 y 40 de la mañana", "8 y 45 de la mañana", "8 y 55 de la mañana", "9 de la mañana",
                    "El recorrido y la subida suman 20 minutos."),
                item(2, "La clase empieza a las 8 de la mañana. Tardas 25 minutos en llegar. ¿A qué hora debes salir a más tardar para llegar a tiempo?",
                    "7 y 35 de la mañana", "7 y 45 de la mañana", "8 de la mañana", "8 y 25 de la mañana",
                    "Se restan 25 minutos a las ocho.")
            ),
            Rung("capacidad mínima",
                item(1, "Van 26 personas a la feria. Cada bus tiene 8 puestos para pasajeros. ¿Cuántos buses se necesitan como mínimo para viajar juntos?",
                    "4", "3", "5", "6", "Tres buses llevan 24 personas y quedan dos sin puesto."),
                item(2, "Hay que empacar 41 libros en cajas para 6 libros cada una. ¿Cuántas cajas se necesitan como mínimo?",
                    "7", "6", "8", "5", "Seis cajas guardan 36 libros y los otros cinco caben en una más."),
                item(3, "Hay 38 participantes y caben 5 por mesa. ¿Cuántas mesas se necesitan como mínimo?",
                    "8", "7", "9", "6", "Siete mesas dan 35 puestos. Hace falta una más.")
            ),
            Rung("comparación de costos",
                item(0, "Para 12 cuadernos, la tienda A cobra 2.000 pesos por unidad. La B cobra 1.500 por unidad más 5.000 por todo el envío. ¿Cuál es el menor total?",
                    "23.000 pesos", "18.000 pesos", "24.000 pesos", "29.000 pesos",
                    "En A son 24.000 pesos. En B son 18.000 más 5.000."),
                item(3, "Un grupo necesita 15 entradas. Cada una vale 4.000 pesos o pueden comprar paquetes de cinco por 18.000. ¿Cuál es el menor costo?",
                    "54.000 pesos", "60.000 pesos", "56.000 pesos", "58.000 pesos",
                    "Cada paquete ahorra 2.000 pesos y se pueden usar tres."),
                item(1, "Necesitas 10 fotos. El local A cobra 900 pesos por foto. El B cobra 700 por foto y 3.000 por el pedido. ¿Cuál es el menor costo total?",
                    "9.000 pesos", "7.000 pesos", "10.000 pesos", "12.000 pesos", "En A pagas 9.000 y en B pagas 10.000.")
            ),
            Rung("tareas simultáneas",
                item(1, "Dos equipos empiezan juntos y tardan 6 y 9 horas. Al terminar ambos, la revisión tarda 4 horas. ¿Cuánto dura todo el proceso?",
                    "13 horas", "19 horas", "10 horas", "15 horas", "Se espera al equipo que tarda nueve horas y luego se suman cuatro."),
                item(0, "Tras 2 días de preparación, dos tareas comienzan juntas y duran 5 y 8 días. El cierre toma 1 día después de ambas. ¿Cuánto dura el proyecto?",
                    "11 días", "16 días", "10 días", "8 días", "La fase paralela toma ocho días. Se suman dos de preparación y uno de cierre."),
                item(3, "Tras 3 horas de diseño, dos equipos trabajan a la vez durante 4 y 6 horas. Luego se revisa todo durante 2 horas. ¿Cuánto tarda el proceso?",
                    "11 horas", "15 horas", "9 horas", "12 horas", "Se suman tres horas de diseño, seis de trabajo paralelo y dos de revisión.")
            )
        )
    )

    private val strips = mapOf(
        PATTERN to listOf(
            listOf("Sol Luna Sol Luna", "Hoja Flor Fruta Hoja", "Estrella Círculo Estrella"),
            listOf("3 7 11 15", "32 27 22 17", "6 9 12 15"),
            listOf("3 5 10 12 24", "2 6 5 15 14", "3 7 6 10"),
            listOf("2 5 7 12", "1 3 7", "3 4 7 11")
        ),
        DATA to listOf(
            listOf("Lunes=3 Martes=6 Miércoles=4", "Mango=5 Mora=2 Piña=4", "Río=4 Valle=7 Mar=6"),
            listOf("Bicicletas=18 Patinetas=11", "Fríjol=14 Maíz=9", "Lunes=27 Martes=19"),
            listOf("A=8/10 B=15/20", "A=6/12 B=9/15", "A=5/8 B=9/16"),
            listOf("2 3 3 4 38", "1 4 6 8 31", "7 2 20 4 6")
        )
    )

    /** Post-assessment only. Look up the canonical answer even for a rotated verification. */
    fun solution(observation: Observation): String {
        require(observation.correct != null)
        val item = get(observation.skill, observation.difficulty, observation.itemId.substringAfterLast('-').toInt())
        require(item.prompt.id == observation.itemId)
        return item.prompt.options[item.key]
    }

    fun get(skill: Skill, difficulty: Int, form: Int): Challenge {
        require(difficulty in 0..4 && form in 0..2)
        val rung = items.getValue(skill)[difficulty]
        val item = rung.forms[form]
        val id = "${skill.name}-$difficulty-$form"
        val key = item.position
        val options = item.alternatives.toMutableList().apply { add(key, item.answer) }
        val format = when (skill) {
            READING -> Format.READING
            LOGIC -> Format.LOGIC
            PATTERN, DATA -> Format.VISUAL
            APPLICATION, SITUATION -> Format.STORY
            MATH -> Format.CHOICE
        }
        val tiles = strips[skill]?.getOrNull(difficulty)?.get(form)?.split(" ").orEmpty()
        val prompt = Prompt(id, Dimension.CHALLENGE, format, item.text, options, 1, visualSequence = tiles)
        return Challenge(skill, difficulty, rung.concept, form, prompt, key, item.why)
    }
}
