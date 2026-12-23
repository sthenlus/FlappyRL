package com.flappybird

import kotlin.random.Random

// Boru veri yapısı (internal)
private data class PipeData(
    var x: Float,
    var gapY: Float,  // boşluğun merkezi
    var passed: Boolean = false
)

class GameEngine {
    // Python env_flappy.py ile daha uyumlu fizik ve boyutlar
    private val gravity = 0.6f
    private val jumpForce = -9f          // Python: jump_vel = -9.0
    private val pipeWidth = 52f         // Python: pipe_w = 52
    private val pipeGap = 180f          // Artırıldı: daha kolay geçiş için
    private val pipeSpeed = 2.5f        // Azaltıldı: modelin ayak uydurması için
    private var screenHeight = 512f
    private var screenWidth = 288f
    private val maxFallSpeed = 10f      // Python: max_fall_speed = 10.0

    var bird = Bird()
    var pipes = mutableListOf<Pipe>()
    var score = 0
    var isGameOver = false
    var isStarted = false

    // Çoklu boru sistemi (en fazla 3 boru ekranda)
    private val pipeList = mutableListOf<PipeData>()
    private val maxPipesOnScreen = 3
    private val pipeSpacing = 700f  // Artırıldı: daha smooth geçiş için
    
    fun setScreenHeight(height: Float) {
        screenHeight = height
    }
    
    fun setScreenWidth(width: Float) {
        screenWidth = width
    }

    fun reset() {
        bird = Bird()
        bird.x = 60f
        bird.y = screenHeight / 2f // Python: screen_h / 2
        bird.velocity = 0f
        pipes.clear()
        pipeList.clear()
        score = 0
        isGameOver = false
        isStarted = false
        // İlk boruyu spawn et
        if (screenWidth > 0f && screenHeight > 0f) {
            spawnPipe()
        }
    }

    private fun spawnPipe() {
        // Ekran boyutları kontrolü
        val w = if (screenWidth > 0f) screenWidth else 288f
        val h = if (screenHeight > 0f) screenHeight else 512f
        
        val groundY = h - 80f
        val pipeMinY = 60f
        val pipeMaxY = groundY - pipeGap - 60f
        val centerY = h / 2f  // Ekran merkezi

        // Yeni borunun x pozisyonu: son borudan pipeSpacing mesafe uzakta
        val spawnX = if (pipeList.isEmpty()) {
            w + 40f  // İlk boru
        } else {
            pipeList.last().x + pipeSpacing
        }

        // Gap merkezini daha rastgele ve farklı konumlarda ayarla
        val gapCenter = if (pipeList.isEmpty()) {
            // İlk boru: ekran merkezine yakın
            centerY + (kotlin.random.Random.nextFloat() - 0.5f) * 120f  // ±60 piksel varyasyon
        } else {
            // Sonraki borular: önceki boruya göre daha az smooth, daha rastgele
            val lastGapY = pipeList.last().gapY
            // Önceki boruya göre ±150 piksel aralığında daha geniş varyasyon
            val randomOffset = (kotlin.random.Random.nextFloat() - 0.5f) * 300f
            // Bazen tamamen farklı bir yere de atla (daha az smooth)
            val shouldJump = kotlin.random.Random.nextFloat() < 0.4f  // %40 ihtimalle tamamen rastgele
            if (shouldJump) {
                // Tamamen rastgele pozisyon (smooth değil)
                (pipeMinY + pipeGap / 2f) + kotlin.random.Random.nextFloat() * (pipeMaxY - pipeMinY)
            } else {
                // Önceki boruya göre ama daha geniş aralıkta
                (lastGapY + randomOffset).coerceIn(pipeMinY + pipeGap / 2f, pipeMaxY + pipeGap / 2f)
            }
        }
        
        pipeList.add(PipeData(x = spawnX, gapY = gapCenter, passed = false))
    }
    
    fun start() {
        isStarted = true
    }
    
    fun jump() {
        if (!isGameOver && isStarted) {
            bird.velocity = jumpForce
        }
    }
    
    fun update() {
        if (!isStarted || isGameOver) return

        // --- Kuş fiziği (Python step ile uyumlu) ---
        bird.velocity += gravity
        // Hızı clamp et
        if (bird.velocity < -10f) bird.velocity = -10f
        if (bird.velocity > maxFallSpeed) bird.velocity = maxFallSpeed
        bird.y += bird.velocity

        // --- Boru hareketi ---
        // Tüm boruları hareket ettir
        pipeList.forEach { it.x -= pipeSpeed }

        // Skor ve pipe geçme kontrolü
        pipeList.forEach { pipe ->
            if (!pipe.passed && pipe.x + pipeWidth < bird.x) {
                pipe.passed = true
                score++
            }
        }

        // Ekrandan çıkan boruları kaldır (geçilmiş olsun olmasın)
        pipeList.removeAll { it.x + pipeWidth < -50f }  // Biraz tolerans ile kaldır

        // Ekranda yeterli boru yoksa yeni boru spawn et
        val pipesOnScreen = pipeList.count { it.x + pipeWidth > 0f }
        if (pipesOnScreen < maxPipesOnScreen) {
            spawnPipe()
        }

        // Render için pipes listesini güncelle
        pipes.clear()
        pipeList.forEach { pipeData ->
            val topHeight = pipeData.gapY - pipeGap / 2f
            val bottomY = pipeData.gapY + pipeGap / 2f
            pipes.add(
                Pipe(
                    x = pipeData.x,
                    topHeight = topHeight,
                    bottomY = bottomY,
                    gap = pipeGap
                )
            )
        }

        // Çarpışma kontrolü
        if (checkCollisionsPythonLike()) {
            isGameOver = true
        }
    }

