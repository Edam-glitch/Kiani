package com.example.ui.components

import kotlin.math.*

/** Small, local outline recognizer. Not a learned model or an assessment of drawing ability. */
internal object ArtShapeRecognizer {
    enum class Shape(val title: String, val hint: String) {
        CIRCLE("Círculo", "Observa si el contorno se cierra sin esquinas."),
        SQUARE("Cuadrado", "Busca cuatro lados de longitud similar y cuatro esquinas."),
        TRIANGLE("Triángulo", "Busca tres lados que se unen en tres vértices."),
        CROSS("Cruz", "Observa dos segmentos que se cruzan cerca del centro.")
    }
    data class Point(val x: Double, val y: Double)
    private fun distance(a: Point, b: Point) = hypot(a.x - b.x, a.y - b.y)
    private fun normalize(points: List<Point>): List<Point> {
        val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
        val span = max(maxX-minX, maxY-minY)
        if (span <= 0.0) return emptyList()
        return points.map { Point((it.x-(minX+maxX)/2)/span, (it.y-(minY+maxY)/2)/span) }
    }
    private fun line(a: Point, b: Point) = (0..24).map { i ->
        val t = i / 24.0
        Point(a.x+(b.x-a.x)*t, a.y+(b.y-a.y)*t)
    }
    private fun polygon(vararg vertices: Point) = vertices.indices.flatMap { i ->
        line(vertices[i], vertices[(i+1)%vertices.size])
    }
    private val templates = mapOf(
        Shape.CIRCLE to (0 until 96).map { i -> Point(.5*cos(i*2*PI/96), .5*sin(i*2*PI/96)) },
        Shape.SQUARE to polygon(Point(-.5,-.5),Point(.5,-.5),Point(.5,.5),Point(-.5,.5)),
        Shape.TRIANGLE to polygon(Point(0.0,-sqrt(3.0)/4),Point(.5,sqrt(3.0)/4),Point(-.5,sqrt(3.0)/4)),
        Shape.CROSS to (line(Point(-.5,0.0),Point(.5,0.0))+line(Point(0.0,-.5),Point(0.0,.5)))
    )
    private fun rotated(points: List<Point>, angle: Double) = normalize(points.map {
        Point(it.x*cos(angle)-it.y*sin(angle),it.x*sin(angle)+it.y*cos(angle))
    })
    private val variants by lazy {
        templates.mapValues { (_, points) -> (0 until 12).map { rotated(points, it*PI/6) } }
    }
    private fun meanNearest(a: List<Point>, b: List<Point>): Double =
        a.sumOf { p -> b.minOf { q -> distance(p,q) } } / a.size

    /** Recognizes only a single outline, abstains for ambiguous or incomplete input. */
    fun recognize(mask: BooleanArray, width: Int, height: Int): Shape? {
        if (width !in 8..96 || height !in 8..96 || mask.size != width*height) return null
        val ink = mask.indices.filter { mask[it] }
        if (ink.size < 16 || ink.size > mask.size/2) return null
        val points = ink.map { Point((it%width).toDouble(), (it/width).toDouble()) }
        if (min(points.maxOf { it.x }-points.minOf { it.x }, points.maxOf { it.y }-points.minOf { it.y }) < 8) return null
        val all = normalize(points)
        val sampled = if (all.size <= 384) all else (0 until 384).map { all[it*all.size/384] }
        val ranking = variants.map { (shape, forms) ->
            shape to forms.minOf { form -> (meanNearest(sampled,form)+meanNearest(form,sampled))/2 }
        }.sortedBy { it.second }
        val best = ranking.first()
        return if (best.second <= .072 && ranking[1].second-best.second >= .016) best.first else null
    }
}
