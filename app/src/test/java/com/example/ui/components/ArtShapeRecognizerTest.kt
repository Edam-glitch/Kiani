package com.example.ui.components

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class ArtShapeRecognizerTest {
    private val n = 64
    private fun mask(predicate: (Double,Double)->Boolean) =
        BooleanArray(n*n) { i -> predicate((i%n-31.5)/24.0,(i/n-31.5)/24.0) }

    @Test fun recognizesFourSimpleOutlines() {
        val r = ArtShapeRecognizer
        assertEquals(ArtShapeRecognizer.Shape.CIRCLE, r.recognize(mask { x,y -> abs(hypot(x,y)-1.0)<.045 },n,n))
        assertEquals(ArtShapeRecognizer.Shape.SQUARE, r.recognize(mask { x,y -> abs(max(abs(x),abs(y))-1.0)<.045 },n,n))
        assertEquals(ArtShapeRecognizer.Shape.TRIANGLE, r.recognize(mask { x,y ->
            val bottom = abs(y-.866)<.045 && abs(x)<=1.0
            val edges = abs(abs(x)-(y+.866)/sqrt(3.0))<.045 && y in (-.866)..(.866)
            bottom || edges
        },n,n))
        assertEquals(ArtShapeRecognizer.Shape.CROSS, r.recognize(mask { x,y -> (abs(x)<.045 && abs(y)<=1.0)||(abs(y)<.045 && abs(x)<=1.0) },n,n))
    }

    @Test fun abstainsOnBlankLineFilledOrInvalidInput() {
        val r = ArtShapeRecognizer
        assertNull(r.recognize(BooleanArray(n*n),n,n))
        assertNull(r.recognize(mask { x,y -> abs(y)<.045 && abs(x)<=1.0 },n,n))
        assertNull(r.recognize(BooleanArray(n*n){true},n,n))
        assertNull(r.recognize(BooleanArray(2),n,n))
    }
}
