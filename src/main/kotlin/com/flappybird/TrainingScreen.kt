package com.flappybird

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TrainingScreen(
    gameEngine: GameEngine,
    agent: DQNAgent,
    onScoreUpdate: (Int) -> Unit,
    onBackToMenu: () -> Unit
) {
    var gameState by remember { mutableStateOf(gameEngine.getState()) }
    var episode by remember { mutableStateOf(0) }
    var bestScore by remember { mutableStateOf(0) }
    var averageScore by remember { mutableStateOf(0f) }
    var recentScores by remember { mutableStateOf(listOf<Int>()) }
    var isTraining by remember { mutableStateOf(true) }
    var modelName by remember { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        gameEngine.start()
        var frameCount = 0
        
        while (isTraining) {
            // Dengeli hız - hem görsel hem hız
            delay(8) // NORMAL HIZ! (Görsel smooth, yeterince hızlı)
            
            val stateVector = gameEngine.getStateVector()
            val action = agent.selectAction(stateVector, training = true, episode = episode)
            
            if (action == 0) {
                gameEngine.jump()
            }
            
            val prevState = gameState
            gameEngine.update()
            gameState = gameEngine.getState()
            
            val reward = agent.getReward(prevState, action, gameState, episode)
            val nextStateVector = if (gameState.isGameOver) {
                FloatArray(6) // Terminal state (6'ya güncellendi)
            } else {
                gameEngine.getStateVector()
            }
            
            agent.remember(stateVector, action, reward, nextStateVector, gameState.isGameOver)
            agent.train()
            
            if (gameState.score > bestScore) {
                bestScore = gameState.score
            }
            
            onScoreUpdate(gameState.score)
            
            if (gameState.isGameOver) {
                episode++
                
                // Son 100 episode'un ortalamasını hesapla
                recentScores = (recentScores + gameState.score).takeLast(100)
                if (recentScores.isNotEmpty()) {
                    averageScore = recentScores.average().toFloat()
                }
                
                // Otomatik kaydetme (her 500 episode'da bir)
                if (episode % 500 == 0 && bestScore > 0) {
                    ModelManager.saveModel(
                        agent.getModel(), 
                        episode, 
                        bestScore, 
                        "auto_save_episode_${episode}_score_${bestScore}"
                    )
                }
                
                delay(100) // Episode arası kısa pause
                gameEngine.reset()
                gameEngine.start()
                gameState = gameEngine.getState()
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1a1a2e),
                        Color(0xFF16213e)
                    )
                )
            )
    ) {
        // Oyun canvas'ı (GameScreen'deki gibi)
        GameCanvas(gameState, gameEngine)
        
        // Training UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFF9800).copy(alpha = 0.9f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "🚀 Hızlı Eğitim",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Episode: $episode",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        if (episode % 500 == 0 && episode > 0) {
                            Text(
                                text = "✅ Kaydedildi!",
                                fontSize = 12.sp,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                }
                
                IconButton(
                    onClick = {
                        isTraining = false
                        if (bestScore > 0) {
                            showSaveDialog = true
                        } else {
                            onBackToMenu()
                        }
                    }
                ) {
                    Text("✕", fontSize = 24.sp, color = Color.White)
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.95f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Mevcut",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = "${gameState.score}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Ortalama (100)",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = String.format("%.1f", averageScore),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2196F3)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "En İyi",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = "$bestScore",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                    
                    // İlerleme göstergesi
                    if (episode < 100) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "🔥 Warmup: Model ${if (episode < 32) "deneyim topluyor" else "öğrenmeye başladı"}",
                            fontSize = 12.sp,
                            color = if (episode < 32) Color(0xFFFF9800) else Color(0xFF4CAF50),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (bestScore < 5) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "📊 Model temel kontrolleri öğreniyor...",
                            fontSize = 12.sp,
                            color = Color(0xFF2196F3),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (bestScore < 10) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "🎯 İyi gelişim! Model strateji geliştiriyor...",
                            fontSize = 12.sp,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "⭐ Harika! Model artık ustalaşıyor!",
                            fontSize = 12.sp,
                            color = Color(0xFFFFD700),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
    
    if (showSaveDialog) {
        SaveModelDialog(
            bestScore = bestScore,
            episode = episode,
            onDismiss = { 
                showSaveDialog = false
                onBackToMenu() // İptal edildiğinde ana menüye dön
            },
            onSave = { name ->
                ModelManager.saveModel(agent.getModel(), episode, bestScore, name)
                showSaveDialog = false
                onBackToMenu()
            }
        )
    }
}

@Composable
fun GameCanvas(gameState: GameState, gameEngine: GameEngine) {
    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        // Ekran boyutlarını ayarla (oyun alanını biraz kısalt)
        val usableHeight = size.height * 0.88f
        val topOffset = (size.height - usableHeight) / 2f
        val screenHeight = usableHeight
        val screenWidth = size.width
        gameEngine.setScreenHeight(screenHeight)
        gameEngine.setScreenWidth(screenWidth)
        
        // Arka plan
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF87CEEB),
                    Color(0xFF98D8E8)
                )
            )
        )
        
        // Üst toprak (ekranın üst sınırından çim çizgisine kadar)
        drawRect(
            color = Color(0xFF8B4513),
            topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
            size = androidx.compose.ui.geometry.Size(size.width, topOffset)
        )
        
        // Üst çim (boşluk göze batmasın diye)
        drawRect(
            color = Color(0xFF228B22),
            topLeft = androidx.compose.ui.geometry.Offset(0f, topOffset),
            size = androidx.compose.ui.geometry.Size(size.width, 10f)
        )
        
        // Alt çim
        val groundTop = topOffset + screenHeight - 50f
        drawRect(
            color = Color(0xFF228B22),
            topLeft = androidx.compose.ui.geometry.Offset(0f, groundTop),
            size = androidx.compose.ui.geometry.Size(size.width, 10f)
        )
        
        // Alt toprak (çim çizgisinden ekranın alt sınırına kadar)
        drawRect(
            color = Color(0xFF8B4513),
            topLeft = androidx.compose.ui.geometry.Offset(0f, groundTop + 10f),
            size = androidx.compose.ui.geometry.Size(size.width, size.height - (groundTop + 10f))
        )
        
        // Borular (GameEngine ile aynı görsel ayarlar)
        val pipeWidth = 100f
        gameState.pipes.forEach { pipe ->
            drawRect(
                color = Color(0xFF228B22),
                topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset),
                size = androidx.compose.ui.geometry.Size(pipeWidth, pipe.topHeight)
            )
            drawRect(
                color = Color(0xFF006400),
                topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset),
                size = androidx.compose.ui.geometry.Size(pipeWidth, pipe.topHeight),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
            drawRect(
                color = Color(0xFF32CD32).copy(alpha = 0.3f),
                topLeft = androidx.compose.ui.geometry.Offset(pipe.x + 5f, topOffset + 5f),
                size = androidx.compose.ui.geometry.Size(pipeWidth - 10f, pipe.topHeight - 5f)
            )
            
            drawRect(
                color = Color(0xFF228B22),
                topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset + pipe.bottomY),
                size = androidx.compose.ui.geometry.Size(pipeWidth, screenHeight - pipe.bottomY)
            )
            drawRect(
                color = Color(0xFF006400),
                topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset + pipe.bottomY),
                size = androidx.compose.ui.geometry.Size(pipeWidth, screenHeight - pipe.bottomY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
            drawRect(
                color = Color(0xFF32CD32).copy(alpha = 0.3f),
                topLeft = androidx.compose.ui.geometry.Offset(pipe.x + 5f, topOffset + pipe.bottomY + 5f),
                size = androidx.compose.ui.geometry.Size(pipeWidth - 10f, screenHeight - pipe.bottomY - 5f)
            )
        }
        
        // Kuş
        if (gameState.isStarted) {
            val bird = gameEngine.bird
            drawCircle(
                color = Color(0xFFFFD700),
                radius = bird.radius,
                center = androidx.compose.ui.geometry.Offset(bird.x, topOffset + bird.y)
            )
            drawCircle(
                color = Color.Black,
                radius = 5f,
                center = androidx.compose.ui.geometry.Offset(bird.x + 8f, topOffset + bird.y - 5f)
            )
        }
    }
}

@Composable
fun SaveModelDialog(
    bestScore: Int,
    episode: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var modelName by remember { mutableStateOf("model_${System.currentTimeMillis()}") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Modeli Kaydet",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text("En İyi Skor: $bestScore")
                Text("Episode: $episode")
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Model Adı") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(modelName) }) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

