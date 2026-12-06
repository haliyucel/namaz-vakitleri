package com.namazvakti.app.data

import com.namazvakti.app.model.PrayerType
import java.time.LocalDate

data class DailyWisdom(
    val ayahText: String,
    val ayahSource: String,
    val hadithText: String,
    val hadithSource: String,
    val duaTitle: String,
    val duaText: String
)

data class PrayerRecitation(
    val id: String,
    val title: String,
    val subtitle: String,
    val arabic: String,
    val transliteration: String,
    val translation: String
)

data class TesbihatStep(
    val order: Int,
    val title: String,
    val countLabel: String,
    val targetCount: Int,
    val arabic: String,
    val transliteration: String,
    val meaning: String
)

data class DailyDhikrItem(
    val id: String,
    val title: String,
    val timing: String,
    val targetCount: Int,
    val arabic: String,
    val transliteration: String,
    val meaning: String
)

data class EsmaItem(
    val number: Int,
    val arabic: String,
    val nameTr: String,
    val meaningTr: String
)

/**
 * Curated 100% offline Turkish Islamic library:
 * - Daily Ayah / Hadith / Dua cards
 * - Namaz Duaları (Sübhaneke -> Kunut 2)
 * - Kısa Sureler (Fatiha, Ayetel Kürsi, Fil -> Nâs)
 * - Namaz Sonrası Tesbihat (vakte göre)
 * - Sabah-Akşam Zikirleri
 * - 99 Esmaü'l-Hüsna
 */
object IslamicLibraryData {

    fun dailyWisdomFor(date: LocalDate): DailyWisdom {
        val idx = ((date.year * 366 + date.dayOfYear) % dailyWisdomList.size + dailyWisdomList.size) % dailyWisdomList.size
        return dailyWisdomList[idx]
    }

