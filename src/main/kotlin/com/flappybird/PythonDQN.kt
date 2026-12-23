package com.flappybird

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.math.max

/**
 * Python'da eğittiğimiz DQN modelinin (4 -> 64 -> 64 -> 2) Kotlin karşılığı.
 *
 * Bu sınıf:
 * - export_flappy_weights.json içindeki ağırlıkları yükler
 * - Verilen state vektörü (4 float) için 2 aksiyonun Q-değerini hesaplar
 * - En yüksek Q'ya sahip aksiyonu döndürür
 *
 * Aksiyon indexleri, Python ortamıyla AYNI olmalı:
 *   0 = hiçbir şey yapma (no-op)
 *   1 = zıpla (jump)
 */
class PythonDQN(
    private val inputSize: Int,
    private val hidden1Size: Int,
    private val hidden2Size: Int,
    private val outputSize: Int,
    private val w1: Array<FloatArray>, // [hidden1, input]
    private val b1: FloatArray,        // [hidden1]
    private val w2: Array<FloatArray>, // [hidden2, hidden1]
    private val b2: FloatArray,        // [hidden2]
    private val w3: Array<FloatArray>, // [output, hidden2]
    private val b3: FloatArray         // [output]
) {
    init {
        require(outputSize == 2) { "Beklenen outputSize=2, ama: $outputSize" }
    }

    /**
     * Tek bir forward pass: state -> Q değerleri.
     */
    fun forward(state: FloatArray): FloatArray {
        require(state.size == inputSize) { "Beklenen input size=$inputSize, ama: ${state.size}" }

        // Layer 1: input -> hidden1
        val h1 = FloatArray(hidden1Size)
        for (i in 0 until hidden1Size) {
            var sum = b1[i]
            val wi = w1[i]
            for (j in 0 until inputSize) {
                sum += wi[j] * state[j]
            }
            h1[i] = relu(sum)
        }

        // Layer 2: hidden1 -> hidden2
        val h2 = FloatArray(hidden2Size)
        for (i in 0 until hidden2Size) {
            var sum = b2[i]
            val wi = w2[i]
            for (j in 0 until hidden1Size) {
                sum += wi[j] * h1[j]
            }
            h2[i] = relu(sum)
        }

        // Output: hidden2 -> output (Q-values)
        val out = FloatArray(outputSize)
        for (i in 0 until outputSize) {
            var sum = b3[i]
            val wi = w3[i]
            for (j in 0 until hidden2Size) {
                sum += wi[j] * h2[j]
            }
            out[i] = sum
        }

        return out
    }

    fun predictAction(state: FloatArray): Int {
        val q = forward(state)
        // q[0] -> action 0 (no-op), q[1] -> action 1 (jump)
        return if (q[1] > q[0]) 1 else 0
    }

    private fun relu(x: Float): Float = max(0f, x)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * assets/export_flappy_weights.json dosyasından ağırlıkları okuyup PythonDQN oluşturur.
         */
        fun loadFromAssets(context: Context, assetName: String = "export_flappy_weights.json"): PythonDQN {
            // Assets listesini kontrol et
            val assetList = try {
                context.assets.list("")?.toList() ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            android.util.Log.d("PythonDQN", "Assets klasöründeki dosyalar: $assetList")
            
            if (!assetList.contains(assetName)) {
                throw IllegalStateException("Asset '$assetName' bulunamadı. Mevcut dosyalar: $assetList")
            }
            
            val jsonString = try {
                context.assets.open(assetName).bufferedReader().use { it.readText() }
            } catch (e: Exception) {
                throw IllegalStateException("Asset '$assetName' okunamadı: ${e.message}", e)
            }
            
            val data = try {
                android.util.Log.d("PythonDQN", "JSON string uzunluğu: ${jsonString.length}")
                android.util.Log.d("PythonDQN", "JSON ilk 200 karakter: ${jsonString.take(200)}")
                json.decodeFromString<PythonDqnExport>(jsonString)
            } catch (e: Exception) {
                android.util.Log.e("PythonDQN", "JSON parse hatası detayı", e)
                throw IllegalStateException("JSON parse hatası: ${e.message}\n${e.stackTraceToString()}", e)
            }

            val w1 = Array(data.hidden1_size) { i ->
                FloatArray(data.input_size) { j -> data.w1[i][j].toFloat() }
            }
            val b1 = FloatArray(data.hidden1_size) { i -> data.b1[i].toFloat() }

            val w2 = Array(data.hidden2_size) { i ->
                FloatArray(data.hidden1_size) { j -> data.w2[i][j].toFloat() }
            }
            val b2 = FloatArray(data.hidden2_size) { i -> data.b2[i].toFloat() }

            val w3 = Array(data.output_size) { i ->
                FloatArray(data.hidden2_size) { j -> data.w3[i][j].toFloat() }
            }
            val b3 = FloatArray(data.output_size) { i -> data.b3[i].toFloat() }

            return PythonDQN(
                inputSize = data.input_size,
                hidden1Size = data.hidden1_size,
                hidden2Size = data.hidden2_size,
                outputSize = data.output_size,
                w1 = w1,
                b1 = b1,
                w2 = w2,
                b2 = b2,
                w3 = w3,
                b3 = b3
            )
        }
    }
}

@Serializable
data class PythonDqnExport(
    val input_size: Int,
    val hidden1_size: Int,
    val hidden2_size: Int,
    val output_size: Int,
    val w1: List<List<Double>>,
    val b1: List<Double>,
    val w2: List<List<Double>>,
    val b2: List<Double>,
    val w3: List<List<Double>>,
    val b3: List<Double>
)

