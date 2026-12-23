package com.flappybird

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import java.io.File

@Serializable
data class SavedModel(
    val weights: NetworkWeightsSerializable,
    val trainingSteps: Int,
    val bestScore: Int
)

@Serializable
data class NetworkWeightsSerializable(
    val weights1: List<List<Float>>,
    val bias1: List<Float>,
    val weights2: List<List<Float>>,
    val bias2: List<Float>
)

object ModelManager {
    private var modelsDir: File? = null
    private var desktopModelsDir: File? = null
    
    fun initialize(context: android.content.Context) {
        modelsDir = File(context.filesDir, "models")
        if (modelsDir != null && !modelsDir!!.exists()) {
            modelsDir!!.mkdirs()
        }
        
        // Desktop'taki modelleri de kontrol et
        desktopModelsDir = File("models")
        android.util.Log.d("ModelManager", "Android models dizini: ${modelsDir?.absolutePath}")
        android.util.Log.d("ModelManager", "Desktop models dizini: ${desktopModelsDir?.absolutePath}")
    }
    
    private fun ensureInitialized() {
        if (modelsDir == null) {
            // Fallback for desktop
            modelsDir = File("models")
            if (!modelsDir!!.exists()) {
                modelsDir!!.mkdirs()
            }
        }
    }
    
    // Hem Android hem desktop modellerini listele
    private fun getAllModelDirs(): List<File> {
        val dirs = mutableListOf<File>()
        
        if (modelsDir != null && modelsDir!!.exists()) {
            dirs.add(modelsDir!!)
        }
        
        if (desktopModelsDir != null && desktopModelsDir!!.exists()) {
            dirs.add(desktopModelsDir!!)
        }
        
        return dirs
    }
    
    fun saveModel(model: DeepQNetwork, trainingSteps: Int, bestScore: Int, name: String) {
        ensureInitialized()
        val dir = modelsDir ?: return
        
        try {
            val weights = model.getWeights()
            val serializable = NetworkWeightsSerializable(
                weights1 = weights.weights1,
                bias1 = weights.bias1,
                weights2 = weights.weights2,
                bias2 = weights.bias2
            )
            
            val savedModel = SavedModel(serializable, trainingSteps, bestScore)
            val json = Json.encodeToString(savedModel)
            
            val file = File(dir, "$name.json")
            file.writeText(json)
            
            // Android'de dosya yazma işleminin tamamlandığından emin ol
            android.util.Log.d("ModelManager", "Model kaydedildi: ${file.absolutePath}, Boyut: ${file.length()} bytes")
        } catch (e: Exception) {
            android.util.Log.e("ModelManager", "Model kaydetme hatası: ${e.message}", e)
        }
    }
    
    fun loadModel(name: String): SavedModel? {
        ensureInitialized()
        
        // Önce Android dizininde ara, sonra desktop dizininde
        val dirsToCheck = listOfNotNull(modelsDir, desktopModelsDir)
        
        for (dir in dirsToCheck) {
            val file = File(dir, "$name.json")
            android.util.Log.d("ModelManager", "Model yükleniyor: ${file.absolutePath}, Var mı: ${file.exists()}")
            
            if (file.exists()) {
                return try {
                    val json = file.readText()
                    android.util.Log.d("ModelManager", "Model yüklendi: ${file.name}, Boyut: ${json.length} karakter, Konum: ${file.absolutePath}")
                    Json.decodeFromString<SavedModel>(json)
                } catch (e: Exception) {
                    android.util.Log.e("ModelManager", "Model yükleme hatası: ${e.message}", e)
                    null
                }
            }
        }
        
        android.util.Log.w("ModelManager", "Model dosyası hiçbir dizinde bulunamadı: $name")
        return null
    }
    
    fun listModels(): List<String> {
        ensureInitialized()
        
        return try {
            val allDirs = getAllModelDirs()
            val allModels = mutableSetOf<String>()
            
            for (dir in allDirs) {
                android.util.Log.d("ModelManager", "Models dizini kontrol ediliyor: ${dir.absolutePath}")
                
                if (!dir.exists()) {
                    android.util.Log.d("ModelManager", "Models dizini yok: ${dir.absolutePath}")
                    continue
                }
                
                val files = dir.listFiles()
                android.util.Log.d("ModelManager", "Models dizini: ${dir.absolutePath}, Dosya sayısı: ${files?.size ?: 0}")
                
                files
                    ?.filter { it.extension == "json" }
                    ?.forEach { 
                        android.util.Log.d("ModelManager", "Model bulundu: ${it.name} (${it.absolutePath})")
                        allModels.add(it.nameWithoutExtension)
                    }
            }
            
            android.util.Log.d("ModelManager", "Toplam model sayısı: ${allModels.size}")
            allModels.toList().sorted()
        } catch (e: Exception) {
            android.util.Log.e("ModelManager", "Model listeleme hatası: ${e.message}", e)
            emptyList()
        }
    }
    
    fun deleteModel(name: String) {
        ensureInitialized()
        val dir = modelsDir ?: return
        
        val file = File(dir, "$name.json")
        if (file.exists()) {
            file.delete()
        }
    }
    
    fun applyModelToNetwork(model: DeepQNetwork, savedModel: SavedModel) {
        val weights = NetworkWeights(
            weights1 = savedModel.weights.weights1,
            bias1 = savedModel.weights.bias1,
            weights2 = savedModel.weights.weights2,
            bias2 = savedModel.weights.bias2
        )
        model.setWeights(weights)
    }
}

