# Çoklu Boru Sistemi ile Model Eğitimi

Bu klasörde çoklu boru sistemini destekleyen yeni bir model eğitebilirsiniz.

## Özellikler

- **Çoklu Boru Sistemi**: Aynı anda en fazla 3 boru, 700 piksel aralıkla
- **Kotlin ile Uyumlu**: Python environment Kotlin GameEngine ile tam uyumlu
- **Gelişmiş Eğitim**: 500k timestep ile daha iyi öğrenme

## Eğitim Adımları

### 1. Eğitimi Başlat

```bash
cd fb-python
pip install -r requirements.txt tensorboard
python train_dqn.py
```

`tensorboard` eğitim kayıtları için gerekli, kurulu değilse eğitim başlamaz.

Eğitim süresi: 500.000 adım CPU'da yaklaşık 6 dakika sürdü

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
- `flappy_dqn_model_multi_pipe` modelini yükler
- Ağırlıkları `../src/main/assets/export_flappy_weights_multi_pipe.json` dosyasına yazar
- Android uygulamasında direkt kullanılabilir

### 4. Android'de Test Et

1. Android Studio'da uygulamayı çalıştır
2. Menüden "🤖 AI ile Oyna" butonuna tıkla
3. "DQN Model (Çoklu Boru)" modelini seç
4. Yeni modeli test et!

## Eğitim Parametreleri

- **Learning Rate**: 1e-4
- **Buffer Size**: 100,000
- **Batch Size**: 64
- **Gamma**: 0.99
- **Total Timesteps**: 500,000
- **Exploration**: Epsilon, eğitimin ilk %30'unda 1.0'dan 0.05'e iner

## İpuçları

- Eğitim sırasında TensorBoard logları `./logs_flappy` klasöründe oluşur
- Eğer model yeterince iyi öğrenmiyorsa, `total_timesteps`'i artırabilirsiniz
- Model dosyası `flappy_dqn_model_multi_pipe.zip` olarak kaydedilir (SB3 formatı)

## Sorun Giderme

**Model yüklenemiyor hatası:**
- `export_weights.py` çalıştırdığınızdan emin olun
- `src/main/assets/export_flappy_weights_multi_pipe.json` dosyasının var olduğunu kontrol edin

**Model çok kötü performans gösteriyor:**
- Eğitim süresini artırın (total_timesteps)
- Exploration fraction'ı artırın (daha fazla keşif)
- Buffer size'ı artırın

