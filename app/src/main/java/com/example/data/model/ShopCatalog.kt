package com.example.data.model

object EduCoinRewards {
    const val COMPLETE_LESSON = 15L
    const val COMPLETE_TOPIC = 50L
    const val NEW_TOPIC_FIRST_LESSON_BONUS = 10L
    const val PASS_QUIZ = 25L
    const val OUTSTANDING_GRADE_BONUS = 40L // >= 4.5 / 5.0
    const val PASS_SURPRISE_EXAM = 35L
    const val RECALL_OLD_TOPIC = 30L
    const val COMPLETE_DAILY_MISSION = 25L
    const val DAILY_STREAK_MAINTAINED = 20L
    const val STREAK_7_DAYS = 150L
    const val STREAK_30_DAYS = 600L
    const val STREAK_100_DAYS = 2500L

    /** Total for a passed lesson, including the existing completion credit. */
    fun passedLessonReward(grade: Double): Long {
        if (!grade.isFinite()) return 0L
        return kotlin.math.round(10.0 + 14.0 * grade.coerceIn(0.0, 5.0)).toLong().coerceAtLeast(COMPLETE_LESSON)
    }

    fun lessonQuizReward(grade: Double): Long = (passedLessonReward(grade) - COMPLETE_LESSON).coerceAtLeast(0L)
}

enum class ShopCategory(val key: String, val label: String) {
    COMIDA("comida", "Comida"),
    REGALO("regalo", "Regalos"),
    JUGUETE("juguete", "Juguetes"),
    ESCOLAR("escolar", "Escolar"),
    DEPORTE("deporte", "Deporte"),
    DECORACION("decoracion", "Habitación"),
    ROPA("ropa", "Ropa"),
    ACCESORIO("accesorio", "Accesorios"),
    SKIN("skin", "Skins"),
    VIVIENDA("vivienda", "Vivienda"),
    VENTAJA("ventaja", "Ventajas")
}

data class ShopItem(
    val catalogId: String,
    val name: String,
    val description: String,
    val price: Long,
    val category: ShopCategory,
    val consumable: Boolean,
    val effectSummary: String
)

