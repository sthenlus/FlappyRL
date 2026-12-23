package com.flappybird

data class GameState(
    val birdY: Float,
    val birdVelocity: Float,
    val pipes: List<Pipe>,
    val score: Int,
    val isGameOver: Boolean,
    val isStarted: Boolean
)

data class Pipe(
    val x: Float,
    val topHeight: Float,
    val bottomY: Float,
    val gap: Float = 200f
)

data class Bird(
    // Python env_flappy.py ile hizalı başlangıç değerleri
    var x: Float = 60f,
    var y: Float = 256f,
    var velocity: Float = 0f,
    val radius: Float = 12f
)

