import router from '@system.router';
import appInfo from '../../common/appInfo';
import prayerEngine from '../../common/prayerEngine';
import storageHelper from '../../common/storageHelper';

export default {
  data: {
    creditLine: appInfo.CREDIT_LINE,
    kazaSummary: 'Borç takibi ve günlük kaza',
    locSummary: 'İstanbul',
    settingsSummary: 'Diyanet • Uyarılar & Titreşim'
  },

  onInit: function () {
    this.refreshSummaries();
  },

  onShow: function () {
    this.refreshSummaries();
  },

  refreshSummaries: function () {
    var self = this;
    storageHelper.loadLocation(function (loc) {
      self.locSummary = loc.name + (loc.mode === 'gps' ? ' (GPS)' : ' • 81 İl');
    });
    storageHelper.loadSettings(function (s) {
      var m = prayerEngine.getMethod(s.methodId);
      var sb = s.sabahMode === 'IMSAK_PLUS' ? ('Sabah +' + s.sabahDelayMin) : 'Sabah -60';
      self.settingsSummary = m.name + ' • ' + sb;
    });
    storageHelper.loadKazaState(function (k) {
      var totalP = k.sabah + k.ogle + k.ikindi + k.aksam + k.yatsi + k.vitir;
      self.kazaSummary = 'Namaz: ' + totalP + ' • Oruç: ' + k.oruc;
    });
  },

  handleSwipe: function (e) {
    if (e.direction === 'right') {
      this.goTesbih();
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

  goKaza: function () {
    router.replace({ uri: 'pages/kaza/kaza' });
  },

  goRehber: function () {
    router.replace({ uri: 'pages/rehber/rehber' });
  },

  goSehir: function () {
    router.replace({ uri: 'pages/sehir/sehir' });
  },

  goAyarlar: function () {
    router.replace({ uri: 'pages/ayarlar/ayarlar' });
  }
};
