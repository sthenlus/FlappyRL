package com.flappybird

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.max

/**
 * PC'de, UI OLMADAN, çok daha hızlı eğitim için basit bir trainer.
 * Bunu Android Studio'dan normal bir Kotlin `main` fonksiyonu olarak çalıştırabilirsin.
 */
fun main() {
    println("[HeadlessTrainer] Başlıyor...")

    // Oyun ve ajan
    val gameEngine = GameEngine()
    val agent = DQNAgent()

    // Ekran boyutlarını sabitle (yaklaşık TrainingScreen'deki gibi)
    val screenWidth = 800f
    val screenHeight = 800f * 0.88f
    gameEngine.setScreenWidth(screenWidth)
    gameEngine.setScreenHeight(screenHeight)

    // Eğitim parametreleri
    val totalEpisodes = 3000
    var bestScore = 0
    var sumScore = 0
    var sumScoreLast100 = 0
    val last100 = ArrayDeque<Int>()

    // Model kayıt klasörü
    val modelsDir = File("models_headless")
    if (!modelsDir.exists()) modelsDir.mkdirs()

    val json = Json { prettyPrint = true }

    for (episode in 1..totalEpisodes) {
        // Episode başı reset
        gameEngine.reset()
        gameEngine.setScreenWidth(screenWidth)
        gameEngine.setScreenHeight(screenHeight)
        gameEngine.start()

        var steps = 0
        val maxSteps = 5000 // Bir episode'un çok uzamamasını sağla

        while (!gameEngine.isGameOver && steps < maxSteps) {
            val stateVector = gameEngine.getStateVector()
            val action = agent.selectAction(stateVector, training = true)
            if (action == 0) {
                gameEngine.jump()
            }

            val prevState = gameEngine.getState()
            gameEngine.update()
            val gameState = gameEngine.getState()

            val reward = agent.getReward(prevState, action, gameState, episode)
            val nextStateVector = if (gameState.isGameOver) {
                FloatArray(6)
            } else {
                gameEngine.getStateVector()
            }

            agent.remember(stateVector, action, reward, nextStateVector, gameState.isGameOver)
            agent.train()

            steps++
        }

        val score = gameEngine.score
        bestScore = max(bestScore, score)
        sumScore += score

        // Son 100 episode ortalaması
        last100.addLast(score)
        sumScoreLast100 += score
        if (last100.size > 100) {
            val removed = last100.removeFirst()
            sumScoreLast100 -= removed
        }

        val avgAll = sumScore.toDouble() / episode.toDouble()
        val avg100 = if (last100.isNotEmpty()) sumScoreLast100.toDouble() / last100.size.toDouble() else 0.0

        if (episode % 50 == 0 || episode == 1) {
            println("[HeadlessTrainer] Ep=$episode | Score=$score | Best=$bestScore | AvgAll=%.2f | Avg100=%.2f".format(avgAll, avg100))

            // Basit Q-before / Q-after testi (sadece log için)
            if (episode % 100 == 0 && agentReplaySize(agent) > 0) {
                logQUpdate(agent)
            }
        }

        // Her 500 episode'da bir model kaydet
        if (episode % 500 == 0 && bestScore > 0) {
            try {
                val weights = agent.getModel().getWeights()
                // Mevcut ModelManager'daki yapıya benzer bir serializable struct kullan
                val serializable = NetworkWeightsSerializable(
                    weights1 = weights.weights1,
                    bias1 = weights.bias1,
                    weights2 = weights.weights2,
                    bias2 = weights.bias2
                )

                val modelJson = json.encodeToString(serializable)
                val fileName = "headless_ep_${episode}_best_${bestScore}.json"
                val outFile = File(modelsDir, fileName)
                outFile.writeText(modelJson)

                println("[HeadlessTrainer] Model kaydedildi: ${outFile.absolutePath}")
            } catch (e: Exception) {
                println("[HeadlessTrainer] Model kaydetme hatası: ${e.message}")
            }
        }
    }

    println("[HeadlessTrainer] Eğitim bitti. Toplam episode: $totalEpisodes, En iyi skor: $bestScore")
}

// Ajanın replay buffer boyutunu almak için küçük yardımcı (reflection ile kaba hack, debug amaçlı)
private fun agentReplaySize(agent: DQNAgent): Int {
    return try {
        val field = DQNAgent::class.java.getDeclaredField("replayBuffer")
        field.isAccessible = true
        val buf = field.get(agent) as MutableList<*>
        buf.size
    } catch (e: Exception) {
        0
    }
}

// Q-before / Q-after farkını logla
private fun logQUpdate(agent: DQNAgent) {
    try {
        val fieldBuffer = DQNAgent::class.java.getDeclaredField("replayBuffer")
        fieldBuffer.isAccessible = true
        val buffer = fieldBuffer.get(agent) as MutableList<DQNAgent.Experience>
        if (buffer.isEmpty()) return

        val sample = buffer.random()

        val qNetField = DQNAgent::class.java.getDeclaredField("qNetwork")
        qNetField.isAccessible = true
        val net = qNetField.get(agent) as DeepQNetwork

        val before = net.forward(sample.state)

        // Hedef Q'yu ajan train'inde kullandığımızla aynı şekilde hesapla
        val currentQ = net.forward(sample.state)
        val nextQ = net.forward(sample.nextState)
        val targetQ = currentQ.copyOf()
        val bestNext = max(nextQ[0], nextQ[1])
        targetQ[sample.action] =
            if (sample.done) sample.reward
            else sample.reward + 0.99f * bestNext

        net.trainOnSample(sample.state, targetQ, 0.001f)

        val after = net.forward(sample.state)

        println("[QDebug] before=${before.contentToString()} after=${after.contentToString()}")
    } catch (e: Exception) {
        println("[QDebug] hata: ${e.message}")
    }
}
