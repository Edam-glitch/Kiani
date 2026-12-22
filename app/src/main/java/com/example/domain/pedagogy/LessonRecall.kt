package com.example.domain.pedagogy

internal data class LessonRecall(val question: String, val hint: String) {
    fun speech(includeHint: Boolean) = if (includeHint) "$question Pista. $hint" else question
}

internal fun PracticeCourse.lessonRecall(): LessonRecall = when (this) {
    PracticeCourse.EQUATIONS -> LessonRecall(
        "Si a un número le sumas siete y obtienes doce, ¿cómo hallarías el número y comprobarías el resultado?",
        "Imagina una balanza. ¿Qué tendría que pasar en ambos lados para mantener el equilibrio?"
    )
    PracticeCourse.SAVINGS -> LessonRecall(
        "Si este mes solo puedes ahorrar la mitad de lo previsto, ¿cómo revisarías la fecha de tu meta?",
        "Piensa en lo que ya tienes y en cuánto puedes reservar cada mes sin descuidar gastos necesarios."
    )
    PracticeCourse.DIGITAL_SAFETY -> LessonRecall(
        "Recibes un mensaje urgente que pide actualizar tus datos bancarios. ¿Cómo comprobarías si es auténtico?",
        "¿Qué canal conocías para comunicarte con el banco antes de recibir el mensaje?"
    )
    PracticeCourse.BUDGET -> LessonRecall(
        "Antes de aceptar una cuota mensual nueva, ¿cómo comprobarías si cabe en tu presupuesto?",
        "Recuerda qué dinero está comprometido y qué harías si apareciera un gasto inesperado."
    )
    PracticeCourse.PERCENTAGE -> LessonRecall(
        "¿Cómo demostrarías que dos fracciones con denominadores distintos representan la misma cantidad?",
        "Imagina dos hojas del mismo tamaño y divídelas en cantidades distintas de partes iguales."
    )
    PracticeCourse.READING -> LessonRecall(
        "¿Cómo distinguirías la idea principal de un detalle llamativo en una noticia?",
        "Si solo pudieras contar una frase, ¿cuál ayudaría a entender el resto del texto?"
    )
    PracticeCourse.WATER -> LessonRecall(
        "Una oruga come una hoja y un ave se come la oruga. ¿De dónde viene la energía que recibe el ave?",
        "Retrocede en la cadena hasta la planta. ¿Qué necesitó para producir su alimento?"
    )
    PracticeCourse.CITIZENSHIP -> LessonRecall(
        "En una reunión vecinal hay dos propuestas incompatibles. ¿Cómo organizarías una decisión justa?",
        "Piensa en quienes todavía no han hablado y en cómo acordar las reglas de la decisión."
    )
    PracticeCourse.FIRST_AID -> LessonRecall(
        "En un simulacro de emergencia, ¿qué observarías antes de acercarte y qué comunicarías al pedir ayuda?",
        "Imagina que quien atiende la llamada no puede ver la escena. ¿Qué necesita saber para enviar ayuda?"
    )
    PracticeCourse.PROBLEM_SOLVING -> LessonRecall(
        "Una ruta es más rápida y otra cuesta menos. ¿Cómo elegirías si tienes una hora límite y poco dinero?",
        "Piensa en qué opciones son viables y qué podrías hacer si falla tu primera elección."
    )
}
