package com.example.flappyr

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView


class GameView(context: Context) : SurfaceView(context), Runnable, SurfaceHolder.Callback {
    private var screenWidth = 0
    private var screenHeight = 0
    private var pipeSpawnTimer = 0L
    private val pipeSpawnInterval = 2000L // ms
    private var isGameOver = false
    private var lastGapCenter: Float? = null
    private var score = 0
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 64f
        isAntiAlias = true
    }

    private var thread: Thread? = null
    private var isRunning = false

    private val surfaceHolder: SurfaceHolder = getHolder()
    private val paint = Paint()

    private val bird = Bird()
    private val pipes = mutableListOf<Pipe>()

    init {
        paint.color = Color.BLACK
        surfaceHolder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        screenWidth = width
        screenHeight = height
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
    }


    private fun getState(): FloatArray {

        val birdY = bird.y
        val birdVelocity = bird.velocity

        // Bir sonraki boruyu bul
        val nextPipe = pipes
            .filter { it.x + it.width > bird.x }
            .minByOrNull { it.x }

        val nextPipeX = nextPipe?.let {
            (it.x - bird.x)
        } ?: screenWidth.toFloat()

        val nextGapCenter = nextPipe?.let {
            it.topHeight + it.gap / 2f
        } ?: (screenHeight / 2f)

        return floatArrayOf(
            birdY,
            birdVelocity,
            nextPipeX,
            nextGapCenter
        )
    }



    override fun run() {
        while (isRunning) {
            update()
            drawGame()
            sleep()
        }
    }

    private fun resetGame() {
        pipes.clear()
        bird.reset(500f)
        score = 0
        lastGapCenter = null
    }




    private fun update() {

        if (screenHeight > 0) {
            bird.update(screenHeight)
        }

        val currentTime = System.currentTimeMillis()

        // --- BORU SPAWN ---
        if (currentTime - pipeSpawnTimer > pipeSpawnInterval && screenWidth > 0) {

            val difficulty = score * 0.5f

            val pipe = Pipe(
                screenWidth.toFloat(),
                screenHeight,
                lastGapCenter,
                difficulty
            )

            lastGapCenter = pipe.topHeight + pipe.gap / 2f
            pipes.add(pipe)

            pipeSpawnTimer = currentTime
        }

        val birdRect = bird.getRect()
        val birdX = bird.x

        val iterator = pipes.iterator()
        while (iterator.hasNext()) {
            val pipe = iterator.next()
            pipe.update()

            val topRect = pipe.getTopRect()
            val bottomRect = pipe.getBottomRect(screenHeight.toFloat())

            // --- ÇARPIŞMA ---
            if (
                android.graphics.RectF.intersects(birdRect, topRect) ||
                android.graphics.RectF.intersects(birdRect, bottomRect)
            ) {
                resetGame()
                return
            }

            // --- SKOR ARTIRMA ---
            if (!pipe.passed && pipe.x + pipe.width < birdX) {
                pipe.passed = true
                score++
            }

            if (pipe.isOffScreen()) {
                iterator.remove()
            }
        }

        val state = getState()



    }





    private fun drawGame() {
        if (!surfaceHolder.surface.isValid) return

        val canvas: Canvas = surfaceHolder.lockCanvas()
        canvas.drawColor(Color.CYAN)

        bird.draw(canvas, paint)
        for (pipe in pipes) {
            pipe.draw(canvas, paint)
        }
        val text = "Score: $score"
        val width = scorePaint.measureText(text)

        canvas.drawText(
            text,
            (screenWidth - width) / 2f,
            80f,
            scorePaint
        )


        surfaceHolder.unlockCanvasAndPost(canvas)
    }


    private fun sleep() {
        try {
            Thread.sleep(16)
        } catch (e: Exception) {
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            bird.flap()
        }
        return true
    }

    fun resume() {
        isRunning = true
        thread = Thread(this)
        thread!!.start()
    }

    fun pause() {
        isRunning = false
        try {
            thread?.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }

    }
}
