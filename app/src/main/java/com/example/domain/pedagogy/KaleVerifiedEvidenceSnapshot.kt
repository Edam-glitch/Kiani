package com.example.domain.pedagogy

internal data class KaleVerifiedEvidenceSnapshot(
    val userId: String,
    val topicId: String,
    val correct: Long,
    val total: Long
) {
    fun validFor(ownerId: String): Boolean =
        ownerId.isNotBlank() && userId == ownerId && total in 1L..20L && correct in 0L..total

    companion object {
        /** Room supplies immutable attempts newest first. Never infer a course from display text. */
        fun latest(
            ownerId: String,
            attempts: Sequence<KaleVerifiedEvidenceSnapshot>,
            courseIds: Set<String>
        ): KaleVerifiedEvidenceSnapshot? = attempts.firstOrNull {
            it.validFor(ownerId) && it.topicId.startsWith("verified_") &&
                it.topicId.removePrefix("verified_") in courseIds
        }
    }
}