    val dailyWisdomList: List<DailyWisdom> = listOf(
        DailyWisdom(
            ayahText = "Şüphesiz namaz, müminlere vakitleri belirlenmiş bir farzdır.",
            ayahSource = "Nisâ Suresi, 103",
            hadithText = "Amellerin Allah'a en sevimli olanı, vaktinde kılınan namazdır.",
            hadithSource = "Buhârî, Mevâkît 5",
            duaTitle = "Hidayet ve Sebat Duası",
            duaText = "Ey kalpleri evirip çeviren Allah'ım! Kalbimi dinin üzere sabit kıl."
        ),
        DailyWisdom(
            ayahText = "Bilesiniz ki, kalpler ancak Allah'ı anmakla huzur bulur.",
            ayahSource = "Ra'd Suresi, 28",
            hadithText = "Kulun Rabbine en yakın olduğu an, secde hâlidir. O hâlde secdede çok dua edin.",
            hadithSource = "Müslim, Salât 215",
            duaTitle = "Huzur ve Şükür Duası",
            duaText = "Allah'ım! Seni anmak, sana şükretmek ve sana güzelce ibadet etmek için bana yardım eyle."
        ),
        DailyWisdom(
            ayahText = "Ey iman edenler! Sabır ve namaz ile Allah'tan yardım dileyin. Şüphesiz Allah sabredenlerle beraberdir.",
            ayahSource = "Bakara Suresi, 153",
            hadithText = "İnsanların en hayırlısı, insanlara en faydalı olanıdır.",
            hadithSource = "Taberânî, el-Mu'cemü'l-Evsat 6/58",
            duaTitle = "Sabır ve Yardım Duası",
            duaText = "Rabbimiz! Üzerimize sabır yağdır, ayaklarımızı sağlam bastır ve bizi hayırda muvaffak kıl."
        ),
        DailyWisdom(
            ayahText = "Muhakkak ki zorlukla beraber bir kolaylık vardır.",
            ayahSource = "İnşirâh Suresi, 5-6",
            hadithText = "Kolaylaştırınız, zorlaştırmayınız; müjdeleyiniz, nefret ettirmeyiniz.",
            hadithSource = "Buhârî, İlim 11",
            duaTitle = "Kolaylık Duası",
            duaText = "Rabbim! Göğsüme genişlik ver, işimi bana kolaylaştır."
        ),
        DailyWisdom(
            ayahText = "Namazı dosdoğru kılın, zekâtı verin ve rükû edenlerle birlikte siz de rükû edin.",
            ayahSource = "Bakara Suresi, 43",
            hadithText = "Beş vakit namaz, birinizin kapısının önünden akan ve içinde günde beş kez yıkandığı bol sulu bir nehir gibidir.",
            hadithSource = "Buhârî, Mevâkît 6",
            duaTitle = "Namaza Devam Duası",
            duaText = "Rabbim! Beni ve soyumdan gelecekleri namazı devamlı kılanlardan eyle; duamı kabul buyur."
        ),
        DailyWisdom(
            ayahText = "Kullarım sana beni sorduğunda bilsinler ki ben onlara çok yakınım. Bana dua ettiğinde dua edenin duasına icabet ederim.",
            ayahSource = "Bakara Suresi, 186",
            hadithText = "Dua ibadetin özüdür.",
            hadithSource = "Tirmizî, Deavât 1",
            duaTitle = "Dünya ve Ahiret İyiliği",
            duaText = "Rabbimiz! Bize dünyada da iyilik ver, ahirette de iyilik ver ve bizi ateş azabından koru."
        ),
        DailyWisdom(
            ayahText = "Allah hiç kimseye gücünün üstünde bir yük yüklemez.",
            ayahSource = "Bakara Suresi, 286",
            hadithText = "Müminin durumu ne hoştur! Her hâli onun için hayırdır; sevinç gelirse şükreder, sıkıntı gelirse sabreder.",
            hadithSource = "Müslim, Zühd 64",
            duaTitle = "Af ve Mağfiret Duası",
            duaText = "Rabbimiz! Unutur ya da yanılırsak bizi sorumlu tutma; bize merhamet eyle ve bizi bağışla."
        ),
        DailyWisdom(
            ayahText = "Şüphesiz namaz, hayâsızlıktan ve kötülükten alıkoyar. Allah'ı anmak elbette en büyük ibadettir.",
            ayahSource = "Ankebût Suresi, 45",
            hadithText = "Temizlik imanın yarısıdır.",
            hadithSource = "Müslim, Tahâret 1",
            duaTitle = "Güzel Ahlak Duası",
            duaText = "Allah'ım! Yaratılışımı güzel kıldığın gibi ahlakımı da güzelleştir."
        ),
        DailyWisdom(
            ayahText = "Eğer şükrederseniz elbette size nimetimi artırırım.",
            ayahSource = "İbrâhîm Suresi, 7",
            hadithText = "İnsanlara teşekkür etmeyen, Allah'a şükretmiş olmaz.",
            hadithSource = "Ebû Dâvûd, Edeb 11",
            duaTitle = "Bereket ve Afiyet Duası",
            duaText = "Allah'ım! Senden faydalı ilim, helal rızık ve kabul olunmuş amel dilerim."
        ),
        DailyWisdom(
            ayahText = "Rabbiniz buyurdu ki: Bana dua edin, size karşılık vereyim.",
            ayahSource = "Mü'min Suresi, 60",
            hadithText = "Güzel söz sadakadır.",
            hadithSource = "Buhârî, Edeb 34",
            duaTitle = "Gönül Ferahlığı Duası",
            duaText = "Allah'ım! Kederden, üzüntüden, acizlikten ve tembellikten sana sığınırım."
        ),
        DailyWisdom(
            ayahText = "Kim Allah'a tevekkül ederse, O ona yeter.",
            ayahSource = "Talâk Suresi, 3",
            hadithText = "Allah'a hakkıyla tevekkül etseydiniz, sabah aç çıkıp akşam tok dönen kuşları rızıklandırdığı gibi sizi de rızıklandırırdı.",
            hadithSource = "Tirmizî, Zühd 33",
            duaTitle = "Tevekkül Duası",
            duaText = "Allah bana yeter; O'ndan başka ilah yoktur. Ben yalnız O'na tevekkül ettim."
        ),
        DailyWisdom(
            ayahText = "Allah'ın rahmetinden ümit kesmeyin. Şüphesiz Allah bütün günahları bağışlar.",
            ayahSource = "Zümer Suresi, 53",
            hadithText = "Her âdemoğlu hata eder; hata edenlerin en hayırlısı ise tövbe edenlerdir.",
            hadithSource = "Tirmizî, Kıyâmet 49",
            duaTitle = "Tövbe ve İstiğfar Duası",
            duaText = "Allah'ım! Sen affedicisin, affetmeyi seversin; beni de affet."
        ),
        DailyWisdom(
            ayahText = "İyilikle kötülük bir olmaz. Sen kötülüğü en güzel olanla sav.",
            ayahSource = "Fussilet Suresi, 34",
            hadithText = "Merhamet etmeyene merhamet olunmaz.",
            hadithSource = "Buhârî, Edeb 18",
            duaTitle = "Merhamet ve Kardeşlik Duası",
            duaText = "Rabbimiz! Bizi ve bizden önce iman etmiş kardeşlerimizi bağışla; kalplerimizde müminlere karşı kin bırakma."
        ),
        DailyWisdom(
            ayahText = "Müminler ancak kardeştirler. Öyleyse kardeşlerinizin arasını düzeltin.",
            ayahSource = "Hucurât Suresi, 10",
            hadithText = "Sizden biriniz kendisi için arzu ettiğini mümin kardeşi için de arzu etmedikçe kâmil imana eremez.",
            hadithSource = "Buhârî, Îmân 7",
            duaTitle = "Aile ve Huzur Duası",
            duaText = "Rabbimiz! Bize göz aydınlığı olacak eşler ve nesiller ihsan eyle, bizi takva sahiplerine öncü kıl."
        ),
        DailyWisdom(
            ayahText = "O, hanginizin daha güzel amel yapacağını sınamak için ölümü ve hayatı yaratandır.",
            ayahSource = "Mülk Suresi, 2",
            hadithText = "İki nimet vardır ki insanların çoğu bunlarda aldanmıştır: Sağlık ve boş vakit.",
            hadithSource = "Buhârî, Rikâk 1",
            duaTitle = "Ömür Bereketi Duası",
            duaText = "Allah'ım! Ömrümün en hayırlı anını sonu, amelimin en hayırlısını sonuç kısmı kıl."
        ),
        DailyWisdom(
            ayahText = "Beni anın ki ben de sizi anayım; bana şükredin, nankörlük etmeyin.",
            ayahSource = "Bakara Suresi, 152",
            hadithText = "Dile hafif, mizanda ağır ve Rahmân'a sevgili iki söz vardır: Sübhânallâhi ve bi-hamdihî, Sübhânallâhi'l-azîm.",
            hadithSource = "Buhârî, Deavât 65",
            duaTitle = "Zikir ve Tesbih Duası",
            duaText = "Allah'ım! Dilimi zikrinle, kalbimi sevginle ve hayatımı rızanla bereketlendir."
        ),
        DailyWisdom(
            ayahText = "Ey iman edenler! Cuma günü namaz için çağrı yapıldığı zaman hemen Allah'ın zikrine koşun.",
            ayahSource = "Cuma Suresi, 9",
            hadithText = "Üzerine güneşin doğduğu en hayırlı gün Cuma günüdür.",
            hadithSource = "Müslim, Cum'a 18",
            duaTitle = "Hayırlı Kazanç ve Bereket Duası",
            duaText = "Allah'ım! Beni helal rızkınla haramdan koru ve lütfunla senden başkasına muhtaç etme."
        ),
        DailyWisdom(
            ayahText = "Rabbinizden bağışlanma dileyin, sonra O'na tövbe edin; şüphesiz Rabbim çok merhametlidir, çok sevendir.",
            ayahSource = "Hûd Suresi, 90",
            hadithText = "Kim bana bir kez salât getirirse, Allah ona on rahmet eder.",
            hadithSource = "Müslim, Salât 70",
            duaTitle = "Salavat ve Şefaat Duası",
            duaText = "Allah'ım! Efendimiz Muhammed'e (s.a.v.) ve âline salât ve selâm eyle; bizi şefaatine nail kıl."
        ),
        DailyWisdom(
            ayahText = "Şüphesiz Allah, adaleti, iyilik yapmayı ve yakınlara yardım etmeyi emreder.",
            ayahSource = "Nahl Suresi, 90",
            hadithText = "Veren el, alan elden üstündür.",
            hadithSource = "Buhârî, Zekât 18",
            duaTitle = "Cömertlik ve Paylaşma Duası",
            duaText = "Allah'ım! Bize verdiğin nimetleri hayır yolunda paylaşmayı ve bereketini görmeyi nasip eyle."
        ),
        DailyWisdom(
            ayahText = "De ki: Rabbim! İlmimi artır.",
            ayahSource = "Tâ-Hâ Suresi, 114",
            hadithText = "İlim öğrenmek için yola çıkan kimseye Allah cennet yolunu kolaylaştırır.",
            hadithSource = "Müslim, Zikir 39",
            duaTitle = "İlim ve Hikmet Duası",
            duaText = "Allah'ım! Bana öğrettiğinle beni faydalandır, fayda verecek ilmi öğret ve ilmimi artır."
        ),
        DailyWisdom(
            ayahText = "Göklerin ve yerin yaratılışında, gece ile gündüzün birbiri ardınca gelişinde akıl sahipleri için elbette ibretler vardır.",
            ayahSource = "Âl-i İmrân Suresi, 190",
            hadithText = "Kardeşinin yüzüne tebessüm etmen senin için bir sadakadır.",
            hadithSource = "Tirmizî, Birr 36",
            duaTitle = "Tefekkür Duası",
            duaText = "Rabbimiz! Sen bunu boşuna yaratmadın, seni tenzih ederiz; bizi ateş azabından koru."
        )
    )

