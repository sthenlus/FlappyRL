package com.example.flappyr

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import kotlin.random.Random

class Pipe(
    startX: Float,
    screenHeight: Int,
    previousGapCenter: Float?,
    difficulty: Float
) {
    var passed = false
    var x = startX
    val width = 120f
    val gap = 300f

    val topHeight: Float
    val bottomY: Float

    private val speed = 6f

    init {
        val minCenter = 200f
        val maxCenter = screenHeight - 200f

        val dynamic = difficulty.coerceAtMost(80f)

        val gapCenter = if (previousGapCenter == null) {
            (minCenter + maxCenter) / 2f
        } else {
            val minShift = 120f + dynamic
            val maxShift = 320f + dynamic

            val direction = if (Random.nextBoolean()) 1 else -1
            val shift = Random.nextFloat() * (maxShift - minShift) + minShift

            (previousGapCenter + direction * shift)
                .coerceIn(minCenter, maxCenter)
        }

        topHeight = gapCenter - gap / 2f
        bottomY = gapCenter + gap / 2f

    }

    fun update() {
        x -= speed
    }

    fun isOffScreen(): Boolean {
        return x + width < 0
    }

    fun draw(canvas: Canvas, paint: Paint) {
        paint.color = Color.GREEN

        canvas.drawRect(
            x,
            0f,
            x + width,
            topHeight,
            paint
        )

        canvas.drawRect(
            x,
            bottomY,
            x + width,
            canvas.height.toFloat(),
            paint
        )
    }


    fun getTopRect(): android.graphics.RectF {
        return android.graphics.RectF(
            x,
            0f,
            x + width,
            topHeight
        )
    }

    fun getBottomRect(canvasHeight: Float): android.graphics.RectF {
        return android.graphics.RectF(
            x,
            bottomY,
            x + width,
            canvasHeight
        )
    }

}
