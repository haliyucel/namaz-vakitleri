package com.namazvakti.app.data

import com.namazvakti.app.domain.HijriCalendarConverter
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class FiqhCategory(val label: String) {
    ABDEST("Abdest ve Gusül"),
    NAMAZ("Namaz"),
    ORUC("Oruç"),
    ZEKAT("Zekât"),
    TEMEL("Temel İbadetler")
}

data class FiqhTopic(
    val id: String,
    val category: FiqhCategory,
    val title: String,
    val summary: String,
    val bullets: List<String>
)

data class TesbihPreset(
    val title: String,
    val arabic: String,
    val meaning: String,
    val target: Int
)

data class ReligiousDayItem(
    val name: String,
    val date: LocalDate,
    val hijriNote: String,
    val isEstimated: Boolean = false
)

/**
 * Curated offline Turkish fiqh guide (Diyanet İlmihali / Hanefi standard),
 * Namaz Tesbihatı presets, and unlimited Religious Days calendar
 * (official Diyanet 2026–2030 + automatic Hijri continuation for 2031 and beyond).
 */
object ReligiousGuideData {

    val fiqhTopics: List<FiqhTopic> = listOf(
        // ABDEST & GUSÜL
        FiqhTopic(
            id = "abdest_farzlari",
            category = FiqhCategory.ABDEST,
            title = "Abdestin Farzları (4 Farz)",
            summary = "Mâide Suresi 6. ayet gereği abdestin sahih olması için eksiksiz yapılması gereken 4 temel şart:",
            bullets = listOf(
                "Yüzü yıkamak (alnın saç bitiminden çene altına ve iki kulak yumuşağına kadar).",
                "Kolları dirseklerle birlikte yıkamak.",
                "Başın en az dörtte birini (Hanefî) ıslak elle mesh etmek.",
                "Ayakları topuk kemikleriyle birlikte yıkamak."
            )
        ),
        FiqhTopic(
            id = "abdest_sunnetleri",
            category = FiqhCategory.ABDEST,
            title = "Abdestin Sünnetleri ve Adabı",
            summary = "Abdesti kâmil hâle getiren başlıca sünnetler:",
            bullets = listOf(
                "Niyet etmek ve Eûzü-Besmele ile başlamak.",
                "Elleri bileklere kadar üç kez yıkamak ve parmak aralarını hilâllemek.",
                "Ağza (mazmaza) ve burna (istinşak) üçer kez su vermek.",
                "Yıkanan uzuvları üçer defa yıkamak, sağ uzuvdan başlamak ve ara vermemek (muvâlât).",
                "Başın tamamını mesh etmek, kulakları ve enseyi mesh etmek, suyu israf etmemek."
            )
        ),
        FiqhTopic(
            id = "abdest_bozanlar",
            category = FiqhCategory.ABDEST,
            title = "Abdesti Bozan Durumlar",
            summary = "Hanefî mezhebine göre abdesti bozan başlıca hâller:",
            bullets = listOf(
                "Ön ve arka yollardan idrar, dışkı, yel veya herhangi bir sıvı çıkması.",
                "Vücudun herhangi bir yerinden kan, irin veya sarı su çıkıp etrafa dağılması (ağızdan gelen kan tükürükten fazla veya eşitse bozar).",
                "Ağız dolusu kusmak.",
                "Yatarak veya bir yere yaslanarak uyumak; bayılmak, sarhoş olmak.",
                "Rükûlu ve secdeli namazda yanındakinin duyacağı kadar sesli gülmek (kahkaha hem namazı hem abdesti bozar)."
            )
        ),
        FiqhTopic(
            id = "gusul_teyemmum",
            category = FiqhCategory.ABDEST,
            title = "Gusül, Teyemmüm ve Mest Üzerine Mesh",
            summary = "Boy abdesti, su bulunamadığında teyemmüm ve mest hükümleri:",
            bullets = listOf(
                "Guslün Farzları (3): Ağza su verip çalkalamak, burna su çekmek, bütün bedeni kuru yer kalmayacak şekilde yıkamak.",
                "Teyemmümün Farzları (2): Niyet etmek; temiz toprağa/toprak cinsine elleri vurup yüzü mesh etmek, ikinci kez vurup kolları dirseklerle birlikte mesh etmek.",
                "Mest Üzerine Mesh: Abdestli olarak giyilen ve şartları taşıyan mest üzerine mukim (yerleşik) 24 saat, seferi (yolcu) 72 saat mesh edebilir."
            )
        ),

        // NAMAZ
        FiqhTopic(
            id = "namaz_farzlari",
            category = FiqhCategory.NAMAZ,
            title = "Namazın Farzları (12 Farz)",
            summary = "6'sı namaza başlamadan önce (şartlar), 6'sı namazın içinde (rükünler) olmak üzere 12 farz:",
            bullets = listOf(
                "Dışındaki Şartlar: Hadesten taharet (abdest/gusül), necasetten taharet (temizlik), setr-i avret (örtünme), istikbâl-i kıble (kıbleye dönme), vakit, niyet.",
                "İçindeki Rükünler: İftitah tekbiri (başlama tekbiri), kıyam (ayakta durma), kıraat (Kur'an okuma), rükû (eğilme), sücûd (secde), ka'de-i ahîre (son oturuş)."
            )
        ),
        FiqhTopic(
            id = "namaz_rekatlar",
            category = FiqhCategory.NAMAZ,
            title = "Beş Vakit Namazın Rekât Tablosu",
            summary = "Günlük beş vakit namaz, Vitir ve Cuma namazının rekât sayıları:",
            bullets = listOf(
                "Sabah Namazı (4): 2 ilk sünnet + 2 farz.",
                "Öğle Namazı (10): 4 ilk sünnet + 4 farz + 2 son sünnet.",
                "İkindi Namazı (8): 4 gayr-ı müekked sünnet + 4 farz.",
                "Akşam Namazı (5): 3 farz + 2 son sünnet.",
                "Yatsı ve Vitir (13): 4 ilk sünnet + 4 farz + 2 son sünnet + 3 rekât Vitir (vacip).",
                "Cuma Namazı: 4 ilk sünnet + 2 farz (cemaatle) + 4 son sünnet."
            )
        ),
        FiqhTopic(
            id = "sehiv_secdesi",
            category = FiqhCategory.NAMAZ,
            title = "Namazın Vacipleri ve Sehiv Secdesi",
            summary = "Namazın vaciplerinden biri unutularak terk edilir veya geciktirilirse sehiv secdesi gerekir:",
            bullets = listOf(
                "Başlıca Vacipler: Fatiha okumak, farzların ilk 2 rekâtında zamm-ı sure okumak, tadîl-i erkân, ilk oturuşta Ettehiyyâtü okumak, selâm vermek, Vitir'de Kunut duaları.",
                "Sehiv Secdesi Nasıl Yapılır? Son oturuşta yalnızca Ettehiyyâtü okunur, sağa (veya iki tarafa) selâm verilip iki kez secde edilir; tekrar oturup Ettehiyyâtü, Salli-Bârik ve Rabbenâ okunarak iki tarafa selâm verilir.",
                "Not: Farzlardan biri unutulup terk edilirse sehiv secdesi yetmez, namazın yeniden kılınması gerekir."
            )
        ),
        FiqhTopic(
            id = "namaz_bozanlar",
            category = FiqhCategory.NAMAZ,
            title = "Namazı Bozan Durumlar (Müfsidat)",
            summary = "Namaz esnasında yapıldığında namazı geçersiz kılan durumlar:",
            bullets = listOf(
                "Namazda konuşmak, bir şey yiyip içmek, dünyevi bir sebeple ağlamak veya sesli gülmek.",
                "Göğsü kıbleden çevirmek, abdestin bozulması veya avret mahallinin bir rükün süresi açık kalması.",
                "Amel-i kesîr: Dışarıdan bakanın namazda olmadığını sanacağı kadar ardışık hareket yapmak.",
                "Namazın 12 farzından birini terk etmek veya vaktin (sabah namazında güneşin doğması gibi) çıkması."
            )
        ),
        FiqhTopic(
            id = "kerahat_seferi_kaza",
            category = FiqhCategory.NAMAZ,
            title = "Kerahat Vakitleri, Seferîlik ve Kaza Fıkhı",
            summary = "Günlük hayatta en sık sorulan üç namaz hükmü:",
            bullets = listOf(
                "Kerahat Vakitleri: Güneş doğuşundan 45 dk sonrasına kadar (İşrak), öğleden önceki 45 dk (İstiva) ve akşamdan önceki 45 dk (İsfirar). Bu vakitlerde kaza ve nafile kılınmaz; ancak akşam kerahatinde o günün ikindi farzı kılınabilir.",
                "Seferîlik (Yolculuk): İkamet yerinden en az 90 km uzağa 15 günden az kalmak niyetiyle giden kişi seferî sayılır; 4 rekâtlı farzları (öğle, ikindi, yatsı) 2 rekât kılar.",
                "Kaza Namazı: Yalnızca beş vakit farz namazlar ve Hanefî'de Vitir namazı kaza edilir; sünnetler (sabah namazının aynı gün kuşluk vaktine kadar kaza edilmesi hariç) kaza edilmez."
            )
        ),

        // ORUÇ
        FiqhTopic(
            id = "oruc_farzlari",
            category = FiqhCategory.ORUC,
            title = "Orucun Farzları ve Niyet Zamanı",
            summary = "Oruç ibadetinin geçerlilik şartları ve niyet vakitleri:",
            bullets = listOf(
                "Orucun Farzları (3): Niyet etmek, imsaktan iftara (akşam ezanına) kadar yeme-içme ve cinsel ilişkiden uzak durmak, oruç vaktini bilmek.",
                "Ramazan ve Nafile Oruç Niyeti: Akşam güneş battıktan ertesi gün kuşluk vaktine (öğleye yaklaşık 1 saat kalana / dahve-i kübrâ) kadar niyet edilebilir (imsaktan sonra bir şey yenmemişse).",
                "Kaza ve Kefaret Orucu Niyeti: Mutlaka imsak vaktinden önce (geceden) niyet edilmelidir."
            )
        ),
        FiqhTopic(
            id = "oruc_bozanlar",
            category = FiqhCategory.ORUC,
            title = "Orucu Bozan Durumlar (Kaza ve Kefaret)",
            summary = "Orucun bozulduğu hâller ve gerektirdiği hükümler:",
            bullets = listOf(
                "Sadece Kaza Gerektirenler: Hata ile boğaza su kaçması, bilerek ağız dolusu kusmak, besleyici serum/iğne yaptırmak, imsak geçtiğini bilmeden yemek, güneş battı sanarak erken iftar etmek, Ramazan dışındaki orucu bozmak.",
                "Kaza + Kefaret Gerektirenler: Ramazan orucuna geceden niyet ettikten sonra hiçbir meşru mazeret yokken bilerek ve isteyerek yiyip içmek veya cinsel ilişkide bulunmak (60 gün peş peşe oruç + 1 gün kaza)."
            )
        ),
        FiqhTopic(
            id = "oruc_bozmayanlar",
            category = FiqhCategory.ORUC,
            title = "Orucu Bozmayan Durumlar ve Fidye",
            summary = "Diyanet Din İşleri Yüksek Kurulu kararlarına göre orucu bozmayan durumlar:",
            bullets = listOf(
                "Unutarak yemek veya içmek (hatırlayınca hemen bırakılır, oruca devam edilir).",
                "Kendi tükürüğünü yutmak, misvak veya macun yutmadan diş fırçalamak, göz damlası damlatmak, kan vermek / kan tahlili yaptırmak.",
                "Astım spreyi, dil altı hapı (yutulmadan emilen) ve besleyici olmayan aşı/iğneler (Diyanet fetvasına göre bozmaz).",
                "Fidye: İyileşme ümidi olmayan kronik hastalık veya ileri yaşlılık sebebiyle oruç tutamayanlar, her gün için bir fitre miktarı fidye verir."
            )
        ),

        // ZEKÂT
        FiqhTopic(
            id = "zekat_sartlari",
            category = FiqhCategory.ZEKAT,
            title = "Zekâtın Farz Olma Şartları ve Nisap",
            summary = "Kimlere zekât farzdır ve nisap miktarı nasıl hesaplanır?",
            bullets = listOf(
                "Şartlar: Müslüman, akıllı, ergen ve hür olmak; temel ihtiyaçlar ve borçlar çıktıktan sonra nisap miktarı artıcı (nâmî) mala sahip olmak ve üzerinden 1 kamerî (Hicrî) yıl geçmek.",
                "Nisap Miktarı: 80,18 gram altın (veya bu değerde nakit, döviz, ticaret malı) ya da 561 gram gümüş.",
                "Zekât Oranı: Nakit, altın, gümüş, döviz ve ticaret mallarında kırkta bir (%2,5). Toprak ürünlerinde (öşür) sulama masrafsızsa 1/10 (%10), masraflıysa 1/20 (%5)."
            )
        ),
        FiqhTopic(
            id = "zekat_kimlere",
            category = FiqhCategory.ZEKAT,
            title = "Zekât Kimlere Verilir ve Kimlere Verilmez?",
            summary = "Tevbe Suresi 60. ayete göre zekât verilebilecek ve verilemeyecek kimseler:",
            bullets = listOf(
                "Verilebilen 8 Sınıf: Fakirler, miskinler (düşkünler), zekât memurları, müellefe-i kulûb, kölelikten kurtulacaklar, borçlular, Allah yolunda olanlar (ilim/hizmet), yolda kalmış yolcular.",
                "Verilemeyenler: Anne, baba, dede, nine (usul); evlat ve torunlar (füru); karı-koca birbirine; zengin (nisap miktarı mala sahip) kimseler; cami, yol, köprü gibi kurumlara doğrudan (kişiye temlik şarttır).",
                "Öncelik: Kardeş, amca, hala, dayı, teyze ve yeğen gibi ihtiyaç sahibi yakın akrabalara zekât vermek daha faziletlidir."
            )
        ),

        // TEMEL İBADETLER
        FiqhTopic(
            id = "iman_islam_sartlari",
            category = FiqhCategory.TEMEL,
            title = "İmanın ve İslam'ın Şartları",
            summary = "Her Müslümanın bilmesi gereken temel inanç ve ibadet esasları:",
            bullets = listOf(
                "İmanın 6 Şartı: Allah'a, meleklerine, kitaplarına, peygamberlerine, ahiret gününe, kadere (hayır ve şerrin Allah'tan olduğuna) iman etmek.",
                "İslam'ın 5 Şartı: Kelime-i şehâdet getirmek, beş vakit namaz kılmak, zekât vermek, Ramazan orucunu tutmak, gücü yetenin ömründe bir kez hacca gitmesi.",
                "Kurban ve Fitre: Nisap miktarı mala sahip olanlara Kurban Bayramı'nda kurban kesmek (Hanefî'de vacip) ve Ramazan'da fitre (fıtır sadakası) vermek vaciptir."
            )
        )
    )