    val namazDualari: List<PrayerRecitation> = listOf(
        PrayerRecitation(
            id = "subhaneke",
            title = "Sübhaneke Duası",
            subtitle = "İlk rekâtta iftitah tekbirinden sonra okunur",
            arabic = "سُبْحَانَكَ اللّٰهُمَّ وَبِحَمْدِكَ وَتَبَارَكَ اسْمُكَ وَتَعَالٰى جَدُّكَ (وَجَلَّ ثَنَاؤُكَ) وَلَا اِلٰهَ غَيْرُكَ",
            transliteration = "Sübhânekellâhümme ve bi hamdik. Ve tebârakesmük. Ve teâlâ ceddük. (Ve celle senâük.*) Ve lâ ilâhe ğayrük.",
            translation = "Allah'ım! Sen eksik sıfatlardan uzaksın, seni daima hamdinle anarım. Senin adın mübarektir, şanın yücedir. Senden başka ilah yoktur. (*Ve celle senâük yalnızca cenaze namazında okunur.)"
        ),
        PrayerRecitation(
            id = "ettehiyyatu",
            title = "Ettehiyyâtü (Tahiyyât)",
            subtitle = "İlk ve son oturuşlarda okunur",
            arabic = "اَلتَّحِيَّاتُ لِلّٰهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ اَلسَّلَامُ عَلَيْكَ اَيُّهَا النَّبِيُّ وَرَحْمَةُ اللّٰهِ وَبَرَكَاتُهُ اَلسَّلَامُ عَلَيْنَا وَعَلٰى عِبَادِ اللّٰهِ الصَّالِحِينَ اَشْهَدُ اَنْ لَا اِلٰهَ اِلَّا اللّٰهُ وَاَشْهَدُ اَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
            transliteration = "Ettehiyyâtü lillâhi vessalevâtü vettayyibât. Esselâmü aleyke eyyühen-nebiyyü ve rahmetullâhi ve berekâtüh. Esselâmü aleynâ ve alâ ibâdillâhis-sâlihîn. Eşhedü en lâ ilâhe illallâh ve eşhedü enne Muhammeden abdühû ve rasûlüh.",
            translation = "Her türlü hürmet, salavat ve bütün iyilikler Allah'a mahsustur. Ey Peygamber! Allah'ın selâmı, rahmeti ve bereketi senin üzerine olsun. Selâm bizim ve Allah'ın salih kullarının üzerine olsun. Şahitlik ederim ki Allah'tan başka ilah yoktur ve yine şahitlik ederim ki Muhammed O'nun kulu ve elçisidir."
        ),
        PrayerRecitation(
            id = "salli",
            title = "Allahümme Salli",
            subtitle = "Son oturuşta Ettehiyyâtü'den sonra okunur",
            arabic = "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ وَعَلٰى اٰلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلٰى اِبْرَاهِيمَ وَعَلٰى اٰلِ اِبْرَاهِيمَ اِنَّكَ حَمِيدٌ مَجِيدٌ",
            transliteration = "Allâhümme salli alâ Muhammedin ve alâ âli Muhammed. Kemâ salleyte alâ İbrâhîme ve alâ âli İbrâhîm. İnneke hamîdün mecîd.",
            translation = "Allah'ım! İbrahim'e ve İbrahim'in ailesine rahmet ettiğin gibi, Muhammed'e ve Muhammed'in ailesine de rahmet eyle. Şüphesiz sen övgüye layıksın, şanın yücedir."
        ),
        PrayerRecitation(
            id = "barik",
            title = "Allahümme Bârik",
            subtitle = "Son oturuşta Salli'den sonra okunur",
            arabic = "اَللّٰهُمَّ بَارِكْ عَلٰى مُحَمَّدٍ وَعَلٰى اٰلِ مُحَمَّدٍ كَمَا بَارَكْتَ عَلٰى اِبْرَاهِيمَ وَعَلٰى اٰلِ اِبْرَاهِيمَ اِنَّكَ حَمِيدٌ مَجِيدٌ",
            transliteration = "Allâhümme bârik alâ Muhammedin ve alâ âli Muhammed. Kemâ bârekte alâ İbrâhîme ve alâ âli İbrâhîm. İnneke hamîdün mecîd.",
            translation = "Allah'ım! İbrahim'e ve İbrahim'in ailesine bereket verdiğin gibi, Muhammed'e ve Muhammed'in ailesine de bereket ver. Şüphesiz sen övgüye layıksın, şanın yücedir."
        ),
        PrayerRecitation(
            id = "rabbena_atina",
            title = "Rabbenâ Âtinâ",
            subtitle = "Son oturuşta selâmdan önce okunur",
            arabic = "رَبَّنَا اٰتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْاٰخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
            transliteration = "Rabbenâ âtinâ fid-dünyâ haseneten ve fil-âhirati haseneten ve kınâ azâben-nâr.",
            translation = "Rabbimiz! Bize dünyada da iyilik ver, ahirette de iyilik ver ve bizi ateş azabından koru."
        ),
        PrayerRecitation(
            id = "rabbenagfirli",
            title = "Rabbenâğfirlî",
            subtitle = "Son oturuşta Rabbenâ Âtinâ'dan sonra okunur",
            arabic = "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
            transliteration = "Rabbenağfirlî ve li-vâlideyye ve lil-mü'minîne yevme yekûmül-hisâb.",
            translation = "Rabbimiz! Hesap gününde beni, anne-babamı ve bütün müminleri bağışla."
        ),
        PrayerRecitation(
            id = "kunut_1",
            title = "Kunut Duası 1",
            subtitle = "Vitir namazının 3. rekâtında rükûdan önce okunur",
            arabic = "اَللّٰهُمَّ اِنَّا نَسْتَعِينُكَ وَنَسْتَغْفِرُكَ وَنَسْتَهْدِيكَ وَنُؤْمِنُ بِكَ وَنَتُوبُ اِلَيْكَ وَنَتَوَكَّلُ عَلَيْكَ وَنُثْنِي عَلَيْكَ الْخَيْرَ كُلَّهُ نَشْكُرُكَ وَلَا نَكْفُرُكَ وَنَخْلَعُ وَنَتْرُكُ مَنْ يَفْجُرُكَ",
            transliteration = "Allâhümme innâ nesteînüke ve nestağfirüke ve nestehdîk. Ve nü'minü bike ve netûbü ileyk. Ve netevekkelü aleyke ve nüsnî aleykel-hayra küllehû neşkürüke ve lâ nekfürük. Ve nahleu ve netrükü men yefcürük.",
            translation = "Allah'ım! Senden yardım ister, günahlarımızı bağışlamanı ve hidayetini dileriz. Sana inanır, sana tövbe eder, sana güveniriz. Bütün hayırlarla seni över, sana şükreder, nankörlük etmeyiz. Sana isyan edenden uzaklaşırız."
        ),
        PrayerRecitation(
            id = "kunut_2",
            title = "Kunut Duası 2",
            subtitle = "Vitir namazında Kunut 1'den sonra okunur",
            arabic = "اَللّٰهُمَّ اِيَّاكَ نَعْبُدُ وَلَكَ نُصَلِّي وَنَسْجُدُ وَاِلَيْكَ نَسْعٰى وَنَحْفِدُ نَرْجُو رَحْمَتَكَ وَنَخْشٰى عَذَابَكَ اِنَّ عَذَابَكَ بِالْكُفَّارِ مُلْحِقٌ",
            transliteration = "Allâhümme iyyâke na'büdü ve leke nüsallî ve nescüdü ve ileyke nes'â ve nahfid. Nercû rahmeteke ve nahşâ azâbek. İnne azâbeke bil-küffâri mülhık.",
            translation = "Allah'ım! Yalnız sana kulluk eder, yalnız senin için namaz kılar ve secde ederiz. Yalnız sana koşar ve ibadetine çabalarız. Rahmetini umar, azabından korkarız. Şüphesiz senin azabın inkârcılara ulaşır."
        )
    )

