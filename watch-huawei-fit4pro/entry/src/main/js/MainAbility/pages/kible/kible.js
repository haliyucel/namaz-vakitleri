import router from '@system.router';
import sensor from '@system.sensor';
import qiblaEngine from '../../common/qiblaEngine';
import storageHelper from '../../common/storageHelper';
import watchAlert from '../../common/watchAlert';

export default {
  data: {
    headerSub: 'İstanbul • 2400 km',
    qiblaDegText: '152° GD',
    turnText: 'Pusula Başlatılıyor',
    turnColor: '#FFF0A8',
    ringColor: '#E5B95C',
    orbColor: '#E5B95C',
    sensorInfoText: 'Saati düz tutun / 8 çizerek kalibre edin',
    qiblaX: '96px',
    qiblaY: '10px',
    northX: '100px',
    northY: '12px',
    dot1X: '108px',
    dot1Y: '76px',
    dot2X: '107px',
    dot2Y: '55px',
    dot3X: '106px',
    dot3Y: '36px'
  },

  qiblaBearing: 152.0,
  distKm: 2400,
  smoothHeading: 0,
  hasReading: false,
  lastUiUpdateMs: 0,
  alignedNotified: false,

  onInit: function () {
    this.loadLocationAndInitDial();
  },

  onShow: function () {
    this.loadLocationAndInitDial();
    watchAlert.setKeepScreenOn(true);
    this.startCompass();
  },

  onHide: function () {
    this.stopCompass();
    watchAlert.setKeepScreenOn(false);
  },

  onDestroy: function () {
    this.stopCompass();
    watchAlert.setKeepScreenOn(false);
  },

  loadLocationAndInitDial: function () {
    var self = this;
    storageHelper.loadLocation(function (loc) {
      self.qiblaBearing = qiblaEngine.bearingDegrees(loc.lat, loc.lon);
      self.distKm = Math.round(qiblaEngine.distanceKm(loc.lat, loc.lon));
      var dir = qiblaEngine.cardinalDirectionTr(self.qiblaBearing);
      self.qiblaDegText = Math.round(self.qiblaBearing) + '° ' + dir;
      self.headerSub = loc.name + ' • ' + self.distKm + ' km';
      self.applyHeading(self.hasReading ? self.smoothHeading : 0, self.hasReading);
    });
  },

  applyHeading: function (headingDeg, liveSensor) {
    var dial = qiblaEngine.computeDialState(headingDeg, this.qiblaBearing, 224);
    this.qiblaX = dial.qiblaX;
    this.qiblaY = dial.qiblaY;
    this.northX = dial.northX;
    this.northY = dial.northY;
    this.dot1X = dial.dot1X;
    this.dot1Y = dial.dot1Y;
    this.dot2X = dial.dot2X;
    this.dot2Y = dial.dot2Y;
    this.dot3X = dial.dot3X;
    this.dot3Y = dial.dot3Y;

    if (liveSensor) {
      this.ringColor = dial.ringColor;
      this.orbColor = dial.orbColor;
      this.turnText = dial.turnText;
      this.turnColor = dial.isAligned ? '#2EE69A' : '#FFF0A8';
      var normH = Math.round(((headingDeg % 360) + 360) % 360);
      this.sensorInfoText = 'Pusula: ' + normH + '° • ' + (dial.isAligned ? 'Kıble yönündesiniz' : 'Saati çevirin');

      if (dial.isAligned && !this.alignedNotified) {
        this.alignedNotified = true;
        watchAlert.vibrateOnce('short');
      } else if (dial.absDiffDeg > 16) {
        this.alignedNotified = false;
      }
    } else {
      this.ringColor = '#E5B95C';
      this.orbColor = '#E5B95C';
      this.turnText = this.qiblaDegText;
      this.turnColor = '#FFF0A8';
    }
  },

  startCompass: function () {
    this.stopCompass();
    var self = this;
    try {
      sensor.subscribeCompass({
        success: function (data) {
          if (!data || typeof data.direction !== 'number' || isNaN(data.direction)) {
            return;
          }
          var raw = ((data.direction % 360) + 360) % 360;
          if (!self.hasReading) {
            self.smoothHeading = raw;
            self.hasReading = true;
          } else {
            var delta = qiblaEngine.signedAngleDifference(self.smoothHeading, raw);
            self.smoothHeading = ((self.smoothHeading + delta * 0.35) % 360 + 360) % 360;
          }
          var nowMs = Date.now();
          if (nowMs - self.lastUiUpdateMs >= 120) {
            self.lastUiUpdateMs = nowMs;
            self.applyHeading(self.smoothHeading, true);
          }
        },
        fail: function (errData, code) {
          self.sensorInfoText = 'Pusula sensörü kapalı (kod ' + (code || '?') + ') • Kıble: ' + self.qiblaDegText;
        }
      });
    } catch (e) {
      this.sensorInfoText = 'Sensör okunamadı • Kıble açısı: ' + this.qiblaDegText;
    }
  },

  stopCompass: function () {
    try {
      sensor.unsubscribeCompass();
    } catch (e) {
      // Ignore
    }
  },

  handleSwipe: function (e) {
    if (e.direction === 'right') {
      this.goVakitler();
    } else if (e.direction === 'left') {
      this.goMenu();
    }
  },

  goIndex: function () {
    this.stopCompass();
    router.replace({ uri: 'pages/index/index' });
  },

  goVakitler: function () {
    this.stopCompass();
    router.replace({ uri: 'pages/vakitler/vakitler' });
  },

  goMenu: function () {
    this.stopCompass();
    router.replace({ uri: 'pages/menu/menu' });
  }
};
