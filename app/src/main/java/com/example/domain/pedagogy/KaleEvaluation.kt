package com.example.domain.pedagogy

import com.example.data.model.EvaluationRecord

internal fun EvaluationRecord.kaleSnapshot() = KaleVerifiedEvidenceSnapshot(
    userId, topicId, correctCount, totalCount, strategyUsed, localMethodKey
)

// Dashboard records are newest first. A missing id must not revive an older attempt.
internal fun List<EvaluationRecord>.latestVerifiedId(owner: String, course: PracticeCourse): String? =
    firstOrNull { it.topicId == "verified_${course.id}" && it.kaleSnapshot().validFor(owner) }
        ?.id?.takeIf { it.isNotBlank() }
