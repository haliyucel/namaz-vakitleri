import router from '@system.router';
import appInfo from '../../common/appInfo';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';

export default {
  data: {
    creditLine: appInfo.CREDIT_LINE,
    cityName: 'İstanbul',
    locLat: 41.0193,
    locLon: 28.9479,
    methodId: 'DIYANET',
    headerSub: '',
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
    storageHelper.loadSettings(function (settings) {
      self.methodId = settings.methodId;
      storageHelper.loadLocation(function (loc) {
        self.cityName = loc.name;
        self.locLat = loc.lat;
        self.locLon = loc.lon;
        self.computeDays();
        self.refreshRows();
      });
    });
  },

  computeDays: function () {
    var now = new Date();
    var tomorrow = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1, 12, 0, 0);
    this.todayDay = prayerEngine.calculatePrayerDay(
      now.getFullYear(),
      now.getMonth() + 1,
      now.getDate(),
      this.locLat,
      this.locLon,
      null,
      this.methodId
    );
    this.tomorrowDay = prayerEngine.calculatePrayerDay(
      tomorrow.getFullYear(),
      tomorrow.getMonth() + 1,
      tomorrow.getDate(),
      this.locLat,
      this.locLon,
      null,
      this.methodId
    );
    this.headerSub = this.todayDay.hijriText + ' • ' + this.todayDay.methodName;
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
      var displayName = (status.isFriday && i === 2) ? 'Cuma (Öğle)' : it.name;
      pRows.push({
        id: i,
        name: displayName,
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

  goMenu: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/menu/menu' });
  }
};
