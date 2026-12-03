import app from '@system.app';
import router from '@system.router';
import appInfo from '../../common/appInfo';
import cities from '../../common/cities';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';
import watchAlert from '../../common/watchAlert';

export default {
  data: {
    creditLine: appInfo.CREDIT_LINE,
    testAlert: false,
    cityIndex: 0,
    cityName: 'İstanbul',
    nextName: 'Öğle',
    nextTimeText: '--:--',
    remainingText: '00:00:00',
    progressPercent: 0,
    hijriText: '',
    isKerahat: false,
    showNormalHero: true,
    kerahatTitle: '',
    kerahatRemainingText: '00:00',
    kerahatRange: '',
    preview1Name: 'İmsak',
    preview1Time: '--:--',
    preview2Name: 'Güneş',
    preview2Time: '--:--',
    preview3Name: 'Öğle',
    preview3Time: '--:--',
    // Precomputed flat view flags & labels (100% JerryScript / ace-lite safe)
    isFullScreen: false,
    keepScreenOn: false,
    keepScreenLabel: 'Ekran: Normal',
    showFullScreenView: false,
    showNormalView: true,
    showFsProgress: true,
    fsBgColor: '#061C15',
    fsLabelText: 'Öğle Vaktine Kalan',
    fsTimerText: '00:00:00',
    fsSubText: '',
    heroBorderColor: '#156248',
    showWarnTag: false,
    warnTagText: '',
    warnTagColor: '#C65D07',
    // Full-screen 15m / 5m / Kerahat alert overlay
    alertActive: false,
    alertKind: '',
    alertBadge: '',
    alertTitle: '',
    alertTimerText: '00:00',
    alertSubtitle: '',
    alertBgColor: '#0A3527',
    alertBorderColor: '#E5B95C'
  },

  todayDay: null,
  tomorrowDay: null,
  cachedDateKey: '',
  timerId: null,
  alertAutoCloseId: null,
  firedAlerts: {},

  onInit: function () {
    this.firedAlerts = {};
    this.loadCityAndRefresh();
  },

  onShow: function () {
    this.loadCityAndRefresh();
    this.startTicker();
    if (this.testAlert) {
      this.testAlert = false;
      this.showFullScreenAlert({
        kind: 'WARN5',
        badge: 'TEST • 5 DK KALA',
        title: this.nextName + ' Vaktine 5 dk!',
        subtitle: 'Titreşim ve tam ekran uyarısı aktif',
        pulses: 3,
        bgColor: '#4A1212',
        borderColor: '#FF6B57'
      });
    } else if (this.isFullScreen && this.keepScreenOn) {
      watchAlert.setKeepScreenOn(true);
    }
  },

  onHide: function () {
    this.stopTicker();
    this.clearAlertAutoClose();
    watchAlert.clearTimers();
    watchAlert.setKeepScreenOn(false);
  },

  onDestroy: function () {
    this.stopTicker();
    this.clearAlertAutoClose();
    watchAlert.clearTimers();
    watchAlert.setKeepScreenOn(false);
  },

  syncViewFlags: function () {
    this.showFullScreenView = (!this.alertActive && this.isFullScreen);
    this.showNormalView = (!this.alertActive && !this.isFullScreen);
    this.showNormalHero = !this.isKerahat;
    this.showFsProgress = !this.isKerahat;
    this.keepScreenLabel = this.keepScreenOn ? 'Ekran: Açık' : 'Ekran: Normal';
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
      this.fsBgColor = '#331404';
      this.fsLabelText = this.kerahatTitle + ' Çıkışa';
      this.fsTimerText = this.kerahatRemainingText;
      this.fsSubText = 'Çıkış: ' + this.kerahatRange + ' • ' + this.nextName + ' ' + this.nextTimeText;
    } else {
      this.isKerahat = false;
      this.fsBgColor = status.remainingSec <= 300 ? '#360F0F' : '#061C15';
      this.fsLabelText = this.nextName + ' Vaktine Kalan';
      this.fsTimerText = this.remainingText;
      this.fsSubText = this.nextName + ' • ' + this.nextTimeText + ' • ' + this.hijriText;
    }

    if (this.alertActive) {
      this.alertTimerText = (this.alertKind === 'KERAHAT') ? this.kerahatRemainingText : this.remainingText;
    }

    // Highlight 15-min and 5-min windows visibly on BOTH normal and full-screen views
    if (status.remainingSec <= 300 && status.remainingSec > 0) {
      this.showWarnTag = true;
      this.warnTagText = 'SON 5 DK UYARISI!';
      this.warnTagColor = '#C9382B';
      this.heroBorderColor = '#FF6B57';
    } else if (status.remainingSec <= 900 && status.remainingSec > 300) {
      this.showWarnTag = true;
      this.warnTagText = '15 DK UYARISI AKTİF';
      this.warnTagColor = '#B57B14';
      this.heroBorderColor = '#E5B95C';
    } else {
      this.showWarnTag = false;
      this.warnTagText = '';
      this.heroBorderColor = '#156248';
    }

    // Trigger full-screen vibration alert when entering 15m / 5m / Kerahat window
    var milestone = watchAlert.detectAlertMilestone(status, this.todayDay.dateKey, this.firedAlerts);
    if (milestone) {
      this.firedAlerts[milestone.key] = true;
      this.showFullScreenAlert(milestone);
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

    this.syncViewFlags();
  },

  showFullScreenAlert: function (milestone) {
    this.alertActive = true;
    this.alertKind = milestone.kind;
    this.alertBadge = milestone.badge;
    this.alertTitle = milestone.title;
    this.alertSubtitle = milestone.subtitle;
    this.alertBgColor = milestone.bgColor;
    this.alertBorderColor = milestone.borderColor;
    this.alertTimerText = (milestone.kind === 'KERAHAT') ? this.kerahatRemainingText : this.remainingText;
    this.syncViewFlags();

    watchAlert.setKeepScreenOn(true);
    watchAlert.vibrateAlert(milestone.pulses);

    this.clearAlertAutoClose();
    var self = this;
    this.alertAutoCloseId = setTimeout(function () {
      self.dismissAlert();
    }, 18000);
  },

  dismissAlert: function () {
    this.clearAlertAutoClose();
    watchAlert.clearTimers();
    this.alertActive = false;
    this.syncViewFlags();
    if (!(this.isFullScreen && this.keepScreenOn)) {
      watchAlert.setKeepScreenOn(false);
    }
  },

  clearAlertAutoClose: function () {
    if (this.alertAutoCloseId !== null) {
      clearTimeout(this.alertAutoCloseId);
      this.alertAutoCloseId = null;
    }
  },

  toggleFullScreen: function () {
    this.isFullScreen = !this.isFullScreen;
    this.syncViewFlags();
    watchAlert.vibrateOnce('short');
    if (!this.isFullScreen) {
      watchAlert.setKeepScreenOn(false);
    } else if (this.keepScreenOn) {
      watchAlert.setKeepScreenOn(true);
    }
  },

  toggleKeepAwake: function () {
    this.keepScreenOn = !this.keepScreenOn;
    this.syncViewFlags();
    watchAlert.vibrateOnce('short');
    watchAlert.setKeepScreenOn(this.keepScreenOn);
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
    if (this.alertActive) {
      if (e.direction === 'right') {
        this.dismissAlert();
      }
      return;
    }
    if (this.isFullScreen) {
      if (e.direction === 'right') {
        this.toggleFullScreen();
      }
      return;
    }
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