    // Çoklu boru ile çarpışma kontrolü
    private fun checkCollisionsPythonLike(): Boolean {
        val groundY = screenHeight - 80f

        // Yer veya tavan - kuşun radius'unu hesaba kat
        val birdR = bird.radius
        if (bird.y - birdR <= 0f || bird.y + birdR >= groundY) {
            return true
        }

        // Tüm borularla çarpışma kontrolü
        val birdX = bird.x

        for (pipeData in pipeList) {
            val gapTop = pipeData.gapY - pipeGap / 2f
            val gapBottom = pipeData.gapY + pipeGap / 2f
            
            // Kuş boruyla yatay olarak çakışıyor mu?
            if (birdX + birdR > pipeData.x && birdX - birdR < pipeData.x + pipeWidth) {
                // Kuşun üst veya alt kenarı gap dışındaysa çarpışma
                // (sadece merkez değil, radius'u da kontrol et)
                if (bird.y - birdR < gapTop || bird.y + birdR > gapBottom) {
                    return true
                }
            }
        }
        return false
    }
    
    fun getState(): GameState {
        return GameState(
            birdY = bird.y,
            birdVelocity = bird.velocity,
            pipes = pipes.toList(),
            score = score,
            isGameOver = isGameOver,
            isStarted = isStarted
        )
    }
    
    // AI için state vektörü - iyileştirilmiş (boru çarpmalarını önlemek için)
    fun getStateVector(): FloatArray {
        val state = FloatArray(6) // 5'ten 6'ya çıkarıldı
        state[0] = bird.y / screenHeight // normalize edilmiş y pozisyonu
        state[1] = bird.velocity / 20f // normalize edilmiş hız
        
        // En yakın boruyu bul (önündeki ilk boru)
        val nearestPipe = pipes.filter { it.x > bird.x - 50f }.minByOrNull { it.x - bird.x }
        if (nearestPipe != null && nearestPipe.x > bird.x - 300f) {
            // Mesafe normalize (0-1 arası)
            val distance = (nearestPipe.x - bird.x) / screenWidth
            state[2] = distance.coerceIn(0f, 1f)
            
            // Boşluk merkezine göre pozisyon
            val gapCenter = (nearestPipe.topHeight + nearestPipe.bottomY) / 2f
            val relativeY = (gapCenter - bird.y) / screenHeight
            state[3] = relativeY.coerceIn(-1f, 1f)
            
            // Üst boru mesafesi (daha detaylı)
            val topDistance = (nearestPipe.topHeight - bird.y) / screenHeight
            state[4] = topDistance.coerceIn(-1f, 1f)
            
            // Alt boru mesafesi (YENİ - alt boruya çarpmayı önlemek için)
            val bottomDistance = (bird.y - nearestPipe.bottomY) / screenHeight
            state[5] = bottomDistance.coerceIn(-1f, 1f)
        } else {
            // Boru yoksa güvenli değerler
            state[2] = 1f // Uzakta
            state[3] = 0f // Merkezde
            state[4] = 0.5f // Güvenli mesafe (üst)
            state[5] = 0.5f // Güvenli mesafe (alt)
        }
        
        return state
    }

    /**
     * Python env_flappy.py'deki gözlem formatına benzer 4 boyutlu state:
     * [bird_y_norm, bird_vel_norm, pipe_dx_norm, gap_dy_norm]
     * 
     * ÖNEMLİ: Python ortamında sabit ekran boyutları kullanılıyor (288x512),
     * bu yüzden state normalizasyonunda da bu sabit değerleri kullanmalıyız.
     */
    fun getPythonStateVector(): FloatArray {
        val state = FloatArray(4)
        
        // Python env_flappy.py'deki sabit değerler
        val PYTHON_SCREEN_W = 288f
        val PYTHON_SCREEN_H = 512f

        // 0: kuşun yüksekliği [0, 1] - Python screen_h ile normalize et
        state[0] = (bird.y / PYTHON_SCREEN_H).coerceIn(0f, 1f)

        // 1: hız [-1, 1] normalize
        state[1] = (bird.velocity / maxFallSpeed).coerceIn(-1f, 1f)

        // 2: boruya yatay mesafe [0, 1] - Python screen_w ile normalize et
        // En yakın boruyu bul - SADECE henüz geçilmemiş borulara bak
        val birdR = bird.radius
        
        // Önce kuşun içinde olduğu boruyu bul
        val currentPipe = pipeList.firstOrNull { 
            bird.x - birdR < it.x + pipeWidth && bird.x + birdR > it.x
        }
        
        // Eğer kuş bir borunun içindeyse, o boruya bak
        // Değilse, en yakın gelecek boruya bak
        val nearestPipe = currentPipe ?: pipeList
            .filter { 
                // Sadece henüz geçilmemiş borular (kuşun önündeki borular)
                bird.x - birdR < it.x + pipeWidth
            }
            .minByOrNull { 
                it.x - bird.x // Mesafeye göre
            }
        
        if (nearestPipe != null) {
            // Python gibi: dx negatif olabilir ama 0.0'a clamp et
            val dx = (nearestPipe.x - bird.x) / PYTHON_SCREEN_W
            state[2] = dx.coerceIn(0f, 1f)

            // 3: boşluk merkezine göre göreceli yükseklik [-1, 1] - Python screen_h/2 ile normalize et
            val dy = (nearestPipe.gapY - bird.y) / (PYTHON_SCREEN_H / 2f)
            state[3] = dy.coerceIn(-1f, 1f)
        } else {
            // Boru yoksa güvenli default değerler (Python gibi)
            state[2] = 1f  // Uzakta (yeni boru gelecek)
            state[3] = 0f  // Merkezde (güvenli pozisyon)
        }

        return state
    }
}