object ShopCatalog {
    val items: List<ShopItem> = listOf(
        // Comida
        ShopItem(
            catalogId = "fruta_lulo",
            name = "Fruta fresca (Lulo y mango)",
            description = "Snack saludable colombiano que recarga a tu mascota.",
            price = 5L,
            category = ShopCategory.COMIDA,
            consumable = true,
            effectSummary = "+18 Alimentación, +6 Felicidad"
        ),
        ShopItem(
            catalogId = "comida_completa",
            name = "Comida completa nutritiva",
            description = "Plato balanceado que llena energía y alimentación al máximo.",
            price = 15L,
            category = ShopCategory.COMIDA,
            consumable = true,
            effectSummary = "+35 Alimentación, +20 Energía"
        ),
        // Original Kenney Food Kit models, not cosmetic placeholder variants.
        ShopItem("fruta_manzana", "Manzana", "Fruta para alimentar a Mochi.", 6L,
            ShopCategory.COMIDA, true, "+20 Alimentación, +14 Felicidad"),
        ShopItem("fruta_fresa", "Fresa", "Una fresa fresca para la despensa.", 8L,
            ShopCategory.COMIDA, true, "+20 Alimentación, +14 Felicidad"),
        ShopItem("fruta_banano", "Banano", "Un banano para la merienda.", 7L,
            ShopCategory.COMIDA, true, "+20 Alimentación, +14 Felicidad"),
        // Juguetes, Escolar, Deporte
        ShopItem(
            catalogId = "juguete_basico",
            name = "Cubo luminoso de juegos",
            description = "Juguete interactivo para divertirse en el parque o la casa.",
            price = 40L,
            category = ShopCategory.JUGUETE,
            consumable = false,
            effectSummary = "+20 Felicidad y +8 Creatividad al usarlo"
        ),
        ShopItem(
            catalogId = "material_escolar",
            name = "Kit escolar inteligente",
            description = "Cuadernos, colores y atlas para estudiar juntos en la escuela.",
            price = 50L,
            category = ShopCategory.ESCOLAR,
            consumable = false,
            effectSummary = "+20 Educación y +12 Inteligencia"
        ),
        ShopItem(
            catalogId = "accesorio_deportivo",
            name = "Set deportivo de entrenamiento",
            description = "Banda y cuerda de agilidad para entrenar en el gimnasio.",
            price = 80L,
            category = ShopCategory.DEPORTE,
            consumable = false,
            effectSummary = "+22 Actividad física, +10 Fuerza y Agilidad"
        ),
        // Decoración y ropa
        ShopItem(
            catalogId = "decoracion_habitacion",
            name = "Lámpara constelación de estudio",
            description = "Ilumina la habitación de tu mascota con estrellas suaves.",
            price = 100L,
            category = ShopCategory.DECORACION,
            consumable = false,
            effectSummary = "Decoración equipable para la habitación"
        ),
        ShopItem(
            catalogId = "ropa_basica",
            name = "Chaqueta universitaria Kiani",
            description = "Estilo juvenil cómodo para acompañar tus tardes de estudio.",
            price = 120L,
            category = ShopCategory.ROPA,
            consumable = false,
            effectSummary = "Prenda equipable en la habitación"
        ),
        ShopItem(
            catalogId = "accesorio_brote_mochi",
            name = "Brote luminoso de mochi",
            description = "Accesorio para la cabeza que celebra la curiosidad de tu mascota.",
            price = 90L,
            category = ShopCategory.ACCESORIO,
            consumable = false,
            effectSummary = "Accesorio equipable en la cabeza"
        ),
        ShopItem(
            catalogId = "accesorio_gafas_estudio",
            name = "Gafas redondas de lectura",
            description = "Accesorio clásico para sesiones de lectura y debates.",
            price = 110L,
            category = ShopCategory.ACCESORIO,
            consumable = false,
            effectSummary = "Accesorio equipable para estudio"
        ),
        ShopItem(
            catalogId = "regalo_cajita_sorpresa",
            name = "Cajita de regalo pastel",
            description = "Un detalle tierno que llena de afecto y alegría a tu mochi.",
            price = 30L,
            category = ShopCategory.REGALO,
            consumable = true,
            effectSummary = "+20 Felicidad, +22 Afecto y animación de regalo"
        ),
        // Skins & Vivienda
        ShopItem(
            catalogId = "skin_especial",
            name = "Skin Especial: Brillo Esmeralda",
            description = "Destello menta vibrante que refleja tu constancia.",
            price = 350L,
            category = ShopCategory.SKIN,
            consumable = false,
            effectSummary = "Apariencia especial equipable"
        ),
        ShopItem(
            catalogId = "skin_epica",
            name = "Skin Épica: Explorador Dorado",
            description = "Aura dorada de sabiduría para estudiantes dedicados.",
            price = 800L,
            category = ShopCategory.SKIN,
            consumable = false,
            effectSummary = "Apariencia épica equipable"
        ),
        ShopItem(
            catalogId = "ampliacion_vivienda",
            name = "Ampliación de vivienda (Mirador)",
            description = "Amplía la casa de tu mascota con un mirador de estudio panorámico.",
            price = 1500L,
            category = ShopCategory.VIVIENDA,
            consumable = false,
            effectSummary = "Mejora permanente de la casa (+25 descanso)"
        ),
        ShopItem(
            catalogId = "skin_legendaria",
            name = "Skin Legendaria: Guardián Cósmico",
            description = "Corona estelar reservada para mentes imparables.",
            price = 2000L,
            category = ShopCategory.SKIN,
            consumable = false,
            effectSummary = "Apariencia legendaria exclusiva"
        ),
        // Ventajas (NUNCA alteran calificaciones ni aprueban exámenes automáticamente)
        ShopItem(
            catalogId = "ventaja_pistas",
            name = "Paquete de 3 pistas extra",
            description = "Pistas pedagógicas durante actividades de práctica (no altera notas).",
            price = 15L,
            category = ShopCategory.VENTAJA,
            consumable = true,
            effectSummary = "+3 pistas de apoyo en lecciones"
        ),
        ShopItem(
            catalogId = "ventaja_xp_2x",
            name = "Multiplicador de XP x2",
            description = "Duplica tus puntos de experiencia en tus próximas 3 lecciones.",
            price = 75L,
            category = ShopCategory.VENTAJA,
            consumable = true,
            effectSummary = "2x XP durante 3 lecciones"
        ),
        ShopItem(
            catalogId = "ventaja_protector_racha",
            name = "Protector de racha",
            description = "Cuida tu racha un día si necesitas descansar sin presión.",
            price = 100L,
            category = ShopCategory.VENTAJA,
            consumable = true,
            effectSummary = "+1 Protector de racha"
        ),
        ShopItem(
            catalogId = "ventaja_mision_especial",
            name = "Pase de misión especial",
            description = "Desbloquea un reto creativo adicional de estudio.",
            price = 100L,
            category = ShopCategory.VENTAJA,
            consumable = false,
            effectSummary = "Desbloquea misiones extra de práctica"
        ),
        ShopItem(
            catalogId = "ventaja_tema_interfaz",
            name = "Personalización de interfaz",
            description = "Desbloquea paletas Esmeralda y Atardecer en Perfil.",
            price = 250L,
            category = ShopCategory.VENTAJA,
            consumable = false,
            effectSummary = "Nuevos temas de color para la app"
        ),
        ShopItem(
            catalogId = "ventaja_animacion_mascota",
            name = "Animación especial: Baile Estelar",
            description = "Tu mascota celebrará tus logros con un giro estelar.",
            price = 300L,
            category = ShopCategory.VENTAJA,
            consumable = false,
            effectSummary = "Nueva animación interactiva de mascota"
        )
    ) + MochiOriginalCosmetics.newItems

