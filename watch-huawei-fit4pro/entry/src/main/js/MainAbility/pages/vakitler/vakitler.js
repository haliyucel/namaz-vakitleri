import router from '@system.router';
import appInfo from '../../common/appInfo';
import cities from '../../common/cities';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';

export default {
  data: {
    creditLine: appInfo.CREDIT_LINE,
    cityIndex: 0,
    cityName: 'İstanbul',
    hijriText: '',
    prayerRows: [],
    kerahatRows: []
  },

  todayDay: null,
  tomorrowDay: null,
  timerId: null,

  onInit: function () {
    this.loadAndBuild();
  },

  onShow: function () {
    this.loadAndBuild();
    this.startTicker();
  },

  onHide: function () {
    this.stopTicker();
  },

  onDestroy: function () {
    this.stopTicker();
  },

  loadAndBuild: function () {
    var self = this;
    storageHelper.loadCityIndex(function (idx) {
      var c = cities.getCity(idx);
      self.cityIndex = c.index;
      self.cityName = c.name;
      self.computeDays();
      self.refreshRows();
    });
  },

  computeDays: function () {
    var now = new Date();
    var c = cities.getCity(this.cityIndex);
    var tomorrow = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1, 12, 0, 0);
    this.todayDay = prayerEngine.calculatePrayerDay(
      now.getFullYear(),
      now.getMonth() + 1,
      now.getDate(),
      c.lat,
      c.lon
    );
    this.tomorrowDay = prayerEngine.calculatePrayerDay(
      tomorrow.getFullYear(),
      tomorrow.getMonth() + 1,
      tomorrow.getDate(),
      c.lat,
      c.lon
    );
    this.hijriText = this.todayDay.hijriText;
  },

  refreshRows: function () {
    if (!this.todayDay || !this.tomorrowDay) {
      return;
    }
    var now = new Date();
    var status = prayerEngine.evaluateLiveStatus(this.todayDay, this.tomorrowDay, now);

    var pRows = [];
    var i;
    for (i = 0; i < this.todayDay.items.length; i++) {
      var it = this.todayDay.items[i];
      var isNext = (!status.isTomorrow && status.nextIndex === i);
      pRows.push({
        id: i,
        name: it.name,
        timeText: it.timeText,
        isNext: isNext,
        bgColor: isNext ? '#0D3528' : '#0E1915',
        borderColor: isNext ? '#E5B95C' : '#1D3129',
        nameColor: isNext ? '#FFFFFF' : '#DCE9E4',
        timeColor: isNext ? '#F6DF9E' : '#FFFFFF'
      });
    }
    this.prayerRows = pRows;

    var kRows = [];
    var k;
    for (k = 0; k < this.todayDay.kerahat.length; k++) {
      var w = this.todayDay.kerahat[k];
      var active = (status.activeKerahat !== null && status.activeKerahat.key === w.key);
      kRows.push({
        id: w.key,
        title: w.title,
        rangeText: w.rangeText,
        isActive: active,
        remainingText: active ? status.activeKerahat.remainingText : '',
        bgColor: active ? '#421B06' : '#1B120B',
        borderColor: active ? '#E07A20' : '#4D2C12',
        nameColor: active ? '#FFF0A8' : '#F4C38A'
      });
    }
    this.kerahatRows = kRows;
  },

  startTicker: function () {
    this.stopTicker();
    var self = this;
    this.timerId = setInterval(function () {
      self.refreshRows();
    }, 1000);
  },

  stopTicker: function () {
    if (this.timerId !== null) {
      clearInterval(this.timerId);
      this.timerId = null;
    }
  },

  handleSwipe: function (e) {
    if (e.direction === 'right') {
      this.goIndex();
    } else if (e.direction === 'left') {
      this.goTesbih();
    }
  },

  goIndex: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/index/index' });
  },

  triggerAlertTest: function () {
    this.stopTicker();
    router.replace({
      uri: 'pages/index/index',
      params: { testAlert: true }
    });
  },

  goTesbih: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/tesbih/tesbih' });
  },

  goSehir: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/sehir/sehir' });
  }
};
