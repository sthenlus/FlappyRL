# Model Export Kılavuzu

## Yeni Model Export (Çoklu Boru)

```bash
cd fb-python
python export_weights.py
```

Bu komut:
- `flappy_dqn_model_multi_pipe` modelini yükler
- `export_flappy_weights_multi_pipe.json` olarak export eder
- Android assets klasörüne yazar

## Eski Model Export (Tek Boru)

Eğer eski modeli de export etmek istersen:

```bash
python export_weights.py flappy_dqn_model
```

Bu komut:
- `flappy_dqn_model` modelini yükler
- `export_flappy_weights.json` olarak export eder
- Android assets klasörüne yazar

## Özel Model Export

Başka bir model adıyla da export edebilirsin:

```bash
python export_weights.py ozel_model
```

Bu komut `export_flappy_weights_ozel_model.json` dosyasını oluşturur. Model adında `flappy_dqn_model` geçmesin: o durumda `export_flappy_weights.json` dosyasının üzerine yazılır.

## Android'de Kullanım

Export edilen modeller Android assets klasöründe:
- `export_flappy_weights.json` → Eski model (tek boru)
- `export_flappy_weights_multi_pipe.json` → Yeni model (çoklu boru)

Android uygulamasında "🤖 AI ile Oyna" butonuna tıklayınca tüm Python modelleri listede görünecek!

