package com.example.data.model

/** Intended game prices, separate from the arcade's own internal currency.
 * Do not expose a purchase until the corresponding game is validated and packaged.
 */
object MochiGameCatalog {
    data class Game(val id: String, val title: String, val description: String, val price: Long)
    val games = listOf(
        Game("obby", "Mochi Obby", "Supera obstáculos y descubre nuevos niveles.", 0),
        Game("racing", "Mochi Racing", "Carreras y circuitos.", 0),
        Game("drawing", "Estudio de dibujo", "Dibuja y resuelve retos creativos.", 0),
        Game("supermarket", "Supermercado Tycoon", "Gestiona clientes, productos y tu negocio.", 120),
        Game("mochi-heist", "Mochi Heist", "Captura criaturas y escapa de los guardianes.", 150),
        Game("survival", "Supervivencia", "Explora, consigue recursos y sobrevive.", 180),
        Game("zombie", "Mochi Zombis", "Defiende tu zona en desafíos de acción.", 200),
        Game("craft", "Mochi Mundo Abierto", "Explora y construye.", 250)
    )
    fun missingCoins(game: Game, balance: Long): Long = (game.price - balance.coerceAtLeast(0)).coerceAtLeast(0)
    // Release approval is deliberately empty until build, gameplay and rights checks pass.
    private val approved = emptySet<String>()
    fun canPurchase(game: Game, balance: Long, owned: Boolean): Boolean =
        game in games && game.id in approved && game.price > 0 && !owned && missingCoins(game, balance) == 0L
}
