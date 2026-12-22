package com.example.ui.pedagogy.profile

import com.example.domain.pedagogy.KaleProfileAdvice
import com.example.domain.pedagogy.KaleMediaPlanner
import com.example.domain.pedagogy.KaleVerifiedPractice
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.profile.CheckpointCodec
import com.example.domain.pedagogy.profile.LearningProfileOutput
import com.example.domain.pedagogy.profile.LessonSource

/** A draft or an earlier attempt must never stand in for the current confirmed P1. */
internal fun ProfileSnapshot.confirmedMethod(course: PracticeCourse): PedagogicalStrategy? =
    confirmedAdvice(course)?.strategy

internal fun ProfileSnapshot.confirmedAdvice(course: PracticeCourse): KaleProfileAdvice? {
    val result = current ?: return null
    val output = LearningProfileOutput.project(CheckpointCodec.decode(result.checkpoint))
    val brief = output.forLesson(LessonSource.PRELOADED, KaleVerifiedPractice.focusForCourse(course))
    return KaleProfileAdvice(KaleVerifiedPractice.recommendation(course, brief),
        KaleMediaPlanner.preferred(course, brief.preferences))
}
