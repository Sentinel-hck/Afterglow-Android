<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" alt="Afterglow logo">
</p>

<h1 align="center">Afterglow Android</h1>

<p align="center">
  Neon animasyonlu, Türkçe müzik çalar. Şarkıları <b>indirmeden</b> akıtır, senkron şarkı sözlerini gösterir,
  arka planda çalar. Afterglow masaüstü sürümünün telefon uyarlaması.
</p>

## ⬇️ İndirme (APK)

[**Releases**](../../releases) sayfasından en son `.apk` dosyasını indir ve telefonuna kur.

> Android "bilinmeyen kaynaklardan yükleme" izni isteyecek: **Ayarlar → Uygulamalar → (tarayıcın/dosya yöneticin) → Bilinmeyen uygulamaları yükle** yolundan izin ver. Uygulama Play Store'da yoktur, yalnızca buradan dağıtılır.

## ✨ İlk sürümde neler var

- 🔍 Şarkı/sanatçı ara, indirmeden çal (yt-dlp, Python ile)
- 🔔 Arka planda çalma, bildirimden ve kilit ekranından kontrol
- 📝 Senkron şarkı sözleri (LRCLIB)
- 🗂️ Çalma listeleri (şarkının yanındaki **+** ile ekle), liste fotoğrafı, son çalınanlar
- 💿 Neon halka animasyonu ve dönen albüm kapağı
- 🎨 6 renk teması

## 🚧 Bilinen sınırlar (v1)

- Halka animasyonu şimdilik gerçek sese değil, çalma durumuna göre hareket eder (gerçek ses analizi sonraki sürümde).
- Efektler, yumuşak geçiş, dinleme özeti ve küçük yüzen oynatıcı henüz yok.
- Yalnızca 64 bit Android cihazlar (arm64) ve emülatör (x86_64) desteklenir. Android 7.0 (API 24) veya üstü gerekir.
- YouTube sık değiştiği için akış bir gün bozulabilir. Çözüm: depoda **Actions → Build APK → Run workflow** ile yeniden derle (derleme her seferinde en güncel yt-dlp'yi çeker) ve yeni APK'yı kur.

## 🛠️ APK'yı kendin derlemek

Hiçbir şey kurman gerekmez, GitHub bunu senin yerine yapar:

1. Bu klasörün **içindeki dosyaları** (klasörün kendisini değil) depona yükle; `settings.gradle.kts` dosyası depo kökünde görünmeli.
2. **Actions** sekmesine gir, **Build APK** iş akışını seç, **Run workflow** de.
3. İş bitince (10-20 dk sürebilir) sayfanın altındaki **Artifacts** bölümünden `Afterglow-apk` dosyasını indir.
4. Kalıcı bir sürüm yayınlamak için bir **Release** oluştur ve etiketini `v1.0` yap. APK kendiliğinden release'e eklenir.

Kendi bilgisayarında derlemek istersen: JDK 17, Android SDK ve Gradle 8.7 ile `gradle :app:assembleRelease`.

## ⚖️ Notlar

- Bu proje kişisel ve eğitim amaçlıdır. Müzik akışı `yt-dlp` ile yapılır; içeriklerin kullanımı ilgili platformun hizmet şartlarına tabidir ve sorumluluk kullanıcıya aittir.
- Uygulamanın APK imzalama anahtarı depoda herkese açıktır (hobi projesi için). Bu yüzden yalnızca bu depodan indirdiğin APK'lara güven.
- Google, sertifikalı Android cihazlara yüklenen uygulamalar için geliştirici doğrulaması getiriyor ve bu kural ülkelere göre aşamalı yayılıyor. Kurulumda ek bir adım çıkarsa Android'in geliştirici doğrulama sayfasına bak.

## 🙏 Teşekkürler

- Tasarım fikri için **Mineradio** projesinden ilham alınmıştır (kodu kopyalanmamıştır).
- [yt-dlp](https://github.com/yt-dlp/yt-dlp), [Chaquopy](https://chaquo.com/chaquopy/), [AndroidX Media3](https://developer.android.com/media/media3), [Jetpack Compose](https://developer.android.com/compose), [Coil](https://coil-kt.github.io/coil/), [LRCLIB](https://lrclib.net)

## 📄 Lisans

[GPL-3.0](LICENSE)