    val kisaSureler: List<PrayerRecitation> = listOf(
        PrayerRecitation(
            id = "fatiha",
            title = "Fâtiha Suresi",
            subtitle = "Her rekâtta okunur • 7 ayet",
            arabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ ۝ اَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ ۝ اَلرَّحْمٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ اِيَّاكَ نَعْبُدُ وَاِيَّاكَ نَسْتَعِينُ ۝ اِهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ اَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
            transliteration = "Bismillâhirrahmânirrahîm. Elhamdü lillâhi rabbil-âlemîn. Errahmânirrahîm. Mâliki yevmiddîn. İyyâke na'büdü ve iyyâke nestaîn. İhdinassırâtal-müstakîm. Sırâtallezîne en'amte aleyhim ğayril-mağdûbi aleyhim ve leddâllîn.",
            translation = "Rahmân ve Rahîm olan Allah'ın adıyla. Hamd, âlemlerin Rabbi, Rahmân, Rahîm ve hesap gününün sahibi Allah'a mahsustur. Yalnız sana kulluk eder ve yalnız senden yardım dileriz. Bizi doğru yola; kendilerine nimet verdiklerinin yoluna ilet; gazaba uğrayanların ve sapkınların yoluna değil."
        ),
        PrayerRecitation(
            id = "ayetel_kursi",
            title = "Âyetü'l-Kürsî",
            subtitle = "Bakara Suresi 255. ayet • Namaz tesbihatı ve korunma",
            arabic = "اَللّٰهُ لَا اِلٰهَ اِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَاْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمٰوَاتِ وَمَا فِي الْاَرْضِ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ اِلَّا بِاِذْنِهِ يَعْلَمُ مَا بَيْنَ اَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ اِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمٰوَاتِ وَالْاَرْضَ وَلَا يَؤُدُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            transliteration = "Allâhü lâ ilâhe illâ hüvel-hayyül-kayyûm. Lâ te'huzühû sinetün ve lâ nevm. Lehû mâ fis-semâvâti ve mâ fil-ard. Men zellezî yeşfeu indehû illâ bi-iznih. Ya'lemü mâ beyne eydîhim ve mâ halfehüm. Ve lâ yuhîtûne bi-şey'in min ilmihî illâ bi-mâ şâe. Vesia kürsiyyühüs-semâvâti vel-ard. Ve lâ yeûdühû hıfzuhümâ ve hüvel-aliyyül-azîm.",
            translation = "Allah, kendisinden başka hiçbir ilah bulunmayandır; diridir, her şeyin varlığı O'na bağlıdır. O'nu ne uyuklama tutar ne de uyku. Göklerde ve yerde ne varsa O'nundur. İzni olmadan katında kim şefaat edebilir? O, kullarının önlerindekini ve arkalarındakini bilir. Onlar O'nun ilminden dilediğinden başkasını kavrayamazlar. O'nun kürsüsü gökleri ve yeri kuşatmıştır; onları koruyup gözetmek O'na ağır gelmez. O, yücedir, büyüktür."
        ),
        PrayerRecitation(
            id = "fil",
            title = "Fîl Suresi",
            subtitle = "105. Sure • 5 ayet",
            arabic = "اَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِاَصْحَابِ الْفِيلِ ۝ اَلَمْ يَجْعَلْ كَيْدَهُمْ فِي تَضْلِيلٍ ۝ وَاَرْسَلَ عَلَيْهِمْ طَيْرًا اَبَابِيلَ ۝ تَرْمِيهِمْ بِحِجَارَةٍ مِنْ سِجِّيلٍ ۝ فَجَعَلَهُمْ كَعَصْفٍ مَاْكُولٍ",
            transliteration = "Elem tera keyfe feale rabbüke bi-ashâbil-fîl. Elem yec'al keydehüm fî tadlîl. Ve ersele aleyhim tayran ebâbîl. Termîhim bi-hicâratin min siccîl. Fecealehüm ke-asfin me'kûl.",
            translation = "Rabbinin fil sahiplerine ne yaptığını görmedin mi? Onların tuzaklarını boşa çıkarmadı mı? Üzerlerine sürü sürü kuşlar gönderdi; onlara pişmiş çamurdan taşlar atıyorlardı. Nihayet onları yenilmiş ekin yaprağına çevirdi."
        ),
        PrayerRecitation(
            id = "kureys",
            title = "Kureyş Suresi",
            subtitle = "106. Sure • 4 ayet",
            arabic = "لِاِيلَافِ قُرَيْشٍ ۝ اِيلَافِهِمْ رِحْلَةَ الشِّتَاءِ وَالصَّيْفِ ۝ فَلْيَعْبُدُوا رَبَّ هٰذَا الْبَيْتِ ۝ اَلَّذِي اَطْعَمَهُمْ مِنْ جُوعٍ وَاٰمَنَهُمْ مِنْ خَوْفٍ",
            transliteration = "Li-îlâfi Kureyş. Îlâfihim rıhleteş-şitâi vessayf. Fel-ya'büdû rabbe hâzel-beyt. Ellezî at'amehüm min cûin ve âmenehüm min havf.",
            translation = "Kureyş'i ısındırıp alıştırdığı; onları kış ve yaz yolculuklarına alıştırdığı için, kendilerini açlıktan doyuran ve korkudan emin kılan bu Ev'in (Kâbe'nin) Rabbine kulluk etsinler."
        ),
        PrayerRecitation(
            id = "maun",
            title = "Mâûn Suresi",
            subtitle = "107. Sure • 7 ayet",
            arabic = "اَرَاَيْتَ الَّذِي يُكَذِّبُ بِالدِّينِ ۝ فَذٰلِكَ الَّذِي يَدُعُّ الْيَتِيمَ ۝ وَلَا يَحُضُّ عَلٰى طَعَامِ الْمِسْكِينِ ۝ فَوَيْلٌ لِلْمُصَلِّينَ ۝ اَلَّذِينَ هُمْ عَنْ صَلَاتِهِمْ سَاهُونَ ۝ اَلَّذِينَ هُمْ يُرَاؤُنَ ۝ وَيَمْنَعُونَ الْمَاعُونَ",
            transliteration = "Eraeytellezî yükezzibü biddîn. Fezâlikellezî yedu'ul-yetîm. Ve lâ yehuddu alâ taâmil-miskîn. Feveylün lil-musallîn. Ellezîne hüm an salâtihim sâhûn. Ellezîne hüm yürâûn. Ve yemneûnel-mâûn.",
            translation = "Hesap ve ceza gününü yalanlayanı gördün mü? İşte o, yetimi itip kakan, yoksulu doyurmaya önayak olmayan kimsedir. Yazıklar olsun o namaz kılanlara ki, onlar namazlarını ciddiye almazlar; gösteriş yaparlar ve ufak yardımlara bile engel olurlar."
        ),
        PrayerRecitation(
            id = "kevser",
            title = "Kevser Suresi",
            subtitle = "108. Sure • 3 ayet",
            arabic = "اِنَّا اَعْطَيْنَاكَ الْكَوْثَرَ ۝ فَصَلِّ لِرَبِّكَ وَانْحَرْ ۝ اِنَّ شَانِئَكَ هُوَ الْاَبْتَرُ",
            transliteration = "İnnâ a'taynâkel-kevser. Fesalli li-rabbike venhar. İnne şânieke hüvel-ebter.",
            translation = "Şüphesiz biz sana Kevser'i verdik. O hâlde Rabbin için namaz kıl ve kurban kes. Doğrusu sana buğzeden, soyu kesik olanın ta kendisidir."
        ),
        PrayerRecitation(
            id = "kafirun",
            title = "Kâfirûn Suresi",
            subtitle = "109. Sure • 6 ayet",
            arabic = "قُلْ يَا اَيُّهَا الْكَافِرُونَ ۝ لَا اَعْبُدُ مَا تَعْبُدُونَ ۝ وَلَا اَنْتُمْ عَابِدُونَ مَا اَعْبُدُ ۝ وَلَا اَنَا عَابِدٌ مَا عَبَدْتُمْ ۝ وَلَا اَنْتُمْ عَابِدُونَ مَا اَعْبُدُ ۝ لَكُمْ دِينُكُمْ وَلِيَ دِينِ",
            transliteration = "Kul yâ eyyühel-kâfirûn. Lâ a'büdü mâ ta'büdûn. Ve lâ entüm âbidûne mâ a'büd. Ve lâ ene âbidün mâ abedtüm. Ve lâ entüm âbidûne mâ a'büd. Leküm dînüküm veliye dîn.",
            translation = "De ki: Ey kâfirler! Ben sizin taptıklarınıza tapmam. Siz de benim kulluk ettiğime kulluk edecek değilsiniz. Ben sizin taptıklarınıza tapacak değilim. Siz de benim kulluk ettiğime kulluk edecek değilsiniz. Sizin dininiz size, benim dinim banadır."
        ),
        PrayerRecitation(
            id = "nasr",
            title = "Nasr Suresi",
            subtitle = "110. Sure • 3 ayet",
            arabic = "اِذَا جَاءَ نَصْرُ اللّٰهِ وَالْفَتْحُ ۝ وَرَاَيْتَ النَّاسَ يَدْخُلُونَ فِي دِينِ اللّٰهِ اَفْوَاجًا ۝ فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ اِنَّهُ كَانَ تَوَّابًا",
            transliteration = "İzâ câe nasrullâhi vel-feth. Ve raeyten-nâse yedhulûne fî dînillâhi efvâcâ. Fesebbih bi-hamdi rabbike vestağfirh. İnnehû kâne tevvâbâ.",
            translation = "Allah'ın yardımı ve fetih geldiğinde ve insanların bölük bölük Allah'ın dinine girdiğini gördüğünde, Rabbini hamd ile tesbih et ve O'ndan bağışlanma dile. Çünkü O, tövbeleri çok kabul edendir."
        ),
        PrayerRecitation(
            id = "tebbet",
            title = "Tebbet (Mesed) Suresi",
            subtitle = "111. Sure • 5 ayet",
            arabic = "تَبَّتْ يَدَا اَبِي لَهَبٍ وَتَبَّ ۝ مَا اَغْنٰى عَنْهُ مَالُهُ وَمَا كَسَبَ ۝ سَيَصْلٰى نَارًا ذَاتَ لَهَبٍ ۝ وَامْرَاَتُهُ حَمَّالَةَ الْحَطَبِ ۝ فِي جِيدِهَا حَبْلٌ مِنْ مَسَدٍ",
            transliteration = "Tebbet yedâ ebî lehebin ve tebb. Mâ ağnâ anhü mâlühû ve mâ keseb. Seyaslâ nâran zâte leheb. Vemraetühû hammâletel-hatab. Fî cîdihâ hablün min mesed.",
            translation = "Ebû Leheb'in elleri kurusun! Kurudu da. Malı da, kazandıkları da ona fayda vermedi. O, alevli bir ateşe girecektir. Boynunda bükülmüş hurma liflerinden bir ip olduğu hâlde odun taşıyıcı olarak karısı da."
        ),
        PrayerRecitation(
            id = "ihlas",
            title = "İhlâs Suresi",
            subtitle = "112. Sure • 4 ayet",
            arabic = "قُلْ هُوَ اللّٰهُ اَحَدٌ ۝ اَللّٰهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا اَحَدٌ",
            transliteration = "Kul hüvallâhü ehad. Allâhüs-samed. Lem yelid ve lem yûled. Ve lem yekün lehû küfüven ehad.",
            translation = "De ki: O, Allah'tır, bir tektir. Allah Samed'dir (her şey O'na muhtaçtır, O hiçbir şeye muhtaç değildir). Doğurmamıştır ve doğurulmamıştır. Hiçbir şey O'na denk değildir."
        ),
        PrayerRecitation(
            id = "felak",
            title = "Felak Suresi",
            subtitle = "113. Sure • 5 ayet",
            arabic = "قُلْ اَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِنْ شَرِّ مَا خَلَقَ ۝ وَمِنْ شَرِّ غَاسِقٍ اِذَا وَقَبَ ۝ وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِنْ شَرِّ حَاسِدٍ اِذَا حَسَدَ",
            transliteration = "Kul eûzü bi-rabbil-felak. Min şerri mâ halak. Ve min şerri ğâsikın izâ vekab. Ve min şerrin-neffâsâti fil-ukad. Ve min şerri hâsidin izâ hased.",
            translation = "De ki: Yarattığı şeylerin şerrinden, karanlığı çöktüğü zaman gecenin şerrinden, düğümlere üfleyenlerin şerrinden ve haset ettiği zaman hasetçinin şerrinden sabahın Rabbine sığınırım."
        ),
        PrayerRecitation(
            id = "nas",
            title = "Nâs Suresi",
            subtitle = "114. Sure • 6 ayet",
            arabic = "قُلْ اَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ اِلٰهِ النَّاسِ ۝ مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ اَلَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
            transliteration = "Kul eûzü bi-rabbin-nâs. Melikin-nâs. İlâhin-nâs. Min şerril-vesvâsil-hannâs. Ellezî yüvesvisü fî sudûrin-nâs. Minel-cinneti ven-nâs.",
            translation = "De ki: Cinlerden ve insanlardan; insanların kalplerine vesvese veren sinsi vesvesecinin şerrinden, insanların Rabbine, insanların Melikine, insanların İlahına sığınırım."
        )
    )