    fun byId(catalogId: String): ShopItem? = items.firstOrNull { it.catalogId == catalogId }
}

data class DailyMission(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Long = EduCoinRewards.COMPLETE_DAILY_MISSION
)

object DailyMissionsCatalog {
    val missions = listOf(
        DailyMission(
            id = "mision_leccion",
            title = "Completa 1 lección interactiva",
            description = "Termina una micro-lección de 3 a 7 minutos hoy."
        ),
        DailyMission(
            id = "mision_mascota",
            title = "Cuida a tu compañero virtual",
            description = "Alimenta, entrena o estudia con tu mascota hoy."
        ),
        DailyMission(
            id = "mision_tutor_o_repaso",
            title = "Refuerza lo aprendido",
            description = "Completa un repaso inteligente de un tema estudiado."
        )
    )
}

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String
)

object BadgesCatalog {
    val all = listOf(
        BadgeInfo("primer_paso", "Mente Despierta", "Completaste tu test de aprendizaje adaptativo."),
        BadgeInfo("primera_leccion", "Primer Logro", "Completaste tu primera lección interactiva."),
        BadgeInfo("nota_sobresaliente", "Sobresaliente 4.5+", "Obtuviste una nota sobresaliente en escala colombiana."),
        BadgeInfo("racha_7", "Constancia 7 días", "Mantuviste tu racha durante 7 días."),
        BadgeInfo("racha_30", "Imparable 30 días", "Alcanzaste 30 días de hábito de estudio."),
        BadgeInfo("racha_100", "Leyenda 100 días", "Recompensa exclusiva por 100 días de racha."),
        BadgeInfo("memoria_fuerte", "Memoria de Acero", "Superaste un repaso espaciado o examen sorpresa."),
        BadgeInfo("tema_dominado", "Dominio Real", "Alcanzaste el estado Dominado en un tema académico."),
        BadgeInfo("amigo_fiel", "Compañero Fiel", "Hiciste evolucionar a tu mascota virtual.")
    )
}