    val tesbihPresets: List<TesbihPreset> = listOf(
        TesbihPreset("Sübhanallah", "سُبْحَانَ اللّٰهِ", "Allah tüm eksikliklerden münezzehtir", 33),
        TesbihPreset("Elhamdülillah", "اَلْحَمْدُ لِلّٰهِ", "Hamd Allah'a mahsustur", 33),
        TesbihPreset("Allahu Ekber", "اَللّٰهُ اَكْبَرُ", "Allah en büyüktür", 33),
        TesbihPreset("Lâ ilâhe illallah", "لَا اِلٰهَ اِلَّا اللّٰهُ", "Allah'tan başka ilah yoktur", 100),
        TesbihPreset("Estağfirullah", "اَسْتَغْفِرُ اللّٰهَ", "Allah'tan bağışlanma dilerim", 100),
        TesbihPreset("Salavat-ı Şerife", "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ", "Allah'ım, Muhammed'e (s.a.v.) salât eyle", 100)
    )

    private val LAST_OFFICIAL_DIYANET_DATE: LocalDate = LocalDate.of(2030, 12, 31)

    /**
     * Verified official T.C. Diyanet İşleri Başkanlığı Religious Days Calendar (2026–2030).
     * Kandil dates correspond to the official evening on which each blessed night begins.
     */
    val officialDiyanetDays: List<ReligiousDayItem> = listOf(
        // 2026 (Hicri 1448)
        ReligiousDayItem("Üç Ayların Başlangıcı", LocalDate.of(2026, 12, 10), "1 Recep 1448"),
        ReligiousDayItem("Regaip Kandili", LocalDate.of(2026, 12, 10), "Recep Ayının İlk Cuma Gecesi"),

        // 2027 (Hicri 1448–1449)
        ReligiousDayItem("Miraç Kandili", LocalDate.of(2027, 1, 4), "26 Recep 1448 akşamı"),
        ReligiousDayItem("Berat Kandili", LocalDate.of(2027, 1, 22), "14 Şaban 1448 akşamı"),
        ReligiousDayItem("Ramazan Başlangıcı", LocalDate.of(2027, 2, 8), "1 Ramazan 1448"),
        ReligiousDayItem("Kadir Gecesi", LocalDate.of(2027, 3, 5), "26 Ramazan 1448 akşamı"),
        ReligiousDayItem("Ramazan Bayramı Arefesi", LocalDate.of(2027, 3, 8), "29 Ramazan 1448"),
        ReligiousDayItem("Ramazan Bayramı (1. Gün)", LocalDate.of(2027, 3, 9), "1 Şevval 1448"),
        ReligiousDayItem("Kurban Bayramı Arefesi", LocalDate.of(2027, 5, 15), "9 Zilhicce 1448"),
        ReligiousDayItem("Kurban Bayramı (1. Gün)", LocalDate.of(2027, 5, 16), "10 Zilhicce 1448"),
        ReligiousDayItem("Hicri Yılbaşı (1449)", LocalDate.of(2027, 6, 6), "1 Muharrem 1449"),
        ReligiousDayItem("Aşure Günü", LocalDate.of(2027, 6, 15), "10 Muharrem 1449"),
        ReligiousDayItem("Mevlid Kandili", LocalDate.of(2027, 8, 13), "11 Rebiülevvel 1449 akşamı"),
        ReligiousDayItem("Üç Ayların Başlangıcı", LocalDate.of(2027, 11, 29), "1 Recep 1449"),
        ReligiousDayItem("Regaip Kandili", LocalDate.of(2027, 12, 2), "4 Recep 1449 akşamı"),
        ReligiousDayItem("Miraç Kandili", LocalDate.of(2027, 12, 24), "26 Recep 1449 akşamı"),

        // 2028 (Hicri 1449–1450)
        ReligiousDayItem("Berat Kandili", LocalDate.of(2028, 1, 11), "14 Şaban 1449 akşamı"),
        ReligiousDayItem("Ramazan Başlangıcı", LocalDate.of(2028, 1, 28), "1 Ramazan 1449"),
        ReligiousDayItem("Kadir Gecesi", LocalDate.of(2028, 2, 22), "26 Ramazan 1449 akşamı"),
        ReligiousDayItem("Ramazan Bayramı Arefesi", LocalDate.of(2028, 2, 25), "29 Ramazan 1449"),
        ReligiousDayItem("Ramazan Bayramı (1. Gün)", LocalDate.of(2028, 2, 26), "1 Şevval 1449"),
        ReligiousDayItem("Kurban Bayramı Arefesi", LocalDate.of(2028, 5, 4), "9 Zilhicce 1449"),
        ReligiousDayItem("Kurban Bayramı (1. Gün)", LocalDate.of(2028, 5, 5), "10 Zilhicce 1449"),
        ReligiousDayItem("Hicri Yılbaşı (1450)", LocalDate.of(2028, 5, 25), "1 Muharrem 1450"),
        ReligiousDayItem("Aşure Günü", LocalDate.of(2028, 6, 3), "10 Muharrem 1450"),
        ReligiousDayItem("Mevlid Kandili", LocalDate.of(2028, 8, 2), "11 Rebiülevvel 1450 akşamı"),
        ReligiousDayItem("Üç Ayların Başlangıcı", LocalDate.of(2028, 11, 18), "1 Recep 1450"),
        ReligiousDayItem("Regaip Kandili", LocalDate.of(2028, 11, 23), "Recep Ayının İlk Cuma Gecesi"),
        ReligiousDayItem("Miraç Kandili", LocalDate.of(2028, 12, 13), "26 Recep 1450 akşamı"),
        ReligiousDayItem("Berat Kandili", LocalDate.of(2028, 12, 30), "14 Şaban 1450 akşamı"),

        // 2029 (Hicri 1450–1451)
        ReligiousDayItem("Ramazan Başlangıcı", LocalDate.of(2029, 1, 16), "1 Ramazan 1450"),
        ReligiousDayItem("Kadir Gecesi", LocalDate.of(2029, 2, 10), "26 Ramazan 1450 akşamı"),
        ReligiousDayItem("Ramazan Bayramı Arefesi", LocalDate.of(2029, 2, 13), "29 Ramazan 1450"),
        ReligiousDayItem("Ramazan Bayramı (1. Gün)", LocalDate.of(2029, 2, 14), "1 Şevval 1450"),
        ReligiousDayItem("Kurban Bayramı Arefesi", LocalDate.of(2029, 4, 23), "9 Zilhicce 1450"),
        ReligiousDayItem("Kurban Bayramı (1. Gün)", LocalDate.of(2029, 4, 24), "10 Zilhicce 1450"),
        ReligiousDayItem("Hicri Yılbaşı (1451)", LocalDate.of(2029, 5, 14), "1 Muharrem 1451"),
        ReligiousDayItem("Aşure Günü", LocalDate.of(2029, 5, 23), "10 Muharrem 1451"),
        ReligiousDayItem("Mevlid Kandili", LocalDate.of(2029, 7, 23), "11 Rebiülevvel 1451 akşamı"),
        ReligiousDayItem("Üç Ayların Başlangıcı", LocalDate.of(2029, 11, 7), "1 Recep 1451"),
        ReligiousDayItem("Regaip Kandili", LocalDate.of(2029, 11, 8), "2 Recep 1451 akşamı"),
        ReligiousDayItem("Miraç Kandili", LocalDate.of(2029, 12, 2), "26 Recep 1451 akşamı"),
        ReligiousDayItem("Berat Kandili", LocalDate.of(2029, 12, 20), "14 Şaban 1451 akşamı"),

        // 2030 (Hicri 1451–1452)
        ReligiousDayItem("Ramazan Başlangıcı", LocalDate.of(2030, 1, 5), "1 Ramazan 1451"),
        ReligiousDayItem("Kadir Gecesi", LocalDate.of(2030, 1, 30), "26 Ramazan 1451 akşamı"),
        ReligiousDayItem("Ramazan Bayramı Arefesi", LocalDate.of(2030, 2, 3), "30 Ramazan 1451"),
        ReligiousDayItem("Ramazan Bayramı (1. Gün)", LocalDate.of(2030, 2, 4), "1 Şevval 1451"),
        ReligiousDayItem("Kurban Bayramı Arefesi", LocalDate.of(2030, 4, 12), "9 Zilhicce 1451"),
        ReligiousDayItem("Kurban Bayramı (1. Gün)", LocalDate.of(2030, 4, 13), "10 Zilhicce 1451"),
        ReligiousDayItem("Hicri Yılbaşı (1452)", LocalDate.of(2030, 5, 3), "1 Muharrem 1452"),
        ReligiousDayItem("Aşure Günü", LocalDate.of(2030, 5, 12), "10 Muharrem 1452"),
        ReligiousDayItem("Mevlid Kandili", LocalDate.of(2030, 7, 12), "11 Rebiülevvel 1452 akşamı"),
        ReligiousDayItem("Üç Ayların Başlangıcı", LocalDate.of(2030, 10, 28), "1 Recep 1452"),
        ReligiousDayItem("Regaip Kandili", LocalDate.of(2030, 10, 31), "4 Recep 1452 akşamı"),
        ReligiousDayItem("Miraç Kandili", LocalDate.of(2030, 11, 22), "26 Recep 1452 akşamı"),
        ReligiousDayItem("Berat Kandili", LocalDate.of(2030, 12, 9), "14 Şaban 1452 akşamı"),
        ReligiousDayItem("Ramazan Başlangıcı", LocalDate.of(2030, 12, 26), "1 Ramazan 1452")
    )

