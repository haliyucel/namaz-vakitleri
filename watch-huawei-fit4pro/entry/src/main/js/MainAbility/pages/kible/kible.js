import router from '@system.router';
import sensor from '@system.sensor';
import qiblaEngine from '../../common/qiblaEngine';
import storageHelper from '../../common/storageHelper';
import watchAlert from '../../common/watchAlert';

export default {
  data: {
    headerSub: 'İstanbul • 2400 km',
    qiblaDegText: '152° GD',
    turnText: '152° GD',
    turnColor: '#FFF0A8',
    ringColor: '#E5B95C',
    orbColor: '#E5B95C',
    sensorInfoText: 'Pusula başlatılıyor...',
    showManualControls: false,
    showSunDot: false,
    qiblaX: '91px',
    qiblaY: '10px',
    northX: '95px',
    northY: '11px',
    sunX: '95px',
    sunY: '11px',
    dot1X: '103px',
    dot1Y: '73px',
    dot2X: '102px',
    dot2Y: '54px',
    dot3X: '101px',
    dot3Y: '35px'
  },

  locLat: 41.0193,
  locLon: 28.9479,
  qiblaBearing: 152.0,
  distKm: 2400,
  sunAzimuth: null,
  smoothHeading: 0,
  manualHeading: 0,
  hasReading: false,
  activeSensorMode: '',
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
      self.locLat = loc.lat;
      self.locLon = loc.lon;
      self.qiblaBearing = qiblaEngine.bearingDegrees(loc.lat, loc.lon);
      self.distKm = Math.round(qiblaEngine.distanceKm(loc.lat, loc.lon));
      var dir = qiblaEngine.cardinalDirectionTr(self.qiblaBearing);
      self.qiblaDegText = Math.round(self.qiblaBearing) + '° ' + dir;
      self.headerSub = loc.name + ' • ' + self.distKm + ' km';

      var sol = qiblaEngine.solarPosition(new Date(), loc.lat, loc.lon);
      self.showSunDot = sol.isDaylight;
      self.sunAzimuth = sol.isDaylight ? sol.azimuthDeg : null;

      var h = self.hasReading ? self.smoothHeading : self.manualHeading;
      self.applyHeading(h, self.hasReading);
    });
  },

  applyHeading: function (headingDeg, liveSensor) {
    var dial = qiblaEngine.computeDialState(headingDeg, this.qiblaBearing, 214, this.sunAzimuth);
    this.qiblaX = dial.qiblaX;
    this.qiblaY = dial.qiblaY;
    this.northX = dial.northX;
    this.northY = dial.northY;
    this.sunX = dial.sunX;
    this.sunY = dial.sunY;
    this.dot1X = dial.dot1X;
    this.dot1Y = dial.dot1Y;
    this.dot2X = dial.dot2X;
    this.dot2Y = dial.dot2Y;
    this.dot3X = dial.dot3X;
    this.dot3Y = dial.dot3Y;

    var normH = Math.round(((headingDeg % 360) + 360) % 360);
    this.ringColor = dial.ringColor;
    this.orbColor = dial.orbColor;
    this.turnText = dial.turnText;
    this.turnColor = dial.isAligned ? '#2EE69A' : '#FFF0A8';

    if (liveSensor) {
      this.showManualControls = false;
      this.sensorInfoText = 'Pusula (' + this.activeSensorMode + '): ' + normH + '° • ' +
        (dial.isAligned ? 'Kıble yönündesiniz' : 'Saati çevirin');

      if (dial.isAligned && !this.alignedNotified) {
        this.alignedNotified = true;
        watchAlert.vibrateOnce('short');
      } else if (dial.absDiffDeg > 16) {
        this.alignedNotified = false;
      }
    }
  },

  handleRawHeading: function (rawAngle, modeLabel) {
    if (typeof rawAngle !== 'number' || isNaN(rawAngle)) {
      return;
    }
    var raw = ((rawAngle % 360) + 360) % 360;
    this.activeSensorMode = modeLabel;
    if (!this.hasReading) {
      this.smoothHeading = raw;
      this.hasReading = true;
      this.lastUiUpdateMs = 0;
    } else {
      var delta = qiblaEngine.signedAngleDifference(this.smoothHeading, raw);
      this.smoothHeading = ((this.smoothHeading + delta * 0.35) % 360 + 360) % 360;
    }
    var nowMs = Date.now();
    if (nowMs - this.lastUiUpdateMs >= 120) {
      this.lastUiUpdateMs = nowMs;
      this.applyHeading(this.smoothHeading, true);
    }
  },

  enableManualFallback: function (reasonTag) {
    this.hasReading = false;
    this.showManualControls = true;
    var sunHint = this.showSunDot
      ? ('Güneş(G): ' + Math.round(this.sunAzimuth) + '°')
      : ('K(Kuzey)=' + Math.round(this.manualHeading) + '°');
    this.sensorInfoText = 'Manuel • ' + sunHint + ' [' + reasonTag + ']';
    this.applyHeading(this.manualHeading, false);
  },

  startDeviceOrientationFallback: function (prevReason) {
    var self = this;
    if (!sensor || typeof sensor.subscribeDeviceOrientation !== 'function') {
      self.enableManualFallback(prevReason + '/DO:yok');
      return;
    }
    try {
      sensor.subscribeDeviceOrientation({
        interval: 'normal',
        success: function (data) {
          if (data && typeof data.alpha === 'number') {
            self.handleRawHeading(data.alpha, 'Yön');
          }
        },
        fail: function (errData, code) {
          self.enableManualFallback(prevReason + '/DO:' + (code || 'err'));
        }
      });
    } catch (e) {
      self.enableManualFallback(prevReason + '/DO:exc');
    }
  },

  startCompass: function () {
    this.stopCompass();
    this.hasReading = false;
    this.activeSensorMode = '';
    var self = this;

    if (!sensor) {
      this.enableManualFallback('MOD:yok');
      return;
    }

    if (typeof sensor.subscribeCompass === 'function') {
      try {
        sensor.subscribeCompass({
          success: function (data) {
            if (data && typeof data.direction === 'number') {
              self.handleRawHeading(data.direction, 'Canlı');
            }
          },
          fail: function (errData, code) {
            self.startDeviceOrientationFallback('SC:' + (code || 'err'));
          }
        });
        return;
      } catch (e) {
        this.startDeviceOrientationFallback('SC:exc');
        return;
      }
    }

    this.startDeviceOrientationFallback('SC:yok');
  },

  retryCompass: function () {
    watchAlert.vibrateOnce('short');
    this.sensorInfoText = 'Sensör yeniden deneniyor...';
    this.startCompass();
  },

  stepHeadingLeft: function () {
    this.manualHeading = ((this.manualHeading - 15) % 360 + 360) % 360;
    watchAlert.vibrateOnce('short');
    this.enableManualFallback('Yön:' + Math.round(this.manualHeading) + '°');
  },

  stepHeadingRight: function () {
    this.manualHeading = ((this.manualHeading + 15) % 360 + 360) % 360;
    watchAlert.vibrateOnce('short');
    this.enableManualFallback('Yön:' + Math.round(this.manualHeading) + '°');
  },

  stopCompass: function () {
    try {
      if (sensor && typeof sensor.unsubscribeCompass === 'function') {
        sensor.unsubscribeCompass();
      }
    } catch (e) {
      // Ignore
    }
    try {
      if (sensor && typeof sensor.unsubscribeDeviceOrientation === 'function') {
        sensor.unsubscribeDeviceOrientation();
      }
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
