package com.flappybird

import kotlin.math.max
import kotlin.random.Random

/**
 * Sadeleştirilmiş DQN: 1 gizli katman, 16 nöron.
 * Amaç: Öğrenme var mı yok mu net görebilmek.
 */
class DeepQNetwork(
    val inputSize: Int = 6,
    val hiddenSize: Int = 16,
    val outputSize: Int = 2 // 0: jump, 1: no action
) {
    private var weights1 = Array(inputSize) { FloatArray(hiddenSize) }
    private var bias1 = FloatArray(hiddenSize)
    private var weights2 = Array(hiddenSize) { FloatArray(outputSize) }
    private var bias2 = FloatArray(outputSize)
    
    init {
        initializeWeights()
    }
    
    private fun initializeWeights() {
        // Basit Xavier benzeri başlangıç
        val scale1 = kotlin.math.sqrt(2.0 / (inputSize + hiddenSize)).toFloat()
        val scale2 = kotlin.math.sqrt(2.0 / (hiddenSize + outputSize)).toFloat()
        
        for (i in weights1.indices) {
            for (j in weights1[i].indices) {
                weights1[i][j] = (Random.nextFloat() * 2f - 1f) * scale1
            }
        }
        for (i in bias1.indices) {
            bias1[i] = 0f
        }
        
        for (i in weights2.indices) {
            for (j in weights2[i].indices) {
                weights2[i][j] = (Random.nextFloat() * 2f - 1f) * scale2
            }
        }
        for (i in bias2.indices) {
            bias2[i] = 0f
        }
    }
    
    private fun relu(x: Float): Float = max(0f, x)
    
    /**
     * İleri besleme: verilen input için Q-değerlerini döndürür.
     */
    fun forward(input: FloatArray): FloatArray {
        val (_, output) = forwardWithHidden(input)
        return output
    }

    /**
     * Eğitim için hem gizli katmanı hem de çıkışı döndürür.
     */
    private fun forwardWithHidden(input: FloatArray): Pair<FloatArray, FloatArray> {
        // Gizli katman
        val hidden = FloatArray(hiddenSize)
        for (i in 0 until hiddenSize) {
            var sum = bias1[i]
            for (j in 0 until inputSize) {
                sum += input[j] * weights1[j][i]
            }
            hidden[i] = relu(sum)
        }

        // Çıkış katmanı (Q-değerleri)
        val output = FloatArray(outputSize)
        for (i in 0 until outputSize) {
            var sum = bias2[i]
            for (j in 0 until hiddenSize) {
                sum += hidden[j] * weights2[j][i]
            }
            output[i] = sum
        }

        return hidden to output
    }
    
    fun predict(state: FloatArray): Int {
        val qValues = forward(state)
        return if (qValues[0] > qValues[1]) 0 else 1
    }

    /**
     * Tek bir örnek üzerinde basit backpropagation ile ağırlıkları günceller.
     * loss = 1/2 * Σ (y_i - target_i)^2
     */
    fun trainOnSample(state: FloatArray, targetQ: FloatArray, learningRate: Float) {
        // 1) Forward
        val (hidden, output) = forwardWithHidden(state)

        // 2) dL/dy = (y - t)
        val dLoss_dOutput = FloatArray(outputSize)
        for (i in 0 until outputSize) {
            dLoss_dOutput[i] = output[i] - targetQ[i]
        }

        // 3) Çıkış katmanı gradyanları
        val dLoss_dWeights2 = Array(hiddenSize) { FloatArray(outputSize) }
        val dLoss_dBias2 = FloatArray(outputSize)
        for (i in 0 until outputSize) {
            dLoss_dBias2[i] = dLoss_dOutput[i]
            for (j in 0 until hiddenSize) {
                dLoss_dWeights2[j][i] = hidden[j] * dLoss_dOutput[i]
            }
        }

        // 4) Gizli katman gradyanları
        val dLoss_dHidden = FloatArray(hiddenSize)
        for (j in 0 until hiddenSize) {
            var sum = 0f
            for (i in 0 until outputSize) {
                sum += weights2[j][i] * dLoss_dOutput[i]
            }
            dLoss_dHidden[j] = if (hidden[j] > 0f) sum else 0f
        }

        val dLoss_dWeights1 = Array(inputSize) { FloatArray(hiddenSize) }
        val dLoss_dBias1 = FloatArray(hiddenSize)
        for (j in 0 until hiddenSize) {
            dLoss_dBias1[j] = dLoss_dHidden[j]
            for (k in 0 until inputSize) {
                dLoss_dWeights1[k][j] = state[k] * dLoss_dHidden[j]
            }
        }

        // 5) Ağırlıkları güncelle (gradient descent)
        for (i in 0 until outputSize) {
            bias2[i] -= learningRate * dLoss_dBias2[i]
            for (j in 0 until hiddenSize) {
                weights2[j][i] -= learningRate * dLoss_dWeights2[j][i]
            }
        }

        for (j in 0 until hiddenSize) {
            bias1[j] -= learningRate * dLoss_dBias1[j]
            for (k in 0 until inputSize) {
                weights1[k][j] -= learningRate * dLoss_dWeights1[k][j]
            }
        }
    }
    
    fun getWeights(): NetworkWeights {
        return NetworkWeights(
            weights1 = weights1.map { it.toList() },
            bias1 = bias1.toList(),
            weights2 = weights2.map { it.toList() },
            bias2 = bias2.toList()
        )
    }
    
    fun setWeights(weights: NetworkWeights) {
        for (i in weights1.indices) {
            weights1[i] = weights.weights1[i].toFloatArray()
        }
        bias1 = weights.bias1.toFloatArray()
        for (i in weights2.indices) {
            weights2[i] = weights.weights2[i].toFloatArray()
        }
        bias2 = weights.bias2.toFloatArray()
    }
    
    fun copy(): DeepQNetwork {
        val copy = DeepQNetwork(inputSize, hiddenSize, outputSize)
        copy.setWeights(this.getWeights())
        return copy
    }
}

data class NetworkWeights(
    val weights1: List<List<Float>>,
    val bias1: List<Float>,
    val weights2: List<List<Float>>,
    val bias2: List<Float>
)