    fun tesbihatForPrayer(prayer: PrayerType): List<TesbihatStep> {
        val steps = mutableListOf<TesbihatStep>()
        var order = 1
        steps += TesbihatStep(
            order = order++,
            title = "Selâm Sonrası İstiğfar & Teslimiyet",
            countLabel = "3 defa + 1 defa",
            targetCount = 3,
            arabic = "اَسْتَغْفِرُ اللّٰهَ ۝ اَللّٰهُمَّ اَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْاِكْرَامِ",
            transliteration = "Estağfirullâh (3x). Allâhümme entes-selâmü ve minkes-selâm, tebârekte yâ zel-celâli vel-ikrâm.",
            meaning = "Allah'tan bağışlanma dilerim. Allah'ım! Selâm sensin, esenlik sendendir. Ey celâl ve ikram sahibi, sen ne yücesin."
        )
        if (prayer == PrayerType.IMSAK || prayer == PrayerType.AKSAM) {
            steps += TesbihatStep(
                order = order++,
                title = if (prayer == PrayerType.IMSAK) "Sabah Korunma Duası (Ecirnâ)" else "Akşam Korunma Duası (Ecirnâ)",
                countLabel = "7 defa",
                targetCount = 7,
                arabic = "اَللّٰهُمَّ اَجِرْنَا مِنَ النَّارِ",
                transliteration = "Allâhümme ecirnâ minen-nâr.",
                meaning = "Allah'ım! Bizi cehennem ateşinden koru. (Sabah ve akşam namazlarının farzından sonra 7 defa okunması sünnettir.)"
            )
        }
        steps += TesbihatStep(
            order = order++,
            title = "Salât-ı Tüncînâ / Salavat & Âyetü'l-Kürsî",
            countLabel = "1 defa",
            targetCount = 1,
            arabic = "اَللّٰهُمَّ صَلِّ عَلٰى سَيِّدِنَا مُحَمَّدٍ وَعَلٰى اٰلِ سَيِّدِنَا مُحَمَّدٍ ۝ سُبْحَانَ اللّٰهِ وَالْحَمْدُ لِلّٰهِ وَلَا اِلٰهَ اِلَّا اللّٰهُ وَاللّٰهُ اَكْبَرُ",
            transliteration = "Allâhümme salli alâ seyyidinâ Muhammedin ve alâ âli seyyidinâ Muhammed. Ardından Âyetü'l-Kürsî okunur.",
            meaning = "Peygamberimize (s.a.v.) salavat getirilip Âyetü'l-Kürsî tilavet edilir."
        )
        steps += TesbihatStep(
            order = order++,
            title = "Sübhanallah",
            countLabel = "33 defa",
            targetCount = 33,
            arabic = "سُبْحَانَ اللّٰهِ",
            transliteration = "Sübhânallâh",
            meaning = "Allah tüm eksikliklerden münezzehtir."
        )
        steps += TesbihatStep(
            order = order++,
            title = "Elhamdülillah",
            countLabel = "33 defa",
            targetCount = 33,
            arabic = "اَلْحَمْدُ لِلّٰهِ",
            transliteration = "Elhamdülillâh",
            meaning = "Bütün hamd ve övgüler Allah'a mahsustur."
        )
        steps += TesbihatStep(
            order = order++,
            title = "Allahu Ekber",
            countLabel = "33 defa",
            targetCount = 33,
            arabic = "اَللّٰهُ اَكْبَرُ",
            transliteration = "Allâhü Ekber",
            meaning = "Allah en büyüktür."
        )
        steps += TesbihatStep(
            order = order++,
            title = "Tevhid ve Tesbihat Duası",
            countLabel = "1 defa",
            targetCount = 1,
            arabic = "لَا اِلٰهَ اِلَّا اللّٰهُ وَحْدَهُ لَا شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيرٌ",
            transliteration = "Lâ ilâhe illallâhü vahdehû lâ şerîke leh, lehül-mülkü ve lehül-hamdü ve hüve alâ külli şey'in kadîr.",
            meaning = "Allah'tan başka ilah yoktur, birdir, ortağı yoktur. Mülk O'nundur, hamd O'nadır; O her şeye kadirdir. Ardından eller açılarak dua edilir."
        )
        if (prayer == PrayerType.IMSAK || prayer == PrayerType.AKSAM) {
            steps += TesbihatStep(
                order = order++,
                title = "Haşr Suresi Son 3 Ayeti (Hüvallâhüllezî)",
                countLabel = "1 defa",
                targetCount = 1,
                arabic = "هُوَ اللّٰهُ الَّذِي لَا اِلٰهَ اِلَّا هُوَ عَالِمُ الْغَيْبِ وَالشَّهَادَةِ هُوَ الرَّحْمٰنُ الرَّحِيمُ",
                transliteration = "Eûzü billâhis-semîil-alîmi mineş-şeytânirracîm (3x) denilerek Haşr Suresi 22-24. ayetler okunur.",
                meaning = "Sabah ve akşam namazlarından sonra okunması tavsiye edilen faziletli ayetlerdir."
            )
        } else if (prayer == PrayerType.YATSI) {
            steps += TesbihatStep(
                order = order++,
                title = "Âmenerrasûlü (Bakara 285-286)",
                countLabel = "1 defa",
                targetCount = 1,
                arabic = "اٰمَنَ الرَّسُولُ بِمَا اُنْزِلَ اِلَيْهِ مِنْ رَبِّهِ وَالْمُؤْمِنُونَ",
                transliteration = "Yatsı namazından sonra Bakara Suresinin son iki ayeti (Âmenerrasûlü) okunur.",
                meaning = "Peygamber Efendimiz (s.a.v.), gece bu iki ayeti okuyana kâfi geleceğini müjdelemiştir."
            )
        }
        return steps
    }

