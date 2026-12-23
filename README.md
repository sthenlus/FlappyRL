# 🐦 Flappy Bird - Reinforcement Learning

Deep Q-Learning ile kendi kendine oynamayı öğrenen bir Flappy Bird uygulaması. Android için Kotlin ve Jetpack Compose ile yazıldı.

Projede iki ayrı DQN var:

| | Kotlin DQN | Python DQN |
|---|---|---|
| **Kod** | `DeepQNetwork.kt`, `DQNAgent.kt` | `fb-python/` |
| **Yöntem** | Sıfırdan yazıldı, ML kütüphanesi kullanmıyor | Stable-Baselines3 (PyTorch) ve Gymnasium |
| **Ağ** | 6 → 16 → 2 | 4 → 64 → 64 → 2 |
| **Eğitim** | Uygulamanın içinde, telefonda | Bilgisayarda, 500.000 adım |
| **Telefonda çalışması** | Doğrudan | Ağırlıklar JSON'a aktarılır, `PythonDQN.kt` hesaplar |

## 📊 Sonuç

500.000 adım eğitilen Python modeli, eğitim ortamında (`env_flappy.py`) keşif kapalıyken 200 bölüm oynatıldı. Her bölüm 100 boruda durduruldu. Model 200 bölümün 199'unda 100 boruya ulaştı.

## ✨ Özellikler

- 🎮 **Manuel Oyun Modu**: Ekrana dokunarak oynayabilirsiniz
- 🤖 **AI Oyun Modu**: Hazır Python modellerini veya kendi eğittiğiniz modelleri izleyebilirsiniz
- 🎓 **Model Eğitimi**: Kotlin DQN'i telefonda canlı olarak eğitebilirsiniz
- 💾 **Model Yönetimi**: Eğittiğiniz modelleri kaydedebilir, yükleyebilir ve silebilirsiniz

## 🚀 Kurulum

### Gereksinimler

- Android Studio
- JDK 17
- Android SDK 34
- Android 7.0 (API 24) veya üzeri bir telefon ya da emülatör

### Android Studio'da Çalıştırma

1. Repoyu klonlayın: `git clone https://github.com/sthenlus/FlappyRL.git`
2. Android Studio'da **File → Open** ile klasörü açın
3. Gradle sync'in bitmesini bekleyin
4. Telefonu veya emülatörü seçip **Run** butonuna basın

### Terminalden Derleme

`local.properties.example` dosyasını `local.properties` adıyla kopyalayın ve `sdk.dir` satırına kendi Android SDK yolunuzu yazın. Sonra:

```bash
# Windows
gradlew.bat assembleDebug

# Linux / Mac
./gradlew assembleDebug
```

APK, `build/outputs/apk/debug/` klasöründe oluşur.

## 📖 Kullanım

### Manuel Oyun

Ana menüden **🎮 Manuel Oyna**'yı seçin ve kuşu zıplatmak için ekrana dokunun.

### AI ile Oyun

1. Ana menüden **🤖 AI ile Oyna**'yı seçin
2. Listeden bir model seçin:
   - **DQN Model (Çoklu Boru)**: 500.000 adım eğitilen asıl model
   - **DQN Model**: 200.000 adım eğitilen ilk sürüm. Oyunun şimdiki hâlinde zayıf kalıyor
   - Kendi eğittiğiniz modeller

### Model Eğitimi

1. Ana menüden **🎓 Model Eğit**'i seçin
2. Mevcut skoru, son 100 bölümün ortalamasını ve en iyi skoru ekrandan takip edin
3. Durdurmak için sağ üstteki **✕** butonuna basın, modele bir isim verip kaydedin

Model en az bir boru geçtiyse her 500 bölümde bir otomatik olarak da kaydedilir. Kaydedilen modeller "AI ile Oyna" listesinde görünür.

## 🧠 Deep Q-Learning

### Kotlin DQN

**Durum (6 değer):** kuşun yüksekliği, hızı, en yakın boruya uzaklığı, boşluğun merkezine göre konumu, üst boruya uzaklığı, alt boruya uzaklığı

**Aksiyonlar:** `0` zıpla, `1` bir şey yapma

**Ödüller:**

| Durum | Ödül |
|---|---|
| Boru geçme | +2 |
| Ölüm | -1 |
| Boruya yakınken boşluğun merkezinde kalma | +0,02 veya +0,05 |
| Boruya yakınken kenarlara yaklaşma | -0,03 |
| Boruya girerken gereksiz zıplama | -0,05 |

**Eğitim:** Backpropagation elle yazıldı. Experience replay, target network ve epsilon-greedy keşif kullanılıyor. Ayarlar `DQNAgent.kt` içinde:

| Ayar | Değer |
|---|---|
| `learningRate` | 0,0015 |
| `discountFactor` | 0,99 |
| `epsilon` | 1,0'dan 0,05'e, her adımda × 0,998 |
| `bufferSize` | 20.000 |
| `batchSize` | 32 |
| `targetUpdateFrequency` | 200 adım |

### Python DQN

**Durum (4 değer):** kuşun yüksekliği, hızı, en yakın boruya uzaklığı, boşluğun merkezine göre konumu

**Aksiyonlar:** `0` bir şey yapma, `1` zıpla (Kotlin DQN'in tersi)

**Ödüller:** her adımda +0,01, boru geçince +1, çarpınca -1

Fizik değerleri `GameEngine.kt` ile aynı, bu yüzden bilgisayarda eğitilen model uygulamada da kullanılabiliyor. Eğitim ve aktarma adımları için [README_TRAINING.md](fb-python/README_TRAINING.md) ve [README_EXPORT.md](fb-python/README_EXPORT.md) dosyalarına bakın.

## 📁 Proje Yapısı

```
src/main/
├── assets/                  # Python'dan aktarılan ağırlıklar (JSON)
└── kotlin/com/flappybird/
    ├── MainActivity.kt      # Android giriş noktası
    ├── Main.kt              # Ekranlar arası geçiş
    ├── GameEngine.kt        # Oyun mekaniği ve fizik
    ├── GameState.kt         # Oyun durumu veri yapıları
    ├── DeepQNetwork.kt      # Sıfırdan yazılan sinir ağı ve backpropagation
    ├── DQNAgent.kt          # DQN ajanı: replay, target network, ödüller
    ├── PythonDQN.kt         # Python modelini Kotlin'de çalıştırma
    ├── HeadlessTrainer.kt   # Arayüzsüz eğitim döngüsü
    ├── ModelManager.kt      # Model kaydetme ve yükleme
    ├── MenuScreen.kt        # Ana menü ve model seçimi
    ├── GameScreen.kt        # Oyun ekranı
    ├── TrainingScreen.kt    # Eğitim ekranı
    └── GameOverScreen.kt    # Oyun bitiş ekranı

fb-python/
├── env_flappy.py            # Gymnasium ortamı
├── train_dqn.py             # Eğitim (Stable-Baselines3)
├── export_weights.py        # Ağırlıkları JSON'a aktarma
└── *.zip                    # Eğitilmiş modeller
```

## 🛠️ Teknolojiler

- **Uygulama**: Kotlin, Jetpack Compose, Kotlinx Serialization
- **Eğitim**: Python, Stable-Baselines3, PyTorch, Gymnasium

## 📄 Lisans

Bu proje eğitim amaçlıdır.
