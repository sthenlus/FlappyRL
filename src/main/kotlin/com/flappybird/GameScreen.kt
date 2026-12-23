package com.flappybird

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    gameEngine: GameEngine,
    agent: DQNAgent?,
    isAutoPlay: Boolean,
    pythonModelAssetName: String = "export_flappy_weights.json",
    onGameOver: (Int) -> Unit,
    onBackToMenu: () -> Unit
) {
    val context = LocalContext.current
    // Python modelini sadece auto-play modunda ve Kotlin agent YOKSA yükle
    val pythonDqn by remember(isAutoPlay, pythonModelAssetName, agent) {
        mutableStateOf(
            if (isAutoPlay && agent == null) {
                try {
                    PythonDQN.loadFromAssets(context, pythonModelAssetName)
                } catch (e: Exception) {
                    android.util.Log.e("PythonDQN", "Model yükleme hatası: $pythonModelAssetName", e)
                    e.printStackTrace()
                    null
                }
            } else {
                null
            }
        )
    }
    
    var loadError by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(isAutoPlay, pythonModelAssetName, agent) {
        if (isAutoPlay && agent == null && pythonDqn == null) {
            try {
                // Tekrar dene ve hatayı yakala
                PythonDQN.loadFromAssets(context, pythonModelAssetName)
            } catch (e: Exception) {
                loadError = e.message ?: e.toString()
                android.util.Log.e("PythonDQN", "Model yükleme hatası: ${loadError} (Asset: $pythonModelAssetName)", e)
            }
        }
    }

    var gameState by remember { mutableStateOf(gameEngine.getState()) }
    var hasStarted by remember { mutableStateOf(false) }
    var isReset by remember { mutableStateOf(false) }
    var debugInfo by remember { mutableStateOf("") }
    
    LaunchedEffect(Unit) {
        // Model yüklenip yüklenmediğini kontrol et
        if (isAutoPlay) {
            android.util.Log.d("PythonDQN", "Model yükleniyor... pythonDqn=${pythonDqn != null}")
        }
        
        // Oyunu otomatik başlat (hem manuel hem AI modunda)
        if (!gameState.isStarted) {
            gameEngine.start()
            hasStarted = true
            // Manuel oyunda ilk jump'ı da yap
            if (!isAutoPlay) {
                delay(100) // Kısa bir gecikme ile başlat
                gameEngine.jump()
            }
        }
        
        while (true) {
            delay(16) // ~60 FPS
            
            if (isAutoPlay && gameState.isStarted && !gameState.isGameOver) {
                // Önce Kotlin'de eğitilmiş agent varsa onu kullan, yoksa Python modeline düş
                if (agent != null) {
                    val stateVector = gameEngine.getStateVector()
                    val action = agent.selectAction(stateVector, training = false)
                    // DQNAgent'ta 0 = jump, 1 = no-op
                    if (action == 0) {
                        gameEngine.jump()
                    }
                } else if (pythonDqn != null) {
                    val stateVector = gameEngine.getPythonStateVector()
                    val qValues = pythonDqn!!.forward(stateVector)
                    val action = pythonDqn!!.predictAction(stateVector)
                    
                    // Debug: Her 500ms'de bir güncelle
                    val currentTime = System.currentTimeMillis()
                    if (debugInfo.isEmpty() || currentTime % 500 < 100) {
                        val birdY = gameEngine.bird.y
                        val birdVel = gameEngine.bird.velocity
                        val nearestPipe = gameState.pipes.firstOrNull()
                        
                        debugInfo = "State: [%.3f, %.3f, %.3f, %.3f]\nQ: [%.3f, %.3f] → Action: $action\nBird: y=%.1f vel=%.1f\nPipe: x=%.1f gap=%.1f"
                            .format(
                                stateVector[0], stateVector[1], stateVector[2], stateVector[3],
                                qValues[0], qValues[1],
                                birdY, birdVel,
                                nearestPipe?.x ?: 0f, 
                                if (nearestPipe != null) (nearestPipe.bottomY - nearestPipe.topHeight) else 0f
                            )
                        android.util.Log.d("PythonDQN", debugInfo)
                    }
                    
                    // Python env_flappy.py ile aynı:
                    // 0 = no-op, 1 = jump
                    if (action == 1) {
                        gameEngine.jump()
                    }
                }
            }
            
            // Oyunu update et (her zaman)
            gameEngine.update()
            gameState = gameEngine.getState()
            
            if (gameState.isGameOver) {
                delay(500)
                onGameOver(gameState.score)
                return@LaunchedEffect
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF87CEEB),
                        Color(0xFF98D8E8)
                    )
                )
            )
            .then(
                if (!isAutoPlay) {
                    Modifier
                        .pointerInput(Unit) {
                            detectTapGestures {
                                // Manuel oyunda dokunuşlarda jump yap
                                gameEngine.jump()
                            }
                        }
                } else {
                    Modifier
                }
            )
    ) {
        // Oyun canvas'ı
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            // Ekran boyutlarını ayarla (oyun alanını biraz kısalt)
            val usableHeight = size.height * 0.88f
            val topOffset = (size.height - usableHeight) / 2f
            val screenHeight = usableHeight
            val screenWidth = size.width
            gameEngine.setScreenHeight(screenHeight)
            gameEngine.setScreenWidth(screenWidth)
            
            // İlk frame'de reset et (ekran boyutları set edildikten sonra)
            if (!isReset) {
                gameEngine.reset()
                isReset = true
            }
            
            // Arka plan (gökyüzü)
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
            
            // Borular - daha kalın ve görsel olarak iyileştirilmiş
            val pipeWidth = 100f // GameEngine'deki pipeWidth ile eşleşmeli
            gameState.pipes.forEach { pipe ->
                // Üst boru
                drawRect(
                    color = Color(0xFF228B22),
                    topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset),
                    size = androidx.compose.ui.geometry.Size(pipeWidth, pipe.topHeight)
                )
                // Üst boru kenarlık (daha kalın)
                drawRect(
                    color = Color(0xFF006400),
                    topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset),
                    size = androidx.compose.ui.geometry.Size(pipeWidth, pipe.topHeight),
                    style = Stroke(width = 4f)
                )
                // Üst boru highlight (gölge efekti)
                drawRect(
                    color = Color(0xFF32CD32).copy(alpha = 0.3f),
                    topLeft = androidx.compose.ui.geometry.Offset(pipe.x + 5f, topOffset + 5f),
                    size = androidx.compose.ui.geometry.Size(pipeWidth - 10f, pipe.topHeight - 5f)
                )
                
                // Alt boru
                drawRect(
                    color = Color(0xFF228B22),
                    topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset + pipe.bottomY),
                    size = androidx.compose.ui.geometry.Size(pipeWidth, screenHeight - pipe.bottomY)
                )
                // Alt boru kenarlık (daha kalın)
                drawRect(
                    color = Color(0xFF006400),
                    topLeft = androidx.compose.ui.geometry.Offset(pipe.x, topOffset + pipe.bottomY),
                    size = androidx.compose.ui.geometry.Size(pipeWidth, screenHeight - pipe.bottomY),
                    style = Stroke(width = 4f)
                )
                // Alt boru highlight (gölge efekti)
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
                // Kuş gözü
                drawCircle(
                    color = Color.Black,
                    radius = 5f,
                    center = androidx.compose.ui.geometry.Offset(bird.x + 8f, topOffset + bird.y - 5f)
                )
                // Kuş gagası
                val beakPath = Path().apply {
                    moveTo(bird.x + bird.radius, topOffset + bird.y)
                    lineTo(bird.x + bird.radius + 10f, topOffset + bird.y - 3f)
                    lineTo(bird.x + bird.radius + 10f, topOffset + bird.y + 3f)
                    close()
                }
                drawPath(beakPath, color = Color(0xFFFF8C00))
            }
        }
        
        // UI Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = if (isAutoPlay) 60.dp else 0.dp), // Sağda buton için yer bırak
                horizontalArrangement = Arrangement.Start
            ) {
                // Skor
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White.copy(alpha = 0.9f)
                    )
                ) {
                    Text(
                        text = "Skor: ${gameState.score}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp),
                        color = Color.Black
                    )
                }
                
                if (isAutoPlay) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF2196F3).copy(alpha = 0.9f)
                        )
                    ) {
                        Text(
                            text = "🤖 AI Oynuyor",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp),
                            color = Color.White
                        )
                    }
                }
            }
            
            // Debug bilgisi (gizli - ihtiyaç olursa açılabilir)
            // if (isAutoPlay && debugInfo.isNotEmpty()) {
            //     Spacer(modifier = Modifier.height(8.dp))
            //     Card(
            //         colors = CardDefaults.cardColors(
            //             containerColor = Color.Black.copy(alpha = 0.8f)
            //         ),
            //         modifier = Modifier.fillMaxWidth()
            //     ) {
            //         Text(
            //             text = debugInfo,
            //             fontSize = 9.sp,
            //             modifier = Modifier.padding(6.dp),
            //             color = Color.White,
            //             fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            //             lineHeight = 12.sp
            //         )
            //     }
            // }
            
            // Sadece Python modeli kullanılacaksa ve yüklenememişse hata göster
            if (isAutoPlay && agent == null && pythonDqn == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Red.copy(alpha = 0.9f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "⚠️ Model yüklenemedi!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (loadError != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = loadError!!,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Sadece AI oynarken başlangıç mesajı göster
            if (!gameState.isStarted && isAutoPlay) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White.copy(alpha = 0.95f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "AI Hazırlanıyor...",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
        
        // Geri butonu - sağ üste taşındı (çarpı işareti)
        IconButton(
            onClick = onBackToMenu,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(48.dp)
        ) {
            Text("✕", fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

