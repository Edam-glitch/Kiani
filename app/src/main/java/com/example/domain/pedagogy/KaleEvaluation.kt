package com.example.domain.pedagogy

import com.example.data.model.EvaluationRecord

internal fun EvaluationRecord.kaleSnapshot() = KaleVerifiedEvidenceSnapshot(
    userId, topicId, correctCount, totalCount, strategyUsed, localMethodKey
)