    val morningEveningDhikrs: List<DailyDhikrItem> = listOf(
        DailyDhikrItem(
            id = "seyyidul_istigfar",
            title = "Seyyidü'l-İstiğfar (İstiğfarın Efendisi)",
            timing = "Sabah & Akşam",
            targetCount = 1,
            arabic = "اَللّٰهُمَّ اَنْتَ رَبِّي لَا اِلٰهَ اِلَّا اَنْتَ خَلَقْتَنِي وَاَنَا عَبْدُكَ وَاَنَا عَلٰى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ اَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ اَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَاَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَاِنَّهُ لَا يَغْفِرُ الذُّنُوبَ اِلَّا اَنْتَ",
            transliteration = "Allâhümme ente rabbî lâ ilâhe illâ ente halaktenî ve ene abdüke ve ene alâ ahdike ve va'dike mesteta't. Eûzü bike min şerri mâ sana'tü ebûü leke bi-ni'metike aleyye ve ebûü bi-zenbî fağfirlî fe-innehû lâ yağfiruz-zünûbe illâ ent.",
            meaning = "Allah'ım! Sen benim Rabbimsin, senden başka ilah yoktur. Beni sen yarattın, ben senin kulunum; gücüm yettiğince sözümde durmaya çalışıyorum. Yaptığım kötülüklerden sana sığınırım. Nimetlerini itiraf ediyor, günahımı kabul ediyorum; beni bağışla, günahları ancak sen bağışlarsın."
        ),
        DailyDhikrItem(
            id = "bismillahillezi",
            title = "Her Türlü Zarardan Korunma Zikri",
            timing = "Sabah & Akşam",
            targetCount = 3,
            arabic = "بِسْمِ اللّٰهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْاَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillâhillezî lâ yedurru measmihî şey'ün fil-ardı ve lâ fis-semâi ve hüves-semîul-alîm.",
            meaning = "İsmiyle yerde ve gökte hiçbir şeyin zarar veremediği Allah'ın adıyla. O, hakkıyla işiten ve bilendir."
        ),
        DailyDhikrItem(
            id = "hasbiyallah",
            title = "Tevekkül Zikri (Hasbiyallâh)",
            timing = "Sabah & Akşam",
            targetCount = 7,
            arabic = "حَسْبِيَ اللّٰهُ لَا اِلٰهَ اِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
            transliteration = "Hasbiyallâhü lâ ilâhe illâ hüve aleyhi tevekkeltü ve hüve rabbül-arşil-azîm.",
            meaning = "Allah bana yeter; O'ndan başka ilah yoktur. Yalnız O'na tevekkül ettim; O büyük Arş'ın Rabbidir."
        ),
        DailyDhikrItem(
            id = "raditu",
            title = "Rıza Zikri",
            timing = "Sabah & Akşam",
            targetCount = 3,
            arabic = "رَضِيتُ بِاللّٰهِ رَبًّا وَبِالْاِسْلَامِ دِينًا وَبِمُحَمَّدٍ صَلَّى اللّٰهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            transliteration = "Radîtü billâhi rabben ve bil-islâmi dînen ve bi-Muhammedin sallallâhü aleyhi ve selleme nebiyyâ.",
            meaning = "Rab olarak Allah'tan, din olarak İslam'dan, peygamber olarak Hz. Muhammed'den (s.a.v.) razı oldum."
        ),
        DailyDhikrItem(
            id = "muavvizeteyn",
            title = "İhlâs, Felak ve Nâs Sureleri",
            timing = "Sabah & Akşam",
            targetCount = 3,
            arabic = "قُلْ هُوَ اللّٰهُ اَحَدٌ ۝ قُلْ اَعُوذُ بِرَبِّ الْفَلَقِ ۝ قُلْ اَعُوذُ بِرَبِّ النَّاسِ",
            transliteration = "Sabah ve akşam üçer defa İhlâs, Felak ve Nâs sureleri okunur.",
            meaning = "Peygamberimiz (s.a.v.): 'Sabah ve akşam üçer kez bunları okuyan kimseye her şeye karşı kâfi gelir' buyurmuştur."
        ),
        DailyDhikrItem(
            id = "subhanallahi_ve_bihamdihi",
            title = "Sübhânallâhi ve bi-hamdihî",
            timing = "Sabah & Akşam",
            targetCount = 100,
            arabic = "سُبْحَانَ اللّٰهِ وَبِحَمْدِهِ",
            transliteration = "Sübhânallâhi ve bi-hamdihî.",
            meaning = "Allah'ı hamd ile tesbih ederim, tüm noksanlıklardan tenzih ederim."
        ),
        DailyDhikrItem(
            id = "salavat_gunluk",
            title = "Salavat-ı Şerife",
            timing = "Sabah & Akşam",
            targetCount = 10,
            arabic = "اَللّٰهُمَّ صَلِّ وَسَلِّمْ عَلٰى نَبِيِّنَا مُحَمَّدٍ",
            transliteration = "Allâhümme salli ve sellim alâ nebiyyinâ Muhammed.",
            meaning = "Allah'ım! Peygamberimiz Muhammed'e (s.a.v.) salât ve selâm eyle."
        )
    )

