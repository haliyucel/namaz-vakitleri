import app from '@system.app';
import router from '@system.router';
import appInfo from '../../common/appInfo';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';
import watchAlert from '../../common/watchAlert';

export default {
  data: {
    creditLine: appInfo.CREDIT_LINE,
    testAlert: false,
    cityName: 'İstanbul',
    locLat: 41.0193,
    locLon: 28.9479,
    locKey: 'city#0',
    methodId: 'DIYANET',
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
    heroProgressColor: '#E5B95C',
    heroSubLine: '',
    showWarnTag: false,
    warnTagText: '',
    warnTagColor: '#C65D07',
    // Full-screen 15m / 5m / Cuma / Kerahat alert overlay
    alertActive: false,
    alertKind: '',
    alertBadge: '',
    alertTitle: '',
    alertTimerText: '00:00',
    alertSubtitle: '',
    alertBgColor: '#0A3527',
    alertBorderColor: '#E5B95C'
  },

  userSettings: null,
  todayDay: null,
  tomorrowDay: null,
  cachedDateKey: '',
  timerId: null,
  alertAutoCloseId: null,
  firedAlerts: {},

  onInit: function () {
    this.firedAlerts = {};
    this.userSettings = storageHelper.cloneSettings(null);
    this.loadStateAndRefresh();
  },

  onShow: function () {
    this.loadStateAndRefresh();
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

  loadStateAndRefresh: function () {
    var self = this;
    storageHelper.loadSettings(function (settings) {
      self.userSettings = settings;
      self.methodId = settings.methodId;
      storageHelper.loadLocation(function (loc) {
        self.cityName = loc.name;
        self.locLat = loc.lat;
        self.locLon = loc.lon;
        self.locKey = loc.mode + '#' + loc.lat.toFixed(3) + '#' + loc.lon.toFixed(3);
        self.cachedDateKey = '';
        self.updateTick();
      });
    });
  },

  ensurePrayerDays: function (now) {
    var cfg = this.userSettings || storageHelper.DEFAULT_SETTINGS;
    var dateOnlyKey = now.getFullYear() + '-' + (now.getMonth() + 1) + '-' + now.getDate();
    var key = dateOnlyKey + '#' + this.locKey + '#' + this.methodId + '#' + cfg.sabahMode + '#' + cfg.sabahDelayMin;
    if (this.cachedDateKey === key && this.todayDay && this.tomorrowDay) {
      return;
    }
    if (this.cachedDateKey && this.cachedDateKey.indexOf(dateOnlyKey + '#') !== 0) {
      this.firedAlerts = {};
    }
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
    this.cachedDateKey = key;
    this.hijriText = this.todayDay.hijriText;
  },

  updateTick: function () {
    var now = new Date();
    this.ensurePrayerDays(now);
    var cfg = this.userSettings || storageHelper.DEFAULT_SETTINGS;
    var status = prayerEngine.evaluateLiveStatus(this.todayDay, this.tomorrowDay, now, cfg);
    var urg = status.urgency;
    var showFasting = this.todayDay.isRamadan || cfg.fastingMode;

    this.nextName = status.nextName;
    this.nextTimeText = status.nextTimeText;
    this.remainingText = status.remainingText;
    this.progressPercent = status.progressPercent;
    this.heroSubLine = showFasting
      ? (status.fasting.label + ': ' + status.fasting.remainingText + ' (' + status.fasting.targetText + ')')
      : this.hijriText;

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
      this.fsBgColor = urg.fsBgColor;
      this.fsLabelText = this.nextName + ' Vaktine Kalan';
      this.fsTimerText = this.remainingText;
      this.fsSubText = showFasting
        ? (this.nextName + ' ' + this.nextTimeText + ' • ' + status.fasting.label + ' ' + status.fasting.remainingText)
        : (this.nextName + ' • ' + this.nextTimeText + ' • ' + this.hijriText);
    }

    if (this.alertActive) {
      this.alertTimerText = (this.alertKind === 'KERAHAT') ? this.kerahatRemainingText : this.remainingText;
    }

    // 4-stage last-60m urgency colors (Green 60-31 -> Gold 30-16 -> Orange 15-6 -> Red 5-1) + Friday highlight
    this.heroBorderColor = urg.borderColor;
    this.heroProgressColor = urg.accentColor;
    if (urg.inLast60) {
      this.showWarnTag = true;
      this.warnTagText = urg.tagText;
      this.warnTagColor = urg.tagBg;
    } else if (cfg.warnFriday && status.isFriday && status.fridayOgleRemainingSec > 900 && status.fridayOgleRemainingSec <= 1800) {
      this.showWarnTag = true;
      this.warnTagText = 'CUMA VAKTİ YAKLAŞIYOR';
      this.warnTagColor = '#0E7B57';
      this.heroBorderColor = '#2EE69A';
    } else {
      this.showWarnTag = false;
      this.warnTagText = '';
    }

    // Trigger full-screen vibration alert when entering enabled milestone windows
    var milestone = watchAlert.detectAlertMilestone(status, this.todayDay.dateKey, this.firedAlerts, cfg);
    if (milestone) {
      this.firedAlerts[milestone.key] = true;
      this.showFullScreenAlert(milestone);
    }

    // Show next 3 upcoming slots (includes Sabah Adhan when shifted after İmsak)
    var up = status.upcoming;
    this.preview1Name = up[0].name;
    this.preview1Time = up[0].timeText;
    this.preview2Name = up[1].name;
    this.preview2Time = up[1].timeText;
    this.preview3Name = up[2].name;
    this.preview3Time = up[2].timeText;

    this.syncViewFlags();
  },

  showFullScreenAlert: function (milestone) {
    var cfg = this.userSettings || storageHelper.DEFAULT_SETTINGS;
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
    watchAlert.vibrateAlert(milestone.pulses, cfg.vibrationLevel);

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

  goMenu: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/menu/menu' });
  },

  goSehir: function () {
    this.stopTicker();
    router.replace({ uri: 'pages/sehir/sehir' });
  }
};
