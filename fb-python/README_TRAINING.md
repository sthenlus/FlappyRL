# Çoklu Boru Sistemi ile Model Eğitimi

Bu klasörde çoklu boru sistemini destekleyen yeni bir model eğitebilirsiniz.

## Özellikler

- **Çoklu Boru Sistemi**: En fazla 3 boru ekranda, 600 piksel aralıkla
- **Kotlin ile Uyumlu**: Python environment Kotlin GameEngine ile tam uyumlu
- **Gelişmiş Eğitim**: 500k timestep ile daha iyi öğrenme

## Eğitim Adımları

### 1. Eğitimi Başlat

```bash
cd fb-python
python train_dqn.py
```

Eğitim süresi: Yaklaşık 1-2 saat (CPU'da) veya 15-30 dakika (GPU'da)

### 2. Model Değerlendirmesi

Eğitim sonunda otomatik olarak 20 episode test edilir ve özet gösterilir:
- Ortalama skor
- En iyi skor
- En kötü skor

### 3. Modeli Export Et

```bash
python export_weights.py
```

Bu komut:
- `flappy_dqn_model` modelini yükler
- Ağırlıkları `../src/main/assets/export_flappy_weights.json` dosyasına yazar
- Android uygulamasında direkt kullanılabilir

### 4. Android'de Test Et

1. Android Studio'da uygulamayı çalıştır
2. Menüden "🤖 AI ile Oyna" butonuna tıkla
3. "🐍 Python DQN" modelini seç
4. Yeni modeli test et!

## Eğitim Parametreleri

- **Learning Rate**: 1e-4
- **Buffer Size**: 100,000
- **Batch Size**: 64
- **Gamma**: 0.99
- **Total Timesteps**: 500,000
- **Exploration**: 0.3 (30% exploration, 70% exploitation)

## İpuçları

- Eğitim sırasında TensorBoard logları `./logs_flappy` klasöründe oluşur
- Eğer model yeterince iyi öğrenmiyorsa, `total_timesteps`'i artırabilirsiniz
- Model dosyası `flappy_dqn_model.zip` olarak kaydedilir (SB3 formatı)

## Sorun Giderme

**Model yüklenemiyor hatası:**
- `export_weights.py` çalıştırdığınızdan emin olun
- `src/main/assets/export_flappy_weights.json` dosyasının var olduğunu kontrol edin

**Model çok kötü performans gösteriyor:**
- Eğitim süresini artırın (total_timesteps)
- Exploration fraction'ı artırın (daha fazla keşif)
- Buffer size'ı artırın

