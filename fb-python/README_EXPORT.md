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

Herhangi bir model adıyla export edebilirsin:

```bash
python export_weights.py flappy_dqn_model_custom
```

Bu komut otomatik olarak dosya adını belirler.

## Android'de Kullanım

Export edilen modeller Android assets klasöründe:
- `export_flappy_weights.json` → Eski model (tek boru)
- `export_flappy_weights_multi_pipe.json` → Yeni model (çoklu boru)

Android uygulamasında "🤖 AI ile Oyna" butonuna tıklayınca tüm Python modelleri listede görünecek!

