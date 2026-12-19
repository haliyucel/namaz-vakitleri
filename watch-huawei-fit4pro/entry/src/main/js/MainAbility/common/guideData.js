/**
 * Curated offline Turkish Hanefi / Diyanet fiqh, prayers, dhikr, and 2026-2028 Kandil calendar
 * for Huawei Watch Fit 4 Pro & Watch GT 5.
 * Compact ES5 array keeps JerryScript heap footprint tiny.
 */
var GUIDE_TOPICS = [
  {
    id: 'abdest_farz',
    category: 'Abdest',
    title: 'Abdestin 4 Farzı',
    items: [
      '1. Yüzü yıkamak (saç bitiminden çene altına ve kulaklara kadar).',
      '2. Kolları dirseklerle birlikte yıkamak.',
      '3. Başın en az dörtte birini ıslak elle mesh etmek.',
      '4. Ayakları topuk kemikleriyle birlikte yıkamak.'
    ]
  },
  {
    id: 'abdest_bozan',
    category: 'Abdest',
    title: 'Abdesti Bozan Hâller',
    items: [
      '• Ön ve arka yollardan idrar, dışkı, yel veya sıvı çıkması.',
      '• Vücuttan kan/irin çıkıp etrafa dağılması.',
      '• Ağız dolusu kusmak; yatarak veya yaslanarak uyumak.',
      '• Namazda yanındakinin duyacağı kadar sesli gülmek.'
    ]
  },
  {
    id: 'gusul_teyemmum',
    category: 'Abdest',
    title: 'Gusül & Teyemmüm',
    items: [
      '• Guslün 3 Farzı: Ağza su vermek, burna su çekmek, tüm bedeni kuru yer kalmadan yıkamak.',
      '• Teyemmüm (2 Farz): Niyet; temiz toprağa vurup yüzü, ikinci vuruşta dirseklerle kolları mesh etmek.',
      '• Mest: Mukim 24 saat, seferi 72 saat mesh eder.'
    ]
  },
  {
    id: 'namaz_farz',
    category: 'Namaz',
    title: 'Namazın 12 Farzı',
    items: [
      '• Şartları (6): Hadesten taharet, necasetten taharet, setr-i avret, kıbleye dönme, vakit, niyet.',
      '• Rükünleri (6): İftitah tekbiri, kıyam, kıraat, rükû, secde, son oturuş (ka\'de-i ahîre).'
    ]
  },
  {
    id: 'namaz_rekat',
    category: 'Namaz',
    title: 'Rekât Tablosu',
    items: [
      '• Sabah (4): 2 ilk sünnet + 2 farz.',
      '• Öğle (10): 4 ilk sünnet + 4 farz + 2 son sünnet.',
      '• İkindi (8): 4 sünnet + 4 farz.',
      '• Akşam (5): 3 farz + 2 son sünnet.',
      '• Yatsı (13): 4 sünnet + 4 farz + 2 son sünnet + 3 Vitir.',
      '• Cuma: 4 ilk sünnet + 2 farz + 4 son sünnet.'
    ]
  },
  {
    id: 'sehiv_secdesi',
    category: 'Namaz',
    title: 'Sehiv Secdesi',
    items: [
      '• Vaciplerden biri unutularak terk edilir veya geciktirilirse gerekir.',
      '• Son oturuşta sadece Ettehiyyâtü okunur, sağa selâm verilip 2 secde yapılır.',
      '• Tekrar oturup Ettehiyyâtü, Salli-Bârik ve Rabbenâ okunup selâm verilir.',
      '• Farz terk edilirse sehiv secdesi yetmez, namaz iade edilir.'
    ]
  },
  {
    id: 'kerahat_seferi',
    category: 'Namaz',
    title: 'Kerahat, Seferî & Kaza',
    items: [
      '• Kerahat (45 dk): Güneşten sonra, öğleden ve akşamdan önce. Akşam kerahatinde sadece o günün ikindi farzı kılınır.',
      '• Seferîlik: 90+ km uzağa 15 günden az kalmaya giden 4 rekâtlı farzları 2 kılar.',
      '• Kaza: 5 vakit farz + Vitir kaza edilir; sünnetler edilmez.'
    ]
  },
  {
    id: 'oruc_farz',
    category: 'Oruç',
    title: 'Oruç Farzları & Niyet',
    items: [
      '• 3 Farz: Niyet, imsaktan iftara kadar yeme-içme ve ilişkiden uzak durmak, vakti bilmek.',
      '• Ramazan orucuna akşamdan kuşluğa (öğleye ~1 saat kalana) kadar niyet edilebilir.',
      '• Kaza ve kefaret orucuna mutlaka imsaktan önce niyet edilir.'
    ]
  },
  {
    id: 'oruc_bozan',
    category: 'Oruç',
    title: 'Orucu Bozan / Bozmayan',
    items: [
      '• Sadece Kaza: Hata ile su kaçması, besleyici serum/iğne, erken iftar veya sahurda vakit geçmesi.',
      '• Kaza + Kefaret: Mazeretsiz bilerek yiyip içmek (60 + 1 gün).',
      '• Bozmayanlar: Unutarak yiyip içmek, göz/kulak damlası, kan aldırmak, besleyici olmayan iğne.'
    ]
  },
  {
    id: 'namaz_dualari',
    category: 'Dualar',
    title: 'Namaz Duaları',
    items: [
      '• Sübhaneke: Sübhânekellâhümme ve bi hamdik ve tebârakesmük ve teâlâ ceddük (ve celle senâük) ve lâ ilâhe ğayruk.',
      '• Ettehiyyâtü: Ettehiyyâtü lillâhi vessalevâtü vettayyibât. Esselâmü aleyke eyyühennebiyyü ve rahmetullâhi ve berakâtüh...',
      '• Rabbenâ: Rabbenâ âtinâ fiddünyâ haseneten ve fil-âhireti haseneten ve kınâ azâbennâr.',
      '• Rabbenâğfirlî: Rabbenâğfirlî ve li vâlideyye ve lil-mü\'minîne yevme yekûmül-hisâb.'
    ]
  },
  {
    id: 'kisa_sureler',
    category: 'Dualar',
    title: 'Kısa Sureler',
    items: [
      '• Kevser: İnnâ a\'taynâkel-kevser. Fesalli lirabbike venhar. İnne şânieke hüvel-ebter.',
      '• İhlâs: Kul hüvallâhü ehad. Allâhüssamed. Lem yelid ve lem yûled. Ve lem yekün lehû küfüven ehad.',
      '• Felâk: Kul eûzü birabbil-felak. Min şerri mâ halak. Ve min şerri ğâsikın izâ vekab...',
      '• Nâs: Kul eûzü birabbinnâs. Melikinnâs. İlâhinnâs. Min şerril-vesvâsil-hannâs...'
    ]
  },
  {
    id: 'tesbihat_zikir',
    category: 'Dualar',
    title: 'Namaz Tesbihatı & Zikir',
    items: [
      '• Selâmdan sonra: Allâhümme entesselâmü ve minkesselâm tebârekte yâ zelcelâli vel-ikrâm.',
      '• Âyetel Kürsî okunur; ardından 33 Sübhânallâh, 33 Elhamdülillâh, 33 Allâhü Ekber çekilir.',
      '• Sabah-Akşam (3x): Bismillâhillezî lâ yedurru measmihî şey\'ün fil-ardı ve lâ fissemâi ve hüvessemîul-alîm.'
    ]
  },
  {
    id: 'kandil_2026_2027',
    category: 'Kandiller',
    title: '2026–2027 Mübarek Günler',
    items: [
      '• 10 Ara 2026: Üç Aylar Başlangıcı (1 Recep 1448).',
      '• 10 Ara 2026 Perşembe: Regaip Kandili.',
      '• 5 Oca 2027 Salı: Miraç Kandili.',
      '• 23 Oca 2027 Cumartesi: Berat Kandili.',
      '• 8 Şub 2027 Pazartesi: Ramazan Başlangıcı.',
      '• 5 Mar 2027 Cuma: Kadir Gecesi • 10 Mar 2027: Ramazan Bayramı.'
    ]
  },
  {
    id: 'kandil_2027_2028',
    category: 'Kandiller',
    title: '2027–2028 Kandil Takvimi',
    items: [
      '• 17 May 2027 Pazartesi: Kurban Bayramı 1. Gün.',
      '• 6 Haz 2027 Pazar: Hicrî Yılbaşı (1449).',
      '• 14 Ağu 2027 Cumartesi: Mevlid Kandili.',
      '• 30 Kas 2027 Salı: Regaip Kandili.',
      '• 28 Oca 2028 Cuma: Ramazan Başlangıcı • 22 Şub 2028: Kadir Gecesi.'
    ]
  }
];

export default {
  GUIDE_TOPICS: GUIDE_TOPICS
};
