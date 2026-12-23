package com.flappybird

import kotlin.math.exp
import kotlin.math.max
import kotlin.random.Random

class DQNAgent(
    val learningRate: Float = 0.0015f, // Eğitimi hızlandırmak için artırıldı
    val discountFactor: Float = 0.99f,
    val epsilon: Float = 1.0f,
    val epsilonDecay: Float = 0.998f, // Daha hızlı exploration sonu
    val epsilonMin: Float = 0.05f // Daha deterministik
) {
    private val qNetwork = DeepQNetwork()
    private val targetNetwork = DeepQNetwork() // Target Network eklendi
    private val replayBuffer = mutableListOf<Experience>()
    private val bufferSize = 20000
    private val batchSize = 32
    private val minBufferSize = 500 // Eğitimi hızlandırmak için azaltıldı
    private var trainingStep = 0
    private val targetUpdateFrequency = 200 // Target network her 200 adımda güncellenir
    private var currentEpsilon = epsilon
    
    data class Experience(
        val state: FloatArray,
        val action: Int,
        val reward: Float,
        val nextState: FloatArray,
        val done: Boolean
    )
    
    fun selectAction(state: FloatArray, training: Boolean = true, episode: Int = 0): Int {
        // İlk episode'da daha fazla exploration (zıplama ihtimali daha yüksek)
        if (training && episode == 0) {
            // İlk episode'da %80 ihtimalle random, %60 ihtimalle zıpla
            if (Random.nextFloat() < 0.8f) {
                return if (Random.nextFloat() < 0.6f) 0 else 1 // 0 = jump, 1 = no-op
            }
        }
        
        if (training && Random.nextFloat() < currentEpsilon) {
            return Random.nextInt(2) // Random action
        }
        return qNetwork.predict(state)
    }
    
    fun remember(state: FloatArray, action: Int, reward: Float, nextState: FloatArray, done: Boolean) {
        replayBuffer.add(Experience(state, action, reward, nextState, done))
        if (replayBuffer.size > bufferSize) {
            replayBuffer.removeAt(0)
        }
    }
    
    fun train() {
        // Warmup period
        if (replayBuffer.size < minBufferSize) return
        
        val batch = replayBuffer.shuffled().take(batchSize)
        
        for (experience in batch) {
            val currentQ = qNetwork.forward(experience.state)
            val targetQ = currentQ.copyOf()

            // Target Network ile DQN güncellemesi
            val nextQ = targetNetwork.forward(experience.nextState)
            val bestNext = max(nextQ[0], nextQ[1])

            targetQ[experience.action] =
                if (experience.done) experience.reward
                else experience.reward + discountFactor * bestNext
            
            qNetwork.trainOnSample(experience.state, targetQ, learningRate)
        }
        
        // Target network'ü periyodik olarak güncelle
        if (trainingStep % targetUpdateFrequency == 0) {
            targetNetwork.setWeights(qNetwork.getWeights())
        }
        
        currentEpsilon = max(epsilonMin, currentEpsilon * epsilonDecay)
        trainingStep++
    }
    
    fun getReward(state: GameState, action: Int, nextState: GameState, episode: Int = 0): Float {
        // Amaç: Boşluktan TEMİZ geçmeyi öğrenmek.
        //
        // Temel kurallar:
        // 1. Ölüm:              -1
        // 2. Boru geçme:        +2  (biraz daha güçlü ödül)
        // 3. Boruya yakınken:
        //    - Boşluk merkezine yakın kal:   küçük + ödül
        //    - Üst / alt kenarlara yaklaşma: küçük - ceza
        // 4. Boruya ÇOK yakınken (tam giriş):
        //    - Eğer zaten merkezdeysen ve JUMP atıp kendini köşeye atıyorsan: ekstra küçük ceza

        // 1) Ölüm cezası
        if (nextState.isGameOver) {
            return -1f
        }

        var reward = 0f

        // 2) Boru geçme bonusu (biraz daha yüksek)
        if (nextState.score > state.score) {
            reward += 2f
        }

        // 3) Boruya yakınken hizalanma shaping'i
        // Kuşun X pozisyonu oyun motorunda ~60f kabul ediliyor
        val birdX = 60f
        val nearestPipe = nextState.pipes
            .filter { it.x > birdX - 80f }           // kuşun hemen arkasındaki / önündeki borular
            .minByOrNull { kotlin.math.abs(it.x - birdX) }

        if (nearestPipe != null) {
            val pipeDistX = nearestPipe.x - birdX
            val horizontalDist = kotlin.math.abs(pipeDistX)

            // Sadece boruya nispeten yakınken shaping yap (ör. 0–180 px)
            if (horizontalDist < 180f) {
                val gapCenterY = (nearestPipe.topHeight + nearestPipe.bottomY) / 2f
                val gapHalf = nearestPipe.gap / 2f

                val nextDy = nextState.birdY - gapCenterY
                val absNextDy = kotlin.math.abs(nextDy)

                // 3.a) Merkeze yakın kalmayı ödüllendir
                when {
                    // Çok merkezde (gap'in %20'si içinde)
                    absNextDy < gapHalf * 0.2f -> {
                        reward += 0.05f
                    }
                    // Orta yakınlık (gap'in %40'ı içinde)
                    absNextDy < gapHalf * 0.4f -> {
                        reward += 0.02f
                    }
                    // Kenarlara yaklaşma (gap'in %70+'inde)
                    absNextDy > gapHalf * 0.7f -> {
                        reward -= 0.03f
                    }
                }

                // 4) Boruya GİRİŞ anında (tam boşluk önünde) gereksiz flap'i hafifçe cezalandır
                // ör: boruya 0–40 px kala
                if (horizontalDist < 40f) {
                    val prevDy = state.birdY - gapCenterY
                    val absPrevDy = kotlin.math.abs(prevDy)

                    // Önceki frame'de gayet merkezdeysen ama şimdi flap ile uzaklaşıyorsan
                    val wasWellCentered = absPrevDy < gapHalf * 0.3f
                    val movedFurtherFromCenter = absNextDy > absPrevDy + 2f // biraz tolerans

                    // Action: 0 = jump, 1 = no-op
                    if (wasWellCentered && movedFurtherFromCenter && action == 0) {
                        // Tam boşluktan geçecekken ekstra flap ile üst boruya çarpmayı azaltmak için
                        reward -= 0.05f
                    }
                }
            }
        }

        return reward
    }
    
    fun getModel(): DeepQNetwork = qNetwork
    fun setModel(model: DeepQNetwork) {
        qNetwork.setWeights(model.getWeights())
        targetNetwork.setWeights(model.getWeights()) // Target network'ü de güncelle
    }
    
    fun resetEpsilon() {
        currentEpsilon = epsilonMin // Model oynarken deterministik olsun (epsilonMin kullan)
    }
    
    fun setEpsilon(value: Float) {
        currentEpsilon = value.coerceIn(epsilonMin, epsilon)
    }
}

