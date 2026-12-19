/**
 * Offline city coordinates for Huawei Watch Fit 4 Pro (81 Turkish provinces + 6 key world cities)
 * plus Haversine nearest-city matcher for GPS geolocation.
 */
var CITIES = [
  ["İstanbul", 41.0193, 28.9479],
  ["Ankara", 39.8853, 32.8555],
  ["İzmir", 38.4187, 27.1283],
  ["Bursa", 40.1982, 29.0612],
  ["Antalya", 36.8889, 30.7209],
  ["Konya", 37.8769, 32.4874],
  ["Adana", 37.1024, 35.3061],
  ["Gaziantep", 37.0576, 37.3794],
  ["Kayseri", 38.7199, 35.5057],
  ["Trabzon", 41.0062, 39.7258],
  ["Adıyaman", 37.7603, 38.2773],
  ["Afyonkarahisar", 38.7569, 30.5387],
  ["Ağrı", 39.7191, 43.0505],
  ["Aksaray", 38.3705, 34.0269],
  ["Amasya", 40.6503, 35.8329],
  ["Ardahan", 41.1103, 42.7036],
  ["Artvin", 41.1831, 41.8287],
  ["Aydın", 37.6739, 28.3132],
  ["Balıkesir", 39.6446, 27.8834],
  ["Bartın", 41.635, 32.3366],
  ["Batman", 37.8836, 41.1278],
  ["Bayburt", 40.2552, 40.2205],
  ["Bilecik", 40.1435, 29.9753],
  ["Bingöl", 38.8861, 40.4972],
  ["Bitlis", 38.4021, 42.1085],
  ["Bolu", 40.7333, 31.611],
  ["Burdur", 37.7248, 30.2887],
  ["Çanakkale", 40.1463, 26.4029],
  ["Çankırı", 40.5972, 33.6213],
  ["Çorum", 40.5499, 34.9537],
  ["Denizli", 37.7844, 29.0842],
  ["Diyarbakır", 37.92, 40.2299],
  ["Düzce", 40.8392, 31.1595],
  ["Edirne", 41.6759, 26.5587],
  ["Elazığ", 38.6747, 39.2227],
  ["Erzincan", 39.7468, 39.491],
  ["Erzurum", 39.9183, 41.2794],
  ["Eskişehir", 39.7656, 30.5238],
  ["Giresun", 40.9174, 38.3848],
  ["Gümüşhane", 40.4618, 39.4757],
  ["Hakkari", 37.5767, 43.7378],
  ["Hatay", 36.1143, 36.2496],
  ["Iğdır", 39.9219, 44.0468],
  ["Isparta", 37.7637, 30.5551],
  ["Kahramanmaraş", 38.2439, 36.9153],
  ["Karabük", 41.1955, 32.6231],
  ["Karaman", 37.1808, 33.2195],
  ["Kars", 40.6071, 43.0948],
  ["Kastamonu", 41.3765, 33.777],
  ["Kırıkkale", 39.8851, 33.5785],
  ["Kırklareli", 41.737, 27.2236],
  ["Kırşehir", 39.1461, 34.1606],
  ["Kilis", 36.7166, 37.1146],
  ["Kocaeli", 40.7721, 29.9506],
  ["Kütahya", 39.4199, 29.9858],
  ["Malatya", 38.425, 38.3655],
  ["Manisa", 38.5162, 27.9359],
  ["Mardin", 37.321, 40.7251],
  ["Mersin", 36.7823, 34.5924],
  ["Muğla", 37.0344, 27.4307],
  ["Muş", 38.7322, 41.4899],
  ["Nevşehir", 38.5872, 34.7197],
  ["Niğde", 37.9698, 34.6764],
  ["Ordu", 40.7925, 37.0177],
  ["Osmaniye", 37.0734, 36.2508],
  ["Rize", 41.0248, 40.5199],
  ["Sakarya", 40.7755, 30.402],
  ["Samsun", 41.2902, 36.3347],
  ["Siirt", 37.9274, 41.9422],
  ["Sinop", 42.0266, 35.1512],
  ["Sivas", 39.7504, 37.0145],
  ["Şanlıurfa", 37.1675, 38.7956],
  ["Şırnak", 37.5487, 42.3619],
  ["Tekirdağ", 41.2862, 27.9995],
  ["Tokat", 40.3234, 36.5522],
  ["Tunceli", 39.1061, 39.5483],
  ["Uşak", 38.674, 29.4058],
  ["Van", 38.1237, 42.8077],
  ["Yalova", 40.6583, 29.27],
  ["Yozgat", 39.8222, 34.8081],
  ["Zonguldak", 41.4527, 31.7876],
  ["Mekke", 21.4225, 39.8262],
  ["Medine", 24.4672, 39.6112],
  ["Kudüs", 31.7767, 35.2345],
  ["Bakü", 40.4093, 49.8671],
  ["Berlin", 52.52, 13.405],
  ["Londra", 51.5074, -0.1278]
];

function getCity(index) {
  var i = (index >= 0 && index < CITIES.length) ? index : 0;
  var row = CITIES[i];
  return { index: i, name: row[0], lat: row[1], lon: row[2] };
}

function haversineKm(lat1, lon1, lat2, lon2) {
  var rad = Math.PI / 180.0;
  var dLat = (lat2 - lat1) * rad;
  var dLon = (lon2 - lon1) * rad;
  var s1 = Math.sin(dLat / 2.0);
  var s2 = Math.sin(dLon / 2.0);
  var a = s1 * s1 + Math.cos(lat1 * rad) * Math.cos(lat2 * rad) * s2 * s2;
  if (a < 0.0) {
    a = 0.0;
  } else if (a > 1.0) {
    a = 1.0;
  }
  var c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
  return 6371.0088 * c;
}

function findNearestCity(lat, lon) {
  var bestIdx = 0;
  var bestKm = 999999;
  var i;
  for (i = 0; i < CITIES.length; i++) {
    var d = haversineKm(lat, lon, CITIES[i][1], CITIES[i][2]);
    if (d < bestKm) {
      bestKm = d;
      bestIdx = i;
    }
  }
  return {
    index: bestIdx,
    name: CITIES[bestIdx][0],
    distanceKm: Math.round(bestKm)
  };
}

export default {
  CITIES: CITIES,
  getCity: getCity,
  haversineKm: haversineKm,
  findNearestCity: findNearestCity
};
