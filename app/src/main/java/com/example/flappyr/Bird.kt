package com.example.flappyr

import android.graphics.Canvas
import android.graphics.Paint

class Bird {

    var x = 200f
    var y = 500f
    var velocity = 0f

    private val gravity = 1.2f
    private val flapForce = -18f
    private val radius = 30f

    fun reset(startY: Float) {
        y = startY
        velocity = 0f
    }

    fun update(screenHeight: Int) {
        velocity += gravity
        y += velocity

        // üst sınır
        if (y < 0f) {
            y = 0f
            velocity = 0f
        }

        // zemin
        if (y > screenHeight - 30f) {
            reset(500f)
        }
    }





    fun flap() {
        velocity = flapForce
    }

    fun draw(canvas: Canvas, paint: Paint) {
        paint.color = android.graphics.Color.YELLOW
        canvas.drawCircle(x, y, radius, paint)
    }


    fun getRect(): android.graphics.RectF {
        return android.graphics.RectF(
            x - 30f,
            y - 30f,
            x + 30f,
            y + 30f
        )
    }

}
