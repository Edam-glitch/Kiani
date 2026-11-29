package com.example.domain.pedagogy

import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Kotlin specialization of David Goh's adaptive_engine/core/{bayesian,selection,stopping}.py
 * at 543d94e7eb62359f3ee51429dc3ec184c2843d17 (MIT, copyright 2025 David Goh).
 * License: assets/licenses/adaptive-engine-mit.txt.
 *
 * Independent Gaussian axes with unit observation vectors: the upstream matrix
 * update reduces exactly to scalar precision updates. Kiani's forced-choice
 * encoding and selection/stopping policy are local heuristics, not calibrated
 * psychometrics. No personality label, grade, or remote service.
 */
internal object PreferenceInferenceEngine {
    const val MIN = 8
    const val MAX = 12
    data class Probe(val id: String, val approaches: List<String>)
    data class Choice(val probe: Probe, val chosen: String)
    data class Axis(val mean: Double = 0.0, val variance: Double = 1.0, val exposures: Int = 0) {
        fun observe(value: Double, noise: Double = 1.0): Axis {
            val posterior = 1.0 / (1.0 / variance + 1.0 / noise)
            return Axis(posterior * (mean / variance + value / noise), posterior, exposures + 1)
        }
        fun informationGain(): Double = 0.5 * ln(1.0 + variance)
    }

    fun posterior(keys: List<String>, choices: List<Choice>): Map<String, Axis> {
        val axes = keys.associateWith { Axis() }.toMutableMap()
        choices.forEach { choice ->
            require(choice.chosen in choice.probe.approaches)
            choice.probe.approaches.distinct().forEach { key ->
                val axis = requireNotNull(axes[key])
                // Unchosen choices are weak contrast evidence, never wrong answers.
                axes[key] = axis.observe(if (key == choice.chosen) 1.0 else -1.0 / 3.0)
            }
        }
        return axes
    }

    fun ranked(axes: Map<String, Axis>): List<String> =
        axes.keys.sortedWith(compareByDescending<String> { axes.getValue(it).mean }.thenBy { it })

    fun shouldStop(keys: List<String>, choices: List<Choice>): Boolean {
        if (choices.size >= MAX) return true
        if (choices.size < MIN) return false
        val axes = posterior(keys, choices)
        if (axes.values.any { it.exposures < 3 }) return false
        val ranked = ranked(axes)
        val a = axes.getValue(ranked[0])
        val b = axes.getValue(ranked[1])
        // Conservative engineering threshold; never expose as clinical confidence.
        return a.exposures >= 5 && a.mean - b.mean >= .60 * sqrt(a.variance + b.variance)
    }

    fun select(keys: List<String>, bank: List<Probe>, choices: List<Choice>, round: Int): Probe? {
        if (shouldStop(keys, choices)) return null
        val used = choices.map { it.probe.id }.toSet()
        val available = bank.filter { it.id !in used }
        if (available.isEmpty()) return null
        if (choices.isEmpty()) return available[Math.floorMod(round, available.size)]
        val axes = posterior(keys, choices)
        val leaders = ranked(axes).take(2)
        val last = choices.last().chosen
        return available.withIndex().maxWithOrNull(compareBy<IndexedValue<Probe>> { (_, probe) ->
            val targets = probe.approaches
            // Real branch: probe the preceding choice against credible alternatives,
            // while reserving capacity for under-exposed axes.
            val information = targets.sumOf { axes.getValue(it).informationGain() }
            val coverage = targets.count { axes.getValue(it).exposures < 3 } * if (choices.size >= 6) 2.5 else .55
            val followup = if (last in targets) 1.25 else 0.0
            val contrast = if (leaders.all { it in targets }) .65 else 0.0
            information + coverage + followup + contrast
        }.thenBy { -Math.floorMod(it.index - round, available.size) })?.value
    }
}
