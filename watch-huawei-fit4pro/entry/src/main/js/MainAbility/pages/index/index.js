import app from '@system.app';
import router from '@system.router';
import cities from '../../common/cities';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';

export default {
  data: {
    cityIndex: 0,
    cityName: 'İstanbul',
    nextName: 'Öğle',
    nextTimeText: '--:--',
    remainingText: '00:00:00',
    progressPercent: 0,
    hijriText: '',
    isKerahat: false,
    kerahatTitle: '',
    kerahatRemainingText: '00:00',
    kerahatRange: '',
    preview1Name: 'İmsak',
    preview1Time: '--:--',
    preview2Name: 'Güneş',
    preview2Time: '--:--',
    preview3Name: 'Öğle',
    preview3Time: '--:--'
  },

  todayDay: null,
  tomorrowDay: null,
  cachedDateKey: '',
  timerId: null,

  onInit: function () {
    this.loadCityAndRefresh();
  },

  onShow: function () {
    this.loadCityAndRefresh();
    this.startTicker();
  },

  onHide: function () {
    this.stopTicker();
  },

  onDestroy: function () {
    this.stopTicker();
  },

  loadCityAndRefresh: function () {
    var self = this;
    storageHelper.loadCityIndex(function (idx) {
      var c = cities.getCity(idx);
      self.cityIndex = c.index;
      self.cityName = c.name;
      self.cachedDateKey = '';
      self.updateTick();
    });
  },

  ensurePrayerDays: function (now) {
    var key = now.getFullYear() + '-' + (now.getMonth() + 1) + '-' + now.getDate() + '#' + this.cityIndex;
    if (this.cachedDateKey === key && this.todayDay && this.tomorrowDay) {
      return;
    }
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
    this.cachedDateKey = key;
    this.hijriText = this.todayDay.hijriText;
  },

  updateTick: function () {
    var now = new Date();
    this.ensurePrayerDays(now);
    var status = prayerEngine.evaluateLiveStatus(this.todayDay, this.tomorrowDay, now);

    this.nextName = status.nextName;
    this.nextTimeText = status.nextTimeText;
    this.remainingText = status.remainingText;
    this.progressPercent = status.progressPercent;

    if (status.activeKerahat) {
      this.isKerahat = true;
      this.kerahatTitle = status.activeKerahat.title;
      this.kerahatRemainingText = status.activeKerahat.remainingText;
      this.kerahatRange = status.activeKerahat.rangeText;
    } else {
      this.isKerahat = false;
    }

    // Show next 3 upcoming prayers in compact bottom preview strip
    var srcDay = status.isTomorrow ? this.tomorrowDay : this.todayDay;
    var i0 = status.nextIndex;
    var i1 = (i0 + 1) % 6;
    var i2 = (i0 + 2) % 6;
    var day1 = (i0 + 1 >= 6) ? this.tomorrowDay : srcDay;
    var day2 = (i0 + 2 >= 6) ? this.tomorrowDay : srcDay;

    this.preview1Name = srcDay.items[i0].name;
    this.preview1Time = srcDay.items[i0].timeText;
    this.preview2Name = day1.items[i1].name;
    this.preview2Time = day1.items[i1].timeText;
    this.preview3Name = day2.items[i2].name;
    this.preview3Time = day2.items[i2].timeText;
  },

  startTicker: function () {
    this.stopTicker();
    var self = this;
    this.timerId = setInterval(function () {
      self.updateTick();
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
      app.terminate();
    } else if (e.direction === 'left') {
      this.goVakitler();
    }
  },

  goVakitler: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/vakitler/vakitler' });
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
