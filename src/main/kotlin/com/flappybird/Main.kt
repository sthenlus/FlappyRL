package com.flappybird

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun App() {
    var screen by remember { mutableStateOf<Screen>(Screen.Menu) }
    var selectedModel by remember { mutableStateOf<String?>(null) }
    var gameEngine by remember { mutableStateOf(GameEngine()) }
    var agent by remember { mutableStateOf<DQNAgent?>(null) }
    var isTraining by remember { mutableStateOf(false) }
    var trainingScore by remember { mutableStateOf(0) }
    var bestScore by remember { mutableStateOf(0) }
    
    when (screen) {
        is Screen.Menu -> {
            MenuScreen(
                onStartGame = { 
                    gameEngine = GameEngine()
                    agent = null
                    screen = Screen.Game(false)
                },
                onSelectModel = { modelName ->
                    selectedModel = modelName
                    val savedModel = ModelManager.loadModel(modelName)
                    if (savedModel != null) {
                        val newAgent = DQNAgent()
                        val model = DeepQNetwork()
                        ModelManager.applyModelToNetwork(model, savedModel)
                        newAgent.setModel(model)
                        newAgent.resetEpsilon() // Epsilon'u sıfırla (deterministik oyun için)
                        agent = newAgent
                        bestScore = savedModel.bestScore
                        gameEngine = GameEngine()
                        screen = Screen.Game(true)
                    }
                },
                onStartTraining = {
                    gameEngine = GameEngine()
                    agent = DQNAgent()
                    isTraining = true
                    trainingScore = 0
                    screen = Screen.Training
                },
                onStartPythonAI = { assetName ->
                    // PythonDQN sadece GameScreen içinde assets'ten yüklenecek
                    gameEngine = GameEngine()
                    agent = null // Python modeli kullanılacak
                    selectedModel = assetName // Python model dosya adını sakla
                    screen = Screen.Game(true)
                }
            )
        }
        is Screen.Game -> {
            val pythonAsset = if (agent == null) {
                val model = selectedModel
                if (model != null && model.startsWith("export_flappy_weights")) {
                    model
                } else {
                    "export_flappy_weights.json" // Varsayılan (eski model)
                }
            } else {
                "export_flappy_weights.json" // Kotlin modeli kullanılıyor
            }
            
            GameScreen(
                gameEngine = gameEngine,
                agent = agent,
                isAutoPlay = (screen as Screen.Game).isAutoPlay,
                pythonModelAssetName = pythonAsset,
                onGameOver = { finalScore ->
                    screen = Screen.GameOver(finalScore, (screen as Screen.Game).isAutoPlay)
                },
                onBackToMenu = {
                    screen = Screen.Menu
                }
            )
        }
        is Screen.GameOver -> {
            GameOverScreen(
                score = (screen as Screen.GameOver).score,
                isAutoPlay = (screen as Screen.GameOver).isAutoPlay,
                onRestart = {
                    gameEngine = GameEngine()
                    screen = Screen.Game(agent != null)
                },
                onMenu = {
                    screen = Screen.Menu
                }
            )
        }
        is Screen.Training -> {
            TrainingScreen(
                gameEngine = gameEngine,
                agent = agent!!,
                onScoreUpdate = { score ->
                    trainingScore = score
                    if (score > bestScore) bestScore = score
                },
                onBackToMenu = {
                    isTraining = false
                    screen = Screen.Menu
                }
            )
        }
    }
}

sealed class Screen {
    object Menu : Screen()
    data class Game(val isAutoPlay: Boolean) : Screen()
    data class GameOver(val score: Int, val isAutoPlay: Boolean) : Screen()
    object Training : Screen()
}

