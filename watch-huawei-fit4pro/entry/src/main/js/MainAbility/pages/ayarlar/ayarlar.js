import router from '@system.router';
import appInfo from '../../common/appInfo';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';
import watchAlert from '../../common/watchAlert';

var VIB_LEVELS = ['strong', 'normal', 'light'];
var SABAH_PRESETS = [
  { mode: 'DIYANET', delay: 30, pill: 'Güneş -60', desc: 'Diyanet (Ramazan\'da İmsak)' },
  { mode: 'IMSAK_PLUS', delay: 30, pill: 'İmsak +30', desc: 'İmsak\'tan 30 dk sonra' },
  { mode: 'IMSAK_PLUS', delay: 45, pill: 'İmsak +45', desc: 'İmsak\'tan 45 dk sonra' },
  { mode: 'IMSAK_PLUS', delay: 0, pill: 'İmsak\'ta', desc: 'Tam İmsak vaktinde' }
];

function vibLabelTr(level) {
  if (level === 'light') {
    return 'Hafif';
  }
  if (level === 'normal') {
    return 'Normal';
  }
  return 'Güçlü';
}

function shortMethodLabel(methodId) {
  if (methodId === 'MWL') {
    return 'MWL';
  }
  if (methodId === 'UMM_AL_QURA') {
    return 'Mekke';
  }
  if (methodId === 'EGYPT') {
    return 'Mısır';
  }
  if (methodId === 'ISNA') {
    return 'ISNA';
  }
  if (methodId === 'KARACHI') {
    return 'Karaçi';
  }
  return 'Diyanet';
}

function findSabahPresetIndex(s) {
  if (!s || s.sabahMode !== 'IMSAK_PLUS') {
    return 0;
  }
  var i;
  for (i = 1; i < SABAH_PRESETS.length; i++) {
    if (SABAH_PRESETS[i].delay === s.sabahDelayMin) {
      return i;
    }
  }
  return 1;
}

export default {
  data: {
    creditLine: appInfo.CREDIT_LINE,
    toggleRows: [],
    sabahPill: 'Güneş -60',
    sabahDesc: 'Diyanet (Ramazan\'da İmsak)',
    vibLabel: 'Güçlü',
    methodName: 'Diyanet',
    methodDesc: '18° / 17° + temkin',
    releaseSummary: 'v1.4.0: Sabah ezanı ayarı, 4 renkli son 60 dk, Oruç sayacı, Dualar & Kandil takvimi.'
  },

  settings: null,

  onInit: function () {
    this.loadAll();
  },

  onShow: function () {
    this.loadAll();
  },

  loadAll: function () {
    var self = this;
    storageHelper.loadSettings(function (s) {
      self.settings = s;
      self.renderSettings();
    });
  },

  renderSettings: function () {
    var s = this.settings || storageHelper.cloneSettings(null);
    var defs = [
      { key: 'warn15', title: '15 dk Önce Uyarı', sub: 'İlk vakit uyarısı', val: s.warn15 },
      { key: 'warn5', title: '5 dk Kala Son Uyarı', sub: 'Acil tam ekran uyarı', val: s.warn5 },
      { key: 'warnKerahat', title: 'Kerahat Uyarısı', sub: 'Sabah / Öğle / Akşam', val: s.warnKerahat },
      { key: 'warnFriday', title: 'Cuma Vakti (30 dk)', sub: 'Cuma özel hatırlatma', val: s.warnFriday },
      { key: 'fastingMode', title: 'Oruç Sayacı', sub: 'İftar/Sahur (Ramazan oto)', val: s.fastingMode }
    ];
    var rows = [];
    var i;
    for (i = 0; i < defs.length; i++) {
      var d = defs[i];
      rows.push({
        key: d.key,
        title: d.title,
        sub: d.sub,
        pillText: d.val ? 'Açık' : 'Kapalı',
        pillBg: d.val ? '#0E6B4E' : '#2C3834'
      });
    }
    this.toggleRows = rows;
    var preset = SABAH_PRESETS[findSabahPresetIndex(s)];
    this.sabahPill = preset.pill;
    this.sabahDesc = preset.desc;
    this.vibLabel = vibLabelTr(s.vibrationLevel);
    var m = prayerEngine.getMethod(s.methodId);
    this.methodName = shortMethodLabel(m.id);
    this.methodDesc = m.name + ' (' + m.desc + ')';
  },

  toggleOption: function (item) {
    if (!this.settings || !item || !item.key) {
      return;
    }
    this.settings[item.key] = !this.settings[item.key];
    watchAlert.vibrateOnce('short');
    storageHelper.saveSettings(this.settings);
    this.renderSettings();
  },

  cycleSabahTiming: function () {
    if (!this.settings) {
      return;
    }
    var curIdx = findSabahPresetIndex(this.settings);
    var next = SABAH_PRESETS[(curIdx + 1) % SABAH_PRESETS.length];
    this.settings.sabahMode = next.mode;
    this.settings.sabahDelayMin = next.delay;
    watchAlert.vibrateOnce('short');
    storageHelper.saveSettings(this.settings);
    this.renderSettings();
  },

  cycleVibration: function () {
    if (!this.settings) {
      return;
    }
    var idx = VIB_LEVELS.indexOf(this.settings.vibrationLevel);
    var nextIdx = (idx + 1) % VIB_LEVELS.length;
    this.settings.vibrationLevel = VIB_LEVELS[nextIdx];
    storageHelper.saveSettings(this.settings);
    this.renderSettings();
    watchAlert.vibrateOnce(this.settings.vibrationLevel === 'light' ? 'short' : 'long');
  },

  cycleMethod: function () {
    if (!this.settings) {
      return;
    }
    var methods = prayerEngine.CALC_METHODS;
    var cur = 0;
    var i;
    for (i = 0; i < methods.length; i++) {
      if (methods[i].id === this.settings.methodId) {
        cur = i;
        break;
      }
    }
    var next = (cur + 1) % methods.length;
    this.settings.methodId = methods[next].id;
    watchAlert.vibrateOnce('short');
    storageHelper.saveSettings(this.settings);
    this.renderSettings();
  },

  triggerAlertTest: function () {
    router.replace({
      uri: 'pages/index/index',
      params: { testAlert: true }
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
