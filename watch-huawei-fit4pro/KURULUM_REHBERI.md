# Namaz Vakitleri — Huawei Watch Fit 4 Pro Kurulum Rehberi

Bu klasör (**`watch-huawei-fit4pro/`**), **Huawei Watch Fit 4 Pro** (**408 × 480 AMOLED**, HarmonyOS Lite Wearable) için özel olarak hazırlanmış, **%100 çevrimdışı** çalışan saat uygulaması projesidir.

## Saat Uygulamasında Neler Var?
- **Ana Ekran (Sayaç):** Diyanet uyumlu sıradaki namaz vakti, canlı `SS:DD:SN` geri sayım, ilerleme çubuğu, Hicri tarih ve aktif **Kerahat Vakti** uyarısı (kerahat girdiğinde kart turuncuya döner ve çıkışa kalan `DD:SN` süresini geri sayar).
- **Vakitler & Kerahat:** Günün 6 namaz vakti (sıradaki vakit vurgulu) + 3 kerahat vakti (`Sabah`, `Öğle`, `Akşam`) — dönen kurma kolu (crown) ile kaydırılabilir.
- **Titreşimli Tesbih:** `33'lü` (Sübhanallah → Elhamdülillah → Allahu Ekber otomatik geçişli) ve `99'lu` mod, her dokunuşta kısa, tamamlanınca uzun titreşim, kalıcı hafıza.
- **81 İl + Dünya Şehirleri:** İnternet bağlantısına ihtiyaç duymadan Türkiye'nin tüm 81 ili ve Mekke, Medine, Kudüs, Bakü, Berlin, Londra destekli şehir seçimi.

---

## Huawei Watch Fit 4 Pro'ya Kurulum Adımları

Huawei akıllı saatler güvenlik gereği imzasız paket kabul etmediği için kurulum **Huawei DevEco Studio** üzerinden saatinize özel imzalanmış `.hap` üreterek yapılır:

### 1. Ücretsiz Huawei Developer Hesabı Açın
1. [developer.huawei.com](https://developer.huawei.com) adresine girip ücretsiz bir Huawei ID ile geliştirici hesabı açın (bireysel doğrulama ücretsizdir).

### 2. Bilgisayara Huawei DevEco Studio Kurun
1. [Huawei DevEco Studio](https://developer.huawei.com/consumer/en/deveco-studio/) uygulamasını Windows bilgisayarınıza indirip kurun.
2. İlk açılışta **Lite Wearable SDK** bileşeninin yüklü olduğundan emin olun (*Settings → OpenHarmony/HarmonyOS SDK*).

### 3. Projeyi DevEco Studio'da Açın
- **Yöntem A (Doğrudan Açma):** DevEco Studio → **Open** → `c:\Users\pc\Desktop\namaz\watch-huawei-fit4pro` klasörünü seçin.
- **Yöntem B (DevEco sürümü farklıysa %100 garantili yöntem):**
  1. DevEco Studio'da **Create Project → [Lite] Empty Ability** şablonunu seçin, cihaz tipi olarak **Lite Wearable** işaretleyin, paket adını `com.namazvakti.watch` verin.
  2. Oluşan projenin `entry/src/main/` klasörünün içini, buradaki `watch-huawei-fit4pro/entry/src/main/` dosyalarıyla (`config.json`, `js/`, `resources/`) değiştirin.

### 4. Saatte Geliştirici Modunu Açın ve İmzalayın
1. Watch Fit 4 Pro'da: **Ayarlar → Hakkında → Yazılım Sürümü** satırına art arda 7 kez dokunup **Geliştirici Seçenekleri**ni açın.
2. **Ayarlar → Sistem ve Güncellemeler → Geliştirici Seçenekleri** altında hata ayıklamayı açın ve saatinizin **UDID** bilgisini (Huawei Health / DevEco Assistant içinden) alın.
3. DevEco Studio'da: **File → Project Structure → Signing Configs** → Huawei Developer hesabınızla giriş yapıp **Automatically generate signature** seçeneğini işaretleyin (saatinizin UDID'sini profilinize ekleyin).
4. **Build → Build Hap(s)/APP(s) → Build Hap(s)** seçeneğiyle imzalı `.hap` dosyasını oluşturun.
   - Çıktı dosyası: `entry/build/default/outputs/default/entry-default-signed.hap`

### 5. İmzalı `.hap` Dosyasını Watch Fit 4 Pro'ya Yükleyin
1. Watch Fit 4 Pro'nun Android telefonunuzdaki **Huawei Sağlık (Huawei Health)** uygulaması ile Bluetooth üzerinden bağlı olduğundan emin olun.
2. Android telefonunuza **HUAWEI DevEco Assistant** uygulamasını kurun.
3. Bilgisayardan `entry-default-signed.hap` dosyasını telefonun dahili hafızasındaki **`/sdcard/haps/`** klasörüne kopyalayın (`haps` klasörü yoksa kendiniz oluşturun).
4. Telefonda **DevEco Assistant** uygulamasını açın → bağlı saatiniz görününce **Install watch app** dokunun → `.hap` dosyasını seçip yükleyin.

Yükleme bitince saat uygulama menüsünde **Namaz Vakitleri** ikonu görünecektir.

---

## Teknik Doğrulama (Geliştirici Testi)
Saat uygulamasının Diyanet vakit hesaplamalarını, kerahat sayaçlarını, 81 il verisini ve Lite Wearable uyumluluğunu bilgisayardan tek komutla test edebilirsiniz:
```bash
node watch-huawei-fit4pro/tests/verifyWatchApp.js
```
