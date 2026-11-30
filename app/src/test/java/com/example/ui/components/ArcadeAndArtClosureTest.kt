package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class ArcadeAndArtClosureTest {
    @Test fun allColorLevelsHaveSolutionAndReachableStatesRoundTrip() {
        for (level in 0..2) {
            val initial = ColorSortRules.board(level)
            val seen = mutableSetOf(initial)
            val queue = ArrayDeque<List<List<Int>>>()
            queue.add(initial)
            var won = false
            while (queue.isNotEmpty()) {
                val board = queue.removeFirst()
                assertEquals(board,ColorSortRules.decode(level,ColorSortRules.encode(board)))
                if (ColorSortRules.solved(board)) { won = true; break }
                for (from in board.indices) for (to in board.indices) {
                    val next = ColorSortRules.move(board,from,to) ?: continue
                    if (seen.add(next)) queue.add(next)
                }
            }
            assertTrue("Level $level",won)
        }
        assertNull(ColorSortRules.decode(0,"3333|3333||"))
    }

    @Test fun expeditionMapsHaveSolutionAndReachableStatesRoundTrip() {
        for (map in MochiExpeditionRules.maps) {
            val initial = MochiExpeditionRules.Run()
            val seen = mutableSetOf(initial)
            val queue = ArrayDeque<MochiExpeditionRules.Run>()
            queue.add(initial)
            var won = false
            while (queue.isNotEmpty()) {
                val run = queue.removeFirst()
                assertEquals(run,MochiExpeditionRules.decode(map,MochiExpeditionRules.encode(run)))
                if (MochiExpeditionRules.won(map,run)) won = true
                for (to in 0..24) {
                    val next = MochiExpeditionRules.step(map,run,to)
                    if (seen.add(next)) queue.add(next)
                }
            }
            assertTrue(won)
            assertNull(MochiExpeditionRules.decode(map,intArrayOf(0,4)))
            assertNull(MochiExpeditionRules.decode(map,intArrayOf(map.hazards.first(),3)))
        }
    }

    private fun line(a: Pair<Double,Double>, b: Pair<Double,Double>) = (0..80).map {
        val t = it/80.0
        (a.first+(b.first-a.first)*t) to (a.second+(b.second-a.second)*t)
    }
    private fun polygon(vararg points: Pair<Double,Double>) =
        points.indices.flatMap { line(points[it],points[(it+1)%points.size]) }

    private fun raster(points: List<Pair<Double,Double>>, angle: Double, scale: Double): BooleanArray {
        val mask = BooleanArray(96*96)
        for ((x,y) in points) {
            val px = (50+scale*(x*cos(angle)-y*sin(angle))).roundToInt()
            val py = (45+scale*(x*sin(angle)+y*cos(angle))).roundToInt()
            if (px in 0..95 && py in 0..95) mask[py*96+px] = true
        }
        return mask
    }

    @Test fun geometryRecognizerWorksOnRotatedScaledSyntheticOutlines() {
        val templates = mapOf(
            ArtShapeRecognizer.Shape.CIRCLE to (0..240).map { .5*cos(it*2*PI/240) to .5*sin(it*2*PI/240) },
            ArtShapeRecognizer.Shape.SQUARE to polygon(-.5 to -.5,.5 to -.5,.5 to .5,-.5 to .5),
            ArtShapeRecognizer.Shape.TRIANGLE to polygon(0.0 to -sqrt(3.0)/4,.5 to sqrt(3.0)/4,-.5 to sqrt(3.0)/4),
            ArtShapeRecognizer.Shape.CROSS to (line(-.5 to 0.0,.5 to 0.0)+line(0.0 to -.5,0.0 to .5))
        )
        for ((shape,points) in templates) for (rotation in 0..11) for (scale in listOf(24.0,40.0,56.0)) {
            assertEquals(shape,ArtShapeRecognizer.recognize(raster(points,rotation*PI/6,scale),96,96))
        }
        assertNull(ArtShapeRecognizer.recognize(BooleanArray(96*96),96,96))
        assertNull(ArtShapeRecognizer.recognize(BooleanArray(96*96){true},96,96))
    }
}