    val esmaulHusna: List<EsmaItem> = listOf(
        EsmaItem(1, "اَللّٰهُ", "Allah", "Eşi ve benzeri olmayan, bütün kemal sıfatları kendinde toplayan tek ilah"),
        EsmaItem(2, "اَلرَّحْمٰنُ", "Er-Rahmân", "Dünyada bütün mahlûkata ayrım gözetmeden merhamet eden"),
        EsmaItem(3, "اَلرَّحِيمُ", "Er-Rahîm", "Ahirette yalnız müminlere sonsuz merhamet ve ikram eden"),
        EsmaItem(4, "اَلْمَلِكُ", "El-Melik", "Bütün kâinatın mutlak sahibi ve hükümdarı"),
        EsmaItem(5, "اَلْقُدُّوسُ", "El-Kuddûs", "Her türlü eksiklik ve kusurdan münezzeh, tertemiz"),
        EsmaItem(6, "اَلسَّلَامُ", "Es-Selâm", "Esenlik veren, her türlü tehlike ve afetlerden koruyan"),
        EsmaItem(7, "اَلْمُؤْمِنُ", "El-Mü'min", "Gönüllere iman nuru veren, güven ve emniyet bahşeden"),
        EsmaItem(8, "اَلْمُهَيْمِنُ", "El-Müheymin", "Her şeyi görüp gözeten, koruyup kollayan"),
        EsmaItem(9, "اَلْعَزِيزُ", "El-Azîz", "Mutlak güç sahibi, mağlup edilmesi imkânsız, izzetli"),
        EsmaItem(10, "اَلْجَبَّارُ", "El-Cebbâr", "Dilediğini yaptıran, kırıkları onaran, eksikleri tamamlayan"),
        EsmaItem(11, "اَلْمُتَكَبِّرُ", "El-Mütekebbir", "Büyüklük ve azameti yalnız kendisine mahsus olan"),
        EsmaItem(12, "اَلْخَالِقُ", "El-Hâlık", "Her şeyi yoktan var eden, yaratan"),
        EsmaItem(13, "اَلْبَارِئُ", "El-Bâri'", "Varlıkları birbirine uyumlu ve kusursuz biçimde yaratan"),
        EsmaItem(14, "اَلْمُصَوِّرُ", "El-Musavvir", "Her varlığa en güzel şekil ve sureti veren"),
        EsmaItem(15, "اَلْغَفَّارُ", "El-Gaffâr", "Günahları tekrar tekrar örten ve çokça bağışlayan"),
        EsmaItem(16, "اَلْقَهَّارُ", "El-Kahhâr", "Her şeye mutlak galip ve hâkim olan"),
        EsmaItem(17, "اَلْوَهَّابُ", "El-Vehhâb", "Karşılıksız olarak bol bol nimet ve lütuf bağışlayan"),
        EsmaItem(18, "اَلرَّزَّاقُ", "Er-Rezzâk", "Bütün canlıların rızkını yaratıp ulaştıran"),
        EsmaItem(19, "اَلْفَتَّاحُ", "El-Fettâh", "Her türlü zorluğu açan, hayır ve rahmet kapılarını aralayan"),
        EsmaItem(20, "اَلْعَلِيمُ", "El-Alîm", "Gizli-açık her şeyi en ince ayrıntısına kadar bilen"),
        EsmaItem(21, "اَلْقَابِضُ", "El-Kâbıd", "Hikmetiyle daraltan, ruhları kabzeden"),
        EsmaItem(22, "اَلْبَاسِطُ", "El-Bâsıt", "Rahmetiyle genişleten, rızkı ve gönülleri ferahlatan"),
        EsmaItem(23, "اَلْخَافِضُ", "El-Hâfıd", "Kibirlenen ve hak edenleri alçaltan"),
        EsmaItem(24, "اَلرَّافِعُ", "Er-Râfi'", "İnanan ve samimi kullarını şeref ve dereceyle yükselten"),
        EsmaItem(25, "اَلْمُعِزُّ", "El-Muiz", "Dilediğine izzet, şeref ve üstünlük veren"),
        EsmaItem(26, "اَلْمُذِلُّ", "El-Müzill", "Dilediğini zillete düşüren, hak edeni alçaltan"),
        EsmaItem(27, "اَلسَّمِيعُ", "Es-Semî'", "En gizli fısıltı ve duaları dahi hakkıyla işiten"),
        EsmaItem(28, "اَلْبَصِيرُ", "El-Basîr", "Karanlıkta ve aydınlıkta her şeyi eksiksiz gören"),
        EsmaItem(29, "اَلْحَكَمُ", "El-Hakem", "Mutlak hüküm sahibi, hakkı batıldan ayıran"),
        EsmaItem(30, "اَلْعَدْلُ", "El-Adl", "Zerre kadar zulmetmeyen, sonsuz adalet sahibi"),
        EsmaItem(31, "اَللَّطِيفُ", "El-Latîf", "En ince işleri bilen, kullarına sezdirmeden lütufta bulunan"),
        EsmaItem(32, "اَلْخَبِيرُ", "El-Habîr", "Her şeyin iç yüzünden ve gizlisinden haberdar olan"),
        EsmaItem(33, "اَلْحَلِيمُ", "El-Halîm", "Cezalandırmada acele etmeyen, çok yumuşak ve sabırlı"),
        EsmaItem(34, "اَلْعَظِيمُ", "El-Azîm", "Zâtı ve sıfatları sınırsız yüce ve ulu olan"),
        EsmaItem(35, "اَلْغَفُورُ", "El-Gafûr", "Af ve mağfireti sınırsız olan"),
        EsmaItem(36, "اَلشَّكُورُ", "Eş-Şekûr", "Az ibadete ve şükre bile kat kat karşılık veren"),
        EsmaItem(37, "اَلْعَلِيُّ", "El-Aliyy", "Yücelikte sonu olmayan, her şeyden üstün"),
        EsmaItem(38, "اَلْكَبِيرُ", "El-Kebîr", "Büyüklüğü akılların kavrayamayacağı kadar yüce olan"),
        EsmaItem(39, "اَلْحَفِيظُ", "El-Hafîz", "Her şeyi koruyan ve yapılanları eksiksiz muhafaza eden"),
        EsmaItem(40, "اَلْمُقِيتُ", "El-Mukît", "Bütün canlıların gıda ve kuvvetini sağlayan"),
        EsmaItem(41, "اَلْحَسِيبُ", "El-Hasîb", "Herkesin hesabını en ince biçimde gören ve kullarına yeten"),
        EsmaItem(42, "اَلْجَلِيلُ", "El-Celîl", "Azamet, celâl ve ululuk sahibi"),
        EsmaItem(43, "اَلْكَرِيمُ", "El-Kerîm", "Lütuf, ihsan ve cömertliği sonsuz olan"),
        EsmaItem(44, "اَلرَّقِيبُ", "Er-Rakîb", "Bütün varlıkları her an gözetim altında tutan"),
        EsmaItem(45, "اَلْمُجِيبُ", "El-Mücîb", "Kendisine yönelip dua edenlerin dualarına icabet eden"),
        EsmaItem(46, "اَلْوَاسِعُ", "El-Vâsi'", "İlmi, rahmeti ve kudreti her şeyi kuşatan"),
        EsmaItem(47, "اَلْحَكِيمُ", "El-Hakîm", "Her işi hikmetli, yerli yerinde ve kusursuz olan"),
        EsmaItem(48, "اَلْوَدُودُ", "El-Vedûd", "Kullarını çok seven ve sevilmeye en layık olan"),
        EsmaItem(49, "اَلْمَجِيدُ", "El-Mecîd", "Şanı pek yüce, ikramı ve şerefi sonsuz olan"),
        EsmaItem(50, "اَلْبَاعِثُ", "El-Bâis", "Ölüleri dirilten ve peygamberler gönderen"),
        EsmaItem(51, "اَلشَّهِيدُ", "Eş-Şehîd", "Her zaman ve her yerde hazır, her şeye şahit olan"),
        EsmaItem(52, "اَلْحَقُّ", "El-Hakk", "Varlığı hiç değişmeyen mutlak gerçek"),
        EsmaItem(53, "اَلْوَكِيلُ", "El-Vekîl", "Kendisine tevekkül edenlerin işlerini en güzel şekilde yürüten"),
        EsmaItem(54, "اَلْقَوِيُّ", "El-Kaviyy", "Kudret ve kuvveti sonsuz, asla zayıflık arız olmayan"),
        EsmaItem(55, "اَلْمَتِينُ", "El-Metîn", "Çok sağlam, kudreti sarsılmaz ve tükenmez olan"),
        EsmaItem(56, "اَلْوَلِيُّ", "El-Veliyy", "İnananların gerçek dostu, yardımcısı ve koruyucusu"),
        EsmaItem(57, "اَلْحَمِيدُ", "El-Hamîd", "Bütün övgü ve hamdlere yalnız kendisi layık olan"),
        EsmaItem(58, "اَلْمُحْصِي", "El-Muhsî", "Her şeyin sayısını ve miktarını eksiksiz bilen"),
        EsmaItem(59, "اَلْمُبْدِئُ", "El-Mübdi'", "Bütün varlıkları örneksiz ve ilk kez yoktan yaratan"),
        EsmaItem(60, "اَلْمُعِيدُ", "El-Muîd", "Yaratılmışları öldükten sonra yeniden dirilten"),
        EsmaItem(61, "اَلْمُحْيِي", "El-Muhyî", "Can veren, hayat bahşeden ve gönülleri dirilten"),
        EsmaItem(62, "اَلْمُمِيتُ", "El-Mümît", "Eceli gelen canlıların ruhunu alan, ölümü yaratan"),
        EsmaItem(63, "اَلْحَيُّ", "El-Hayy", "Ezelî ve ebedî diri, bütün hayatların kaynağı"),
        EsmaItem(64, "اَلْقَيُّومُ", "El-Kayyûm", "Kendi kendine kâim, bütün varlıkları ayakta tutan"),
        EsmaItem(65, "اَلْوَاجِدُ", "El-Vâcid", "Hiçbir şeye muhtaç olmayan, her şeyi dilediğinde bulan"),
        EsmaItem(66, "اَلْمَاجِدُ", "El-Mâcid", "Şanı ve keremi pek büyük olan"),
        EsmaItem(67, "اَلْوَاحِدُ", "El-Vâhid", "Zâtında, sıfatlarında ve fiillerinde tek olan"),
        EsmaItem(68, "اَلصَّمَدُ", "Es-Samed", "Her şeyin muhtaç olduğu, kendisi hiçbir şeye muhtaç olmayan"),
        EsmaItem(69, "اَلْقَادِرُ", "El-Kâdir", "Dilediğini dilediği gibi yapmaya gücü yeten"),
        EsmaItem(70, "اَلْمُقْتَدِرُ", "El-Muktedir", "Kudret ve kuvvet üzerinde mutlak tasarruf sahibi"),
        EsmaItem(71, "اَلْمُقَدِّمُ", "El-Mukaddim", "Hikmetiyle dilediğini öne geçiren"),
        EsmaItem(72, "اَلْمُؤَخِّرُ", "El-Muahhir", "Hikmetiyle dilediğini erteleyen, geriye bırakan"),
        EsmaItem(73, "اَلْاَوَّلُ", "El-Evvel", "Başlangıcı olmayan, her şeyden önce var olan"),
        EsmaItem(74, "اَلْاٰخِرُ", "El-Âhir", "Sonu olmayan, her şeyden sonra baki kalacak olan"),
        EsmaItem(75, "اَلظَّاهِرُ", "Ez-Zâhir", "Varlığı ve delilleri her şeyde apaçık görünen"),
        EsmaItem(76, "اَلْبَاطِنُ", "El-Bâtın", "Zâtının mahiyeti akıl ve duyularla kavranamayan"),
        EsmaItem(77, "اَلْوَالِي", "El-Vâlî", "Bütün kâinatı tek başına yöneten ve idare eden"),
        EsmaItem(78, "اَلْمُتَعَالِي", "El-Müteâlî", "Yaratılmışların sıfatlarından yüce ve üstün olan"),
        EsmaItem(79, "اَلْبَرُّ", "El-Berr", "İyilik, lütuf ve şefkati sonsuz olan"),
        EsmaItem(80, "اَلتَّوَّابُ", "Et-Tevvâb", "Kullarının tövbelerini çokça kabul eden"),
        EsmaItem(81, "اَلْمُنْتَقِمُ", "El-Müntakim", "Zulmeden ve haddi aşanlara hak ettikleri karşılığı veren"),
        EsmaItem(82, "اَلْعَفُوُّ", "El-Afüvv", "Günahları tamamen silen, affı pek geniş olan"),
        EsmaItem(83, "اَلرَّؤُوفُ", "Er-Raûf", "Kullarına karşı son derece şefkatli ve esirgeyici"),
        EsmaItem(84, "مَالِكُ الْمُلْكِ", "Mâlikü'l-Mülk", "Bütün mülkün ebedî ve mutlak sahibi"),
        EsmaItem(85, "ذُو الْجَلَالِ وَالْاِكْرَامِ", "Zü'l-Celâli ve'l-İkrâm", "Hem sınırsız azamet hem de sonsuz ikram sahibi"),
        EsmaItem(86, "اَلْمُقْسِطُ", "El-Muksıt", "Bütün işlerini denge ve adaletle yapan"),
        EsmaItem(87, "اَلْجَامِعُ", "El-Câmi'", "İstediğini bir araya getiren, kıyamette insanları toplayan"),
        EsmaItem(88, "اَلْغَنِيُّ", "El-Ganiyy", "Sonsuz zengin, hiçbir şeye ihtiyacı olmayan"),
        EsmaItem(89, "اَلْمُغْنِي", "El-Muğnî", "Dilediğini zengin kılan, ihtiyaçları gideren"),
        EsmaItem(90, "اَلْمَانِعُ", "El-Mâni'", "Hikmetiyle dilediği şeye engel olan, zararları önleyen"),
        EsmaItem(91, "اَلضَّارُّ", "Ed-Dârr", "Hikmet ve imtihan gereği elem ve zarar verici şeyleri yaratan"),
        EsmaItem(92, "اَلنَّافِعُ", "En-Nâfi'", "Fayda, hayır ve menfaat veren şeyleri yaratan"),
        EsmaItem(93, "اَلنُّورُ", "En-Nûr", "Âlemleri ve gönülleri aydınlatan nurun kaynağı"),
        EsmaItem(94, "اَلْهَادِي", "El-Hâdî", "Doğru yola ileten, hidayet veren"),
        EsmaItem(95, "اَلْبَدِيعُ", "El-Bedî'", "Eşi benzeri olmayan harikalar yaratan"),
        EsmaItem(96, "اَلْبَاقِي", "El-Bâkî", "Varlığının sonu olmayan, ebedî olan"),
        EsmaItem(97, "اَلْوَارِثُ", "El-Vâris", "Her şey fani olduktan sonra gerçek sahibi olarak kalan"),
        EsmaItem(98, "اَلرَّشِيدُ", "Er-Reşîd", "Bütün işlerini en doğru hedefe ulaştıran, irşat eden"),
        EsmaItem(99, "اَلصَّبُورُ", "Es-Sabûr", "Asileri cezalandırmakta acele etmeyen, sonsuz sabır sahibi")
    )
}
