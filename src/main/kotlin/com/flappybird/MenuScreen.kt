package com.flappybird

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MenuScreen(
    key: Any? = null,
    onStartGame: () -> Unit,
    onSelectModel: (String) -> Unit,
    onStartTraining: () -> Unit,
    onStartPythonAI: (String) -> Unit  // Python model dosya adını al
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var pythonModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var showModelDialog by remember { mutableStateOf(false) }
    
    // Models listesini yükle - her ekran görünür olduğunda yenile
    LaunchedEffect(key) {
        // Kısa bir gecikme ile dosya sisteminin güncellenmesini bekle
        kotlinx.coroutines.delay(100)
        models = ModelManager.listModels()
        
        // Python modellerini assets klasöründen bul
        pythonModels = try {
            context.assets.list("")?.filter { 
                it.startsWith("export_flappy_weights") && it.endsWith(".json")
            }?.sorted() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // Dialog açıldığında da yenile
    LaunchedEffect(showModelDialog) {
        if (showModelDialog) {
            // Kısa bir gecikme ile dosya sisteminin güncellenmesini bekle
            kotlinx.coroutines.delay(200)
            models = ModelManager.listModels()
            
            // Python modellerini yenile
            pythonModels = try {
                context.assets.list("")?.filter { 
                    it.startsWith("export_flappy_weights") && it.endsWith(".json")
                }?.sorted() ?: emptyList()
            } catch (e: Exception) {
                emptyList()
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Başlık
            Text(
                text = "🐦 Flappy Bird",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                style = MaterialTheme.typography.displayLarge
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Reinforcement Learning",
                fontSize = 24.sp,
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.titleMedium
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            // Butonlar
            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .width(300.dp)
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                )
            ) {
                Text(
                    text = "🎮 Manuel Oyna",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = { showModelDialog = true },
                modifier = Modifier
                    .width(300.dp)
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3)
                )
            ) {
                Text(
                    text = "🤖 AI ile Oyna",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = onStartTraining,
                modifier = Modifier
                    .width(300.dp)
                    .height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF9800)
                )
            ) {
                Text(
                    text = "🎓 Model Eğit",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
        }
    }
    
    if (showModelDialog) {
        ModelSelectionDialog(
            models = models,
            pythonModels = pythonModels,
            onDismiss = { showModelDialog = false },
            onSelect = { modelName ->
                // Python modeli "__PYTHON_" ile başlıyorsa
                if (modelName.startsWith("__PYTHON_")) {
                    val assetName = modelName.removePrefix("__PYTHON_")
                    onStartPythonAI(assetName)
                } else {
                    onSelectModel(modelName)
                }
                showModelDialog = false
            },
            onDelete = { modelName ->
                // Python modeli silinemez
                if (!modelName.startsWith("__PYTHON_")) {
                    ModelManager.deleteModel(modelName)
                    // Model listesini yenile
                    models = ModelManager.listModels()
                }
            }
        )
    }
}

@Composable
fun ModelSelectionDialog(
    models: List<String>,
    pythonModels: List<String>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Model Seç",
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Tüm modelleri birleştir (Python + Kotlin)
                val allModels = mutableListOf<Pair<String, Boolean>>() // (name, isPython)
                
                // Python modelleri ekle
                pythonModels.forEach { assetName ->
                    allModels.add(Pair("__PYTHON_$assetName", true))
                }
                
                // Kotlin modelleri ekle
                models.forEach { modelName ->
                    allModels.add(Pair(modelName, false))
                }
                
                if (allModels.isEmpty()) {
                    Text(
                        text = "Henüz eğitilmiş model yok",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(8.dp)
                    )
                } else {
                    allModels.forEach { (modelName, isPython) ->
                        if (isPython) {
                            // Python modeli
                            val assetName = modelName.removePrefix("__PYTHON_")
                            val displayName = when {
                                assetName.contains("multi_pipe") -> "DQN Model (Çoklu Boru)"
                                assetName == "export_flappy_weights.json" -> "DQN Model"
                                else -> "DQN Model (${assetName.removePrefix("export_flappy_weights_").removeSuffix(".json")})"
                            }
                            
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFE3F2FD)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                        .clickable { onSelect(modelName) },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = displayName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                        // Dil bilgisi yok, sadece model adı
                                    }
                                }
                            }
                        } else {
                            // Kotlin modeli
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFE3F2FD)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSelect(modelName) }
                                    ) {
                                        Text(
                                            text = modelName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { showDeleteConfirm = modelName },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Text(
                                            text = "🗑️",
                                            fontSize = 20.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
    
    // Silme onay dialogu
    if (showDeleteConfirm != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = {
                Text(
                    text = "Modeli Sil",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("'${showDeleteConfirm}' modelini silmek istediğinize emin misiniz?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(showDeleteConfirm!!)
                        showDeleteConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F)
                    )
                ) {
                    Text("Sil", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("İptal")
                }
            }
        )
    }
}

