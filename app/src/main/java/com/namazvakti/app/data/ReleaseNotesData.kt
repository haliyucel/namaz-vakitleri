package com.namazvakti.app.data

data class ReleaseNoteEntry(
    val version: String,
    val date: String,
    val title: String,
    val changes: List<String>
)

/**
 * Curated offline changelog & developer feedback contact info displayed inside Settings.
 */
object ReleaseNotesData {

    const val DEVELOPER_EMAIL = "haliyucel@gmail.com"
    const val DEVELOPER_NAME = "Hasan Ali Yücel"

    val entries: List<ReleaseNoteEntry> = listOf(
        ReleaseNoteEntry(
            version = "v1.2.6",
            date = "01.01.2027",
            title = "Arka Plan Bildirim Senkronizasyonu, Günlük Uzama/Kısalma, Tarih Seçici ve Sınırsız Dini Takvim",
            changes = listOf(
                "Bildirim çubuğu vakit kartı ve Now Bar artık tek bildirim üzerinden hafif bir ön plan servisi (PrayerBarService) ile çalışır: ekran açıkken hilaldeki dakika, renk ve ilerleme çubuğu canlı kronometreyle birebir eşzamanlı ilerler; ekran kapalıyken zamanlayıcı durur (~%0 pil) ve ekran açıldığı anda milisaniyeler içinde yenilenir.",
                "Son 2 dakikada alarm iptali, 60+ dk beklemede donma, soğuk başlangıçta çakışan alarmların iptali ve ay başında (ör. 1 Ocak) yeni ay Diyanet takviminin arka planda otomatik indirilmesi düzeltildi.",
                "Ana ekrana günlük gündüz süresi ve düne göre kaç dakika uzayıp kısaldığı (+X dk uzadı / -X dk kısaldı) göstergesi eklendi.",
                "Ana ekranda yalnızca yarın değil, Önceki/Sonraki gün okları ve Takvim Seçici ile istediğiniz herhangi bir tarihin namaz ve kerahat vakitlerini anında görebilirsiniz.",
                "2028'de biten Dini Günler ve Kandil Takvimi 2026–2030 resmi Diyanet verileri ve 2031+ sınırsız otomatik Hicri devamlılık ile uzatıldı; Ramazan İmsakiyesi ve kandil hatırlatıcıları artık hiçbir yıl kısıtına takılmaz."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.2.5",
            date = "13.12.2026",
            title = "Kapsamlı Kod Denetimi, Güvenlik ve Kararlılık Güncellemesi",
            changes = listOf(
                "Sabah kerahat alarmının Güneş vakti alarmıyla çakışarak iptal olması, Otomatik Sessiz Mod yarış/takılma riski ve Ezan servisinin arka plan başlatma hatalarına karşı korunması giderildi.",
                "Bildirim kartı ve widget iyileştirmeleri: Kerahat vaktinde yanlış 'Son X dk • Öğle' yazısı ve yeşil rozet yerine turuncu kerahat çıkışı gösterilir; son 1 saniyede oluşan '1s' rozet hatası ve Now Bar uzun bekleme donması düzeltildi.",
                "Hesaplama ve güncelleyici güvenliği: Yaz aylarında gece yarısı sonrası Yatsı vakti, yüksek enlem (kutup) NaN koruması, DST saat geçişi hassasiyeti ve APK indirmede boyut/imza/HTTPS doğrulaması eklendi.",
                "Arayüz düzeltmeleri: Geri bildirim e-postasındaki '%40' adres bozulması, Zekât hesaplayıcıda Türkçe binlik nokta (300.000 ₺) ayrıştırması, Yakındaki Camiler liste çökme/yarış riski, Kilit Ekranı 'Uygulamayı Aç' kilit açma isteği, Kıble sensörü ilk okuma doğrulaması, Koyu Tema okunabilirliği ve 180 dk sessiz süre sürgüsü düzeltildi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.2.4",
            date = "11.12.2026",
            title = "Hilaldeki Dakika Düzeltmesi",
            changes = listOf(
                "Hilal içindeki ve üst çubuktaki kalan dakika artık canlı sayaçla birebir aynı (ör. 31:29 → 31 dk); önceki yukarı yuvarlama farkı giderildi.",
                "Pil tasarrufu / Doze yüzünden dakika alarmı geciktiğinde hilal eski dakikada (ör. 59) donup kalıyordu; artık ekran açıldığında, kilit açıldığında ve ekran açıkken her dakika anında yenilenir.",
                "Ayarlar'a, pil kısıtlaması açıksa tek dokunuşla kaldırmak için 'Kaldır' kısayolu eklendi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.2.3",
            date = "10.12.2026",
            title = "Pil Dostu Otomatik Konum Güncelleme (Hibrit Mod)",
            changes = listOf(
                "Varsayılan Mod 1 (~%0 pil, ek izin yok): Uygulama açıldığında ve cihazın saat dilimi değiştiğinde GPS uydusu açmadan önbellek/baz istasyonu konumuna bakar; seçilen mesafe eşiğinden (varsayılan 25 km) fazla uzaklaşıldıysa şehri, vakitleri, bildirim kartını ve alarmları otomatik günceller.",
                "İsteğe Bağlı Mod 2 (<%0,1 pil/gün): Ayarlar'dan 'Uygulama kapalıyken de arka planda güncelle' açılıp 'Her zaman izin ver' onayı verilirse, Android'in sıfır-GPS pasif konum dinleyicisiyle uygulamayı hiç açmadan şehir değiştirdiğinizde konumu otomatik yeniler.",
                "Ayarlar'da 15 km / 25 km (Önerilen) / 50 km / 100 km mesafe eşiği seçimi eklendi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.2.2",
            date = "10.12.2026",
            title = "Daha Büyük ve Okunaklı Bildirim Kartı",
            changes = listOf(
                "Bildirim vakit kartı belirgin biçimde büyütüldü: canlı geri sayım 22sp, Hicri tarih 15sp, renkli hilal rozeti 40dp ve 4 bölmeli ilerleme çubuğu 24dp yüksekliğe çıkarıldı.",
                "7 vakit saati tek dar satırda sıkışmak yerine 2 ferah satıra (İmsak-Sabah-Güneş-Öğle ve İkindi-Akşam-Yatsı) bölünerek vakit saatleri %50 daha büyük (15.5sp) ve rahat okunur hale getirildi.",
                "Vakit kartı kanalı sessiz üst önceliğe taşındı; böylece bildirim perdesinde varsayılan olarak en üstte ve tam açık büyük boyutta görünür."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.2.1",
            date = "10.12.2026",
            title = "Tek Bildirim Düzeltmesi ve 4 Renk Segmentli Vakit Kartı",
            changes = listOf(
                "Bildirim perdesinde ve üst durum çubuğunda 2 ayrı bildirim/simge çıkması giderildi; artık her zaman tek bildirim ve tek hilal simgesi görünür.",
                "4 renk segmentli (Yeşil → Altın → Turuncu → Kırmızı) ve üzerinde kayan hilalli ilerleme çubuğu doğrudan 7 Vakit Kartı'nın içine taşındı.",
                "Ayarlar'da '7 Vakit Kartı' veya 'Samsung Now Bar' stilinden tekini seçebilirsiniz; üst satırdaki metin kesilmeleri düzeltildi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.2.0",
            date = "10.12.2026",
            title = "Samsung Now Bar, Premium Renkli Bildirim Kartı, Yüzen Hilal Rozeti ve Zaman Çizelgesi Widget'ı",
            changes = listOf(
                "Android 16–17 / Samsung One UI 8–9 için Now Bar ve Üst Çubuk Canlı Hapı (Live Updates + 4 renk segmentli ilerleme çubuğu ve kayan hilal göstergesi) eklendi.",
                "Bildirim Çubuğu Vakit Kartı yenilendi: Zümrüt, Gece ve Sistem temaları, renk değiştiren ilerleme çubuğu, her zaman görünür renkli hilal rozeti ve Ayarlar'da anında 4 renk önizleme (45 / 22 / 10 / 3 dk) testi eklendi.",
                "Ekranın üst köşesinde gerçek Yeşil → Altın Sarısı → Turuncu → Kırmızı renk değiştiren, sürüklenebilir Yüzen Mini Hilal Rozeti eklendi (isteğe bağlı açılır).",
                "Kilit ve ana ekran için ince Zaman Çizelgesi Kapsül Widget'ı eklendi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.1.6",
            date = "09.12.2026",
            title = "Temizle Korumalı Bildirim Kartı ve Hilal İçinde 60 dk Geri Sayım",
            changes = listOf(
                "Bildirim çubuğu vakit kartına 'Temizle' koruması (FLAG_NO_CLEAR + otomatik geri yükleme) eklendi; tüm bildirimleri temizlediğinizde vakit kartı kaybolmadan kalır.",
                "Namaza son 60 dakika kaldığında üst durum çubuğunda (saat/batarya satırında) hilal içinde 60'tan 1'e geri sayan canlı dakika simgesi gösterilir.",
                "Zaman daraldıkça bildirim kartındaki hilal rozeti ve geri sayım rengi otomatik olarak Yeşil (60–31 dk) → Altın Sarısı (30–16 dk) → Turuncu (15–6 dk) → Kırmızı (5–1 dk) şeklinde değişir."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.1.5",
            date = "08.12.2026",
            title = "Bildirim Çubuğu Vakit Kartı, Ses Koruma ve Bildirim Temizliği",
            changes = listOf(
                "Bildirim ve kilit ekranında canlı geri sayım, Hicri tarih ve günün tüm namaz vakitlerini (İmsak, Sabah, Güneş, Öğle, İkindi, Akşam, Yatsı) aktif vakti vurgulayarak gösteren yeni Bildirim Çubuğu Vakit Kartı eklendi (Ayarlar'dan açılıp kapatılabilir).",
                "Otomatik sessiz mod sona erdiğinde ses artık yüksek seviyeye çıkarılmaz; namaz öncesindeki tam zil, bildirim ve sistem ses seviyesi neyse onda bırakılır.",
                "'Sesli Moda Geçildi' ek bildirimi ve vakit girişindeki çift 'sessize alındı' bildirimleri kaldırıldı; sessiz mod bitince bildirim çubuğu otomatik temizlenir."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.1.4",
            date = "06.12.2026",
            title = "Sürüm Notları ve Öneri / İstek Gönderme",
            changes = listOf(
                "Ayarlar ekranına detaylı Sürüm Notları bölümü eklendi; tüm sürümlerdeki yenilik ve düzeltmeler tek yerden okunabilir.",
                "Ayarlar ekranına Öneri / İstek Gönder formu eklendi; yeni özellik isteği, hata bildirimi veya görüşleriniz sürüm ve cihaz bilgisiyle birlikte tek tuşla geliştiriciye e-posta olarak iletilir."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.1.3",
            date = "06.12.2026",
            title = "Yakındaki Camiler Liste Görünümü ve Hızlı GPS",
            changes = listOf(
                "Yakındaki Camiler ekranı sade ve ferah tam ekran liste görünümüne geçirildi.",
                "Bina içinde hızlı konum bulma için Fused → Ağ → GPS sıralaması ve otomatik yarıçap genişletme (1–10 km) eklendi.",
                "Listeden cami seçip alttaki Git butonuna basınca doğrudan Google Haritalar'da o cami hedef olarak açılarak yol tarifi başlatılır.",
                "Yakındaki Camiler ve İmsakiye ekranlarında üst durum çubuğu ve alt gezinme çubuğu çakışmaları tamamen giderildi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.1.1",
            date = "06.12.2026",
            title = "Sabah Ezanı Zamanlaması ve Vakit Bazlı 15/5 dk Uyarıları",
            changes = listOf(
                "Sabah Ezanı Zamanlaması eklendi: Türkiye Diyanet cami usulü (Ramazan dışı Güneş'ten 1 saat önce, Ramazan'da İmsak'ta) veya İmsak'tan 0–90 dk sonra 1 dakikalık ince ayar seçilebilir.",
                "Sabah ezanı, sabah ezanı öncesi 15/5 dk uyarıları ve sabah otomatik sessiz modu ayarlanan saate göre çalışır; İmsak vakti ve Sahur sayacı gerçek İmsak saatinde kalır.",
                "İmsak, Güneş, Öğle, İkindi, Akşam ve Yatsı vakitlerinin her biri için 15 dk ve 5 dk uyarıları ayrı ayrı açılıp kapatılabilir."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.1.0",
            date = "06.12.2026",
            title = "Kapsamlı İslami Özellik Paketi",
            changes = listOf(
                "Aylık ve 30 günlük Ramazan İmsakiyesi, ana ekranda canlı İftar / Sahur sayacı ve İmsak öncesi Sahur uyanma alarmı eklendi.",
                "Rehber → Dualar sekmesine Arapça, Türkçe okunuş ve Diyanet mealli Namaz Duaları, Kısa Sureler, vakte göre Namaz Tesbihatı, Sabah-Akşam Zikirleri ve aranabilir 99 Esmaü'l-Hüsna eklendi.",
                "Ana ekrana her gün otomatik yenilenen Günün Ayeti / Hadisi / Duası kartı ve tek tuşla paylaşım eklendi.",
                "2026–2028 Diyanet takvimine göre kandil ve mübarek günlerden 1 gün önce akşam 20:00 hatırlatması eklendi.",
                "Rehber → Araçlar sekmesine Zekât (80,18 gr altın / 561,2 gr gümüş nisabı) & Fitre hesaplayıcı ve çift yönlü Hicri ↔ Miladi tarih çevirici eklendi.",
                "Kıble pusulasına gündüz canlı Güneş doğrulama işareti ve çevrimdışı Kâbe büyük daire harita çizgisi eklendi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.0.12",
            date = "03.12.2026",
            title = "Tam Ekran Kilit Ekranı Uyarısı ve Android 16–17 Düzeltmesi",
            changes = listOf(
                "15 dk ve 5 dk uyarıları için ekran kilitliyken açılan tam ekran canlı geri sayım uyarısı eklendi.",
                "Android 16 ve 17 cihazlarda arka planda ses ve titreşim kısıtlamaları aşılarak uyarı güvenilirliği artırıldı."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.0.10 – v1.0.11",
            date = "28.11.2026",
            title = "Vakit Bazlı Otomatik Sessiz Süreleri",
            changes = listOf(
                "Her vakit ve Cuma namazı için ayrı otomatik sessiz süresi (5–180 dk) ayarlama eklendi.",
                "Vakit girdiğinde ezan okuma özelliği varsayılan olarak kapalı hâle getirildi (isteğe bağlı açılabilir)."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.0.8 – v1.0.9",
            date = "25–27.11.2026",
            title = "Canlı Geri Sayım Bildirimleri ve Kaza Takibi",
            changes = listOf(
                "15 dk / 5 dk ezan uyarıları ve Kerahat çıkışına kadar bildirim çubuğunda canlı kronometre geri sayımı eklendi.",
                "Kaza namazı ve kaza orucu takip ekranına borç düzenleme, tek tuşla geri alma ve geçmiş kayıtları eklendi."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.0.5 – v1.0.7",
            date = "24–25.11.2026",
            title = "Ana Ekran Widget'ı, Cuma Hatırlatıcısı ve Pil İyileştirmeleri",
            changes = listOf(
                "Canlı geri sayımlı, 6 vakit özetli ve aktif Kerahat göstergeli Ana Ekran Widget'ı eklendi.",
                "Cuma namazı öncesi özelleştirilebilir hatırlatıcı (30–90 dk önce) eklendi.",
                "Android 17 uyumlu arka plan sessiz modu ve kapsamlı pil optimizasyonları yapıldı."
            )
        ),
        ReleaseNoteEntry(
            version = "v1.0.0 – v1.0.4",
            date = "23–24.11.2026",
            title = "İlk Sürüm, Kerahat Uyarıları ve Fıkıh Rehberi",
            changes = listOf(
                "81 il / tüm ilçeler ve dünya şehirleri için Diyanet uyumlu namaz vakitleri, makamlı çevrimdışı ezanlar ve gerçek kuzey düzeltmeli Kıble pusulası yayınlandı.",
                "Sabah, Öğle ve Akşam Kerahat vakitleri, Rahatsız Etme modunu açmadan çalışan saf Sessiz Mod, Kaza hesaplayıcı, Fıkıh rehberi, Zikirmatik ve özel uyarı tonu eklendi."
            )
        )
    )
}
