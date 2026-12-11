package com.example.data.ai

import com.example.data.ai.KianiKnowledgeBase.Concept
import com.example.data.ai.KianiKnowledgeBase.Level

/** Original school reference cards; educator review is still required. */
internal object SchoolKnowledge {
    private fun c(id: String, subject: String, level: Level, title: String, aliases: String,
                  explanation: String, example: String) =
        Concept(id, subject, level, title, aliases.split("|"), explanation, example)

    private val p = Level.GRADES_1_3
    private val q = Level.GRADES_4_5
    private val s = Level.GRADES_6_7
    private val t = Level.GRADES_8_9
    private val m = Level.GRADES_10_11
    private val h = Level.HIGHER

    val concepts = listOf(
        c("school-perimeter", "Matemáticas", p, "Perímetro", "perimetro de una figura|contorno de una figura",
            "El perímetro es la longitud del borde de una figura plana. En un polígono se suman las longitudes de todos sus lados.",
            "Un cuadrado con lados de 4 cm tiene un perímetro de 16 cm."),
        c("school-noun", "Lengua Castellana", p, "Sustantivos", "sustantivo|nombre gramatical",
            "Los sustantivos nombran seres, objetos, lugares, ideas o sentimientos. Pueden ser comunes o propios, entre otras clasificaciones.",
            "Río es un sustantivo común; Magdalena puede ser un nombre propio."),
        c("school-water-cycle", "Ciencias Naturales", p, "Ciclo del agua", "ciclo hidrologico|evaporacion condensacion y precipitacion",
            "El agua circula entre la superficie, la atmósfera y el subsuelo mediante procesos como evaporación, condensación, precipitación e infiltración.",
            "El agua evaporada puede condensarse en gotas de nube y regresar a la superficie como lluvia."),
        c("school-decimal", "Matemáticas", q, "Números decimales", "decimales|valor decimal",
            "La parte decimal representa fracciones de la unidad. La primera cifra después de la coma indica décimas; la segunda, centésimas.",
            "3,25 equivale a tres unidades y veinticinco centésimas."),
        c("school-verb", "Lengua Castellana", q, "Verbos", "verbo|verbos gramaticales",
            "Los verbos expresan acciones, procesos o estados y pueden variar según persona, número, tiempo y modo.",
            "En «Nosotros estudiamos», estudiamos es el verbo y concuerda con nosotros."),
        c("school-food-chain", "Biología", q, "Cadena alimentaria", "cadena trofica|cadenas alimentarias",
            "Una cadena alimentaria representa relaciones de alimentación y transferencia de energía. En la naturaleza las cadenas suelen formar redes.",
            "Pasto, saltamontes y ave pueden constituir una cadena; el ave recibe parte de la energía del saltamontes."),
        c("school-ratio", "Matemáticas", s, "Proporcionalidad directa", "proporcion directa|magnitudes directamente proporcionales",
            "Dos magnitudes son directamente proporcionales cuando su cociente es constante para valores no nulos; se representan mediante y = kx.",
            "Si cada cuaderno cuesta 3.000 pesos, cuatro cuestan 12.000 pesos sin descuentos."),
        c("school-density", "Física", s, "Densidad", "densidad de la materia|masa por unidad de volumen",
            "La densidad es la masa dividida por el volumen. En el SI se expresa en kilogramos por metro cúbico.",
            "Un objeto de 200 g y 100 cm³ tiene densidad de 2 g/cm³."),
        c("school-atom", "Química", s, "Átomo", "atomos|estructura del atomo",
            "Un átomo posee un núcleo con protones y, normalmente, neutrones, rodeado de electrones. El número de protones determina el elemento.",
            "Todo átomo de carbono tiene seis protones."),
        c("school-pythagoras", "Geometría", t, "Teorema de Pitágoras", "teorema pitagorico|hipotenusa y catetos",
            "En un triángulo rectángulo, el cuadrado de la hipotenusa es igual a la suma de los cuadrados de los catetos.",
            "Con catetos de 3 y 4 cm, la hipotenusa mide 5 cm."),
        c("school-function", "Matemáticas", t, "Función matemática", "funciones matematicas|concepto de funcion matematica",
            "Una función asigna a cada elemento del dominio exactamente un elemento del conjunto de llegada.",
            "En f(x) = 2x + 1, al introducir 3 se obtiene 7."),
        c("school-mitosis", "Biología", t, "Mitosis", "division mitotica|fases de la mitosis",
            "La mitosis es la división del núcleo eucariota que distribuye los cromosomas duplicados. Suele acompañarse de división del citoplasma.",
            "Muchas células de la piel se multiplican mediante mitosis y citocinesis."),
        c("school-wave", "Física", m, "Ondas mecánicas", "onda mecanica|propagacion de ondas mecanicas",
            "Las ondas mecánicas transportan energía mediante perturbaciones en un medio material, sin requerir transporte neto de materia con la onda.",
            "El sonido en el aire se propaga mediante variaciones de presión."),
        c("school-stoich", "Química", m, "Estequiometría", "calculos estequiometricos|relaciones molares en reacciones",
            "La estequiometría estudia las relaciones cuantitativas de las sustancias en una reacción usando su ecuación química balanceada.",
            "En 2 H₂ + O₂ → 2 H₂O, dos moles de hidrógeno reaccionan con un mol de oxígeno si la reacción es completa."),
        c("school-genotype", "Biología", m, "Genotipo y fenotipo", "diferencia entre genotipo y fenotipo|genotipo fenotipo",
            "El genotipo describe la constitución genética; el fenotipo reúne características observables que surgen de la interacción entre genética y ambiente.",
            "Plantas con genotipos iguales pueden alcanzar alturas distintas si crecen con diferente disponibilidad de luz."),
        c("school-vector", "Física", h, "Vectores", "vector fisico|magnitud vectorial",
            "Un vector tiene magnitud, dirección y sentido. Puede representarse mediante componentes respecto a un sistema de coordenadas.",
            "Un desplazamiento de 3 m al este y 4 m al norte tiene magnitud de 5 m."),
        c("school-median", "Estadística", h, "Mediana estadística", "mediana de datos|mediana de una muestra",
            "La mediana es el valor central de datos ordenados; cuando hay un número par de datos numéricos, es la media de los dos valores centrales.",
            "En 2, 4, 7, 11 la mediana es 5,5."),
        c("school-sample", "Investigación", h, "Población y muestra", "poblacion estadistica y muestra|diferencia entre poblacion y muestra",
            "La población es el conjunto sobre el que se desea estudiar una característica. Una muestra es un subconjunto observado; su selección afecta las conclusiones.",
            "Para estudiar hábitos de lectura de una universidad se puede seleccionar una muestra de sus estudiantes.")
    )
}