    /**
     * Generates all 13 annual religious days for any Hijri year beyond the official 2026–2030 Diyanet table
     * so Kandil reminders and the Religious Days calendar continue automatically without any year limit.
     */
    fun generateHijriYearReligiousDays(hijriYear: Int): List<ReligiousDayItem> {
        val recepStart = HijriCalendarConverter.hijriToGregorian(hijriYear, 7, 1)
        val regaipDate = recepStart.with(TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY))
        val ramazanBayram = HijriCalendarConverter.hijriToGregorian(hijriYear, 10, 1)
        return listOf(
            ReligiousDayItem(
                name = "Hicri Yılbaşı ($hijriYear)",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 1, 1),
                hijriNote = "1 Muharrem $hijriYear • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Aşure Günü",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 1, 10),
                hijriNote = "10 Muharrem $hijriYear • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Mevlid Kandili",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 3, 11),
                hijriNote = "11 Rebiülevvel $hijriYear akşamı • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Üç Ayların Başlangıcı",
                date = recepStart,
                hijriNote = "1 Recep $hijriYear • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Regaip Kandili",
                date = regaipDate,
                hijriNote = "Recep ilk Cuma gecesi ($hijriYear) • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Miraç Kandili",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 7, 26),
                hijriNote = "26 Recep $hijriYear akşamı • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Berat Kandili",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 8, 14),
                hijriNote = "14 Şaban $hijriYear akşamı • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Ramazan Başlangıcı",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 9, 1),
                hijriNote = "1 Ramazan $hijriYear • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Kadir Gecesi",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 9, 26),
                hijriNote = "26 Ramazan $hijriYear akşamı • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Ramazan Bayramı Arefesi",
                date = ramazanBayram.minusDays(1),
                hijriNote = "Ramazan son günü ($hijriYear) • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Ramazan Bayramı (1. Gün)",
                date = ramazanBayram,
                hijriNote = "1 Şevval $hijriYear • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Kurban Bayramı Arefesi",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 12, 9),
                hijriNote = "9 Zilhicce $hijriYear • Hicri hesap",
                isEstimated = true
            ),
            ReligiousDayItem(
                name = "Kurban Bayramı (1. Gün)",
                date = HijriCalendarConverter.hijriToGregorian(hijriYear, 12, 10),
                hijriNote = "10 Zilhicce $hijriYear • Hicri hesap",
                isEstimated = true
            )
        )
    }

    /**
     * Precomputed sorted Religious Days calendar spanning 2026–2040
     * (official Diyanet 2026–2030 + automatic Hijri continuation 2031–2040).
     */
    val religiousDays: List<ReligiousDayItem> by lazy {
        val generated2031To2040 = (1452..1462)
            .flatMap { generateHijriYearReligiousDays(it) }
            .filter { it.date.isAfter(LAST_OFFICIAL_DIYANET_DATE) && it.date.year <= 2040 }
        (officialDiyanetDays + generated2031To2040).sortedBy { it.date }
    }

    /**
     * Returns the next [limit] upcoming religious days on or after [fromDate],
     * automatically generating future Hijri years even well beyond 2040 so the calendar never expires.
     */
    fun upcomingReligiousDays(fromDate: LocalDate, limit: Int = 16): List<ReligiousDayItem> {
        val safeLimit = limit.coerceIn(1, 200)
        val cached = religiousDays.filter { !it.date.isBefore(fromDate) }
        if (cached.size >= safeLimit) return cached.take(safeLimit)

        val result = cached.toMutableList()
        var nextHijriYear = maxOf(
            1463,
            HijriCalendarConverter.gregorianToHijri(fromDate).year - 1
        )
        var guard = 0
        while (result.size < safeLimit && guard < 25) {
            val yearEvents = generateHijriYearReligiousDays(nextHijriYear)
                .filter { !it.date.isBefore(fromDate) && it.date.isAfter(LAST_OFFICIAL_DIYANET_DATE) }
            for (ev in yearEvents) {
                if (result.none { it.date == ev.date && it.name == ev.name }) {
                    result.add(ev)
                }
            }
            nextHijriYear++
            guard++
        }
        return result.sortedBy { it.date }.take(safeLimit)
    }
}
