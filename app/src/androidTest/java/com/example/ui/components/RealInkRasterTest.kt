package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Real renderer test, not a synthetic mask. Detects cropped or incorrectly scaled ink. */
@RunWith(AndroidJUnit4::class)
class RealInkRasterTest {
    @Test fun downscaledStrokeLandsInExpectedRegionAndCanvasIsRestored() {
        val batch = MutableStrokeInputBatch()
        for (i in 0..20) batch.add(StrokeInput.create(120f+i*10f,200f,i*10L))
        val stroke = Stroke(Brush.createWithColorIntArgb(StockBrushes.marker(),Color.BLACK,16f,0.2f),batch)
        val bitmap = Bitmap.createBitmap(100,100,Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val initialSaveCount = canvas.saveCount
            drawScaledInk(canvas,0.25f,listOf(stroke),CanvasStrokeRenderer.create())
            val dark = (0 until 100).flatMap { y -> (0 until 100).mapNotNull { x ->
                if (Color.red(bitmap.getPixel(x,y)) < 180) x to y else null
            } }
            assertTrue("Scaled stroke missing",dark.isNotEmpty())
            assertTrue("Stroke not scaled to expected region",dark.all { (x,y) -> x in 20..90 && y in 40..60 })
            assertTrue("Stroke too short",dark.maxOf { it.first }-dark.minOf { it.first } >= 35)
            assertTrue("Canvas state leaked",canvas.saveCount == initialSaveCount)
        } finally { bitmap.recycle() }
    }
}
