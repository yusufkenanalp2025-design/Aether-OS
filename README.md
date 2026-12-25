# Aether OS

![Platform](https://img.shields.io/badge/Android-APK-3DDC84?logo=android&logoColor=white) [![Release](https://img.shields.io/github/v/release/yusufkenanalp2025-design/Aether-OS?color=blue)](https://github.com/yusufkenanalp2025-design/Aether-OS/releases/latest) [![Downloads](https://img.shields.io/github/downloads/yusufkenanalp2025-design/Aether-OS/total?color=brightgreen)](https://github.com/yusufkenanalp2025-design/Aether-OS/releases/latest) [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> Android için yerleşik yapay zeka asistanı, arama ekranı, rehber, mesajlar, hava/harita HUD, saat, notlar ve hesap makinesi içeren hafif bütünleşik kabuk/başlatıcı deneyimi.
>
> *Lightweight unified Android shell/launcher featuring an AI assistant, dialer, contacts, messages, weather/map HUD, lockscreen HUD, clock, notes, and calculator.*

---

## Tek Tıkla İndir / Direct Download

| Dosya / File | Boyut / Size | İndirme / Download |
|---|---|---|
| `aether-os.apk` | 108.5 KB | **[İndir / Download](https://github.com/yusufkenanalp2025-design/Aether-OS/releases/latest/download/aether-os.apk)** |

Tüm sürümler ve SHA-256 doğrulama özetleri için **[Releases (v1.0.0)](https://github.com/yusufkenanalp2025-design/Aether-OS/releases/latest)** sayfasını ziyaret edebilirsiniz.

---

## Özellikler (TR)

- Bütünleşik ana ekran (`AetherHomeActivity`) ve canlı kilit ekranı HUD
- Yerleşik AI asistanı (`AetherAiEngine`), hava durumu ve mini harita görünümü
- Özel arama ekranı, rehber ve çağrı yönetimi (`AetherInCallService`)
- Saat, notlar, mesajlar ve hesap makinesi mini uygulamaları
- Yalnızca ~109 KB boyutunda saf Java APK

## Features (EN)

- Unified home screen (`AetherHomeActivity`) and live lockscreen HUD
- Built-in AI assistant (`AetherAiEngine`), weather, and mini-map view
- Custom dialer, contacts, and in-call management (`AetherInCallService`)
- Clock, notes, messages, and calculator built-in apps
- Only ~109 KB pure Java APK

---

## Kurulum (TR)

1. Yukarıdaki bağlantıdan `.apk` dosyasını telefonunuza indirin.
2. İndirilen dosyaya dokunun. Gerekirse **Bilinmeyen Uygulamaları Yükle** iznini açın.
3. Kurulumu tamamlayıp uygulamayı başlatın.

## Installation (EN)

1. Download the `.apk` file above onto your Android device.
2. Open the downloaded file and allow **Install unknown apps** if prompted.
3. Finish installation and launch the app.

## Kaynak Koddan Derleme / Build from Source

```powershell
# Python + Android SDK gerektirir / Requires Python + Android SDK
$env:KEYSTORE_PASSWORD = "your-keystore-password"
$env:KEY_PASSWORD = "your-key-password"
python build.py
```

> **Güvenlik Notu / Security Note:** Hiçbir özel imza anahtarı (`.keystore` / `.jks`) veya parola bu depoda saklanmaz. / No private signing keys or passwords are stored in this repository.

---

## Lisans / License

[MIT License](LICENSE) — © 2026 [Yusuf Kenan Alp](https://github.com/yusufkenanalp2025-design)
