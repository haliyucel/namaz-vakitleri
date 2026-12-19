import router from '@system.router';
import vibrator from '@system.vibrator';
import geolocation from '@system.geolocation';
import cities from '../../common/cities';
import storageHelper from '../../common/storageHelper';

export default {
  data: {
    selectedIndex: 0,
    isGpsMode: false,
    currentCityName: 'İstanbul',
    currentLat: 41.0193,
    currentLon: 28.9479,
    gpsBusy: false,
    gpsBtnTitle: 'GPS ile Konum Bul',
    gpsStatusText: 'Otomatik enlem/boylam al',
    gpsBorderColor: '#2EE69A',
    cityRows: []
  },

  onInit: function () {
    this.refreshCurrentLocation();
  },

  onShow: function () {
    this.refreshCurrentLocation();
  },

  refreshCurrentLocation: function () {
    var self = this;
    storageHelper.loadLocation(function (loc) {
      self.isGpsMode = (loc.mode === 'gps');
      self.currentCityName = loc.name;
      self.currentLat = loc.lat;
      self.currentLon = loc.lon;
      if (self.isGpsMode) {
        self.gpsStatusText = 'Aktif: ' + loc.lat.toFixed(2) + ', ' + loc.lon.toFixed(2);
      } else {
        self.gpsStatusText = 'Otomatik enlem/boylam al';
      }
      self.buildList(self.isGpsMode ? -1 : loc.cityIndex);
    });
  },

  buildList: function (selectedIdx) {
    this.selectedIndex = selectedIdx;
    var rows = [];
    var i;
    for (i = 0; i < cities.CITIES.length; i++) {
      var sel = (i === selectedIdx);
      rows.push({
        id: i,
        index: i,
        name: cities.CITIES[i][0],
        selected: sel,
        bgColor: sel ? '#0D3528' : '#0E1915',
        borderColor: sel ? '#E5B95C' : '#1D3129',
        nameColor: sel ? '#FFFFFF' : '#E3EFEA'
      });
    }
    this.cityRows = rows;
  },

  pulse: function (mode) {
    try {
      vibrator.vibrate({ mode: mode || 'short' });
    } catch (e) {
      // Ignore on previewer
    }
  },

  requestGps: function () {
    if (this.gpsBusy) {
      return;
    }
    this.gpsBusy = true;
    this.gpsBtnTitle = 'GPS Aranıyor...';
    this.gpsStatusText = 'Açık alanda birkaç saniye bekleyin';
    this.gpsBorderColor = '#E5B95C';
    this.pulse('short');

    var self = this;
    try {
      geolocation.getLocation({
        timeout: 20000,
        coordType: 'wgs84',
        success: function (data) {
          self.gpsBusy = false;
          var lat = data.latitude;
          var lon = data.longitude;
          var nearest = cities.findNearestCity(lat, lon);
          var movedKm = Math.round(cities.haversineKm(self.currentLat, self.currentLon, lat, lon));
          var label = (nearest.distanceKm <= 60) ? ('GPS • ' + nearest.name) : 'GPS Konum';
          self.gpsBtnTitle = movedKm >= 25 ? ('Yeni Konum (' + movedKm + ' km)') : 'GPS Bulundu!';
          self.gpsStatusText = label + ' (' + lat.toFixed(2) + ', ' + lon.toFixed(2) + ')';
          self.gpsBorderColor = '#2EE69A';
          self.pulse('long');
          storageHelper.saveGpsLocation({
            name: label,
            cityIndex: nearest.index,
            lat: lat,
            lon: lon
          }, function () {
            router.replace({ uri: 'pages/index/index' });
          });
        },
        fail: function (errData, code) {
          self.gpsBusy = false;
          self.gpsBtnTitle = 'GPS Tekrar Dene';
          self.gpsStatusText = 'Alınamadı (kod ' + (code || '?') + ') • Şehir seçin';
          self.gpsBorderColor = '#FF6B57';
        }
      });
    } catch (e) {
      self.gpsBusy = false;
      self.gpsBtnTitle = 'GPS Tekrar Dene';
      self.gpsStatusText = 'Konum izni gerekli • Aşağıdan seçin';
      self.gpsBorderColor = '#FF6B57';
    }
  },

  selectCity: function (item) {
    var index = item && typeof item.index === 'number' ? item.index : 0;
    this.pulse('short');
    storageHelper.saveCityIndex(index, function () {
      router.replace({ uri: 'pages/index/index' });
    });
  },

  handleSwipe: function (e) {
    if (e.direction === 'right') {
      this.goMenu();
    }
  },

  goIndex: function () {
    router.replace({ uri: 'pages/index/index' });
  },

  goVakitler: function () {
    router.replace({ uri: 'pages/vakitler/vakitler' });
  },

  goTesbih: function () {
    router.replace({ uri: 'pages/tesbih/tesbih' });
  },

  goMenu: function () {
    router.replace({ uri: 'pages/menu/menu' });
  }
};
