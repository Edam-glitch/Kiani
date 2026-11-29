package com.example.data.ai

/** Read-only adaptive arcade plan. It never writes an evaluation, Koin reward, or study history. */
internal object ArcadeMissionPlan {
    data class Item(val conceptId: String, val variant: Int) {
        val exercise: KnowledgePractice.Exercise get() = KnowledgeProgress.available(conceptId)[variant]
        val token: String get() = "$conceptId:$variant"
    }

    fun create(routeId: String, progress: KnowledgeProgress, day: Long = KnowledgeProgress.today()): List<Item> {
        val route = KnowledgePractice.routes.firstOrNull { it.id == routeId } ?: return emptyList()
        // Review due or incorrect concepts first, then new concepts, then completed ones not yet due.
        // Stable sorting preserves the original route order within each priority.
        val ordered = route.steps.distinct().sortedBy { id ->
            when {
                progress.needsReview(id, day) -> 0
                id !in progress.concepts -> 1
                else -> 2
            }
        }
        return ordered.mapNotNull { id -> progress.challenge(id)?.let { Item(id, it.variant) } }
    }

    fun restore(routeId: String, tokens: List<String>): List<Item>? {
        val route = KnowledgePractice.routes.firstOrNull { it.id == routeId } ?: return null
        if (tokens.isEmpty() || tokens.size > route.steps.size) return null
        val result = tokens.map { token ->
            val parts = token.split(':')
            if (parts.size != 2 || parts[0] !in route.steps) return null
            val variant = parts[1].toIntOrNull() ?: return null
            if (variant !in KnowledgeProgress.available(parts[0]).indices) return null
            Item(parts[0], variant)
        }
        return result.takeIf { it.map(Item::conceptId).distinct().size == it.size }
    }
}
