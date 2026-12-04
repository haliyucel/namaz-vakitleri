import router from '@system.router';
import vibrator from '@system.vibrator';
import storageHelper from '../../common/storageHelper';

var KAZA_KEYS = [
  { key: 'sabah', label: 'Sabah' },
  { key: 'ogle', label: 'Öğle' },
  { key: 'ikindi', label: 'İkindi' },
  { key: 'aksam', label: 'Akşam' },
  { key: 'yatsi', label: 'Yatsı' },
  { key: 'vitir', label: 'Vitir' },
  { key: 'oruc', label: 'Oruç (Gün)' }
];

export default {
  data: {
    summaryText: 'Namaz: 0 • Oruç: 0 • Bugün: 0',
    undoLabel: 'Geri Al',
    kazaRows: []
  },

  kazaState: null,

  onInit: function () {
    this.loadState();
  },

  onShow: function () {
    this.loadState();
  },

  loadState: function () {
    var self = this;
    storageHelper.loadKazaState(function (st) {
      self.kazaState = st;
      self.renderRows();
    });
  },

  pulse: function (mode) {
    try {
      vibrator.vibrate({ mode: mode || 'short' });
    } catch (e) {
      // Ignore on previewer
    }
  },

  renderRows: function () {
    var st = this.kazaState || storageHelper.normalizeKazaState(null);
    var totalP = st.sabah + st.ogle + st.ikindi + st.aksam + st.yatsi + st.vitir;
    this.summaryText = 'Namaz: ' + totalP + ' • Oruç: ' + st.oruc + ' • Bugün: ' + st.todayCount;
    this.undoLabel = st.lastKey ? 'Geri Al (<)' : 'Geri Al';

    var rows = [];
    var i;
    for (i = 0; i < KAZA_KEYS.length; i++) {
      var item = KAZA_KEYS[i];
      rows.push({
        key: item.key,
        label: item.label,
        value: st[item.key] || 0
      });
    }
    this.kazaRows = rows;
  },

  decRow: function (row) {
    if (!this.kazaState || !row || !row.key) {
      return;
    }
    var k = row.key;
    if (this.kazaState[k] <= 0) {
      return;
    }
    this.kazaState[k] -= 1;
    this.kazaState.todayCount += 1;
    this.kazaState.lastKey = k;
    this.kazaState.lastDelta = -1;
    this.pulse('short');
    storageHelper.saveKazaState(this.kazaState);
    this.renderRows();
  },

  incRow: function (row) {
    if (!this.kazaState || !row || !row.key) {
      return;
    }
    var k = row.key;
    this.kazaState[k] += 1;
    this.kazaState.lastKey = k;
    this.kazaState.lastDelta = 1;
    this.pulse('short');
    storageHelper.saveKazaState(this.kazaState);
    this.renderRows();
  },

  addMonth: function () {
    if (!this.kazaState) {
      return;
    }
    this.kazaState.sabah += 30;
    this.kazaState.ogle += 30;
    this.kazaState.ikindi += 30;
    this.kazaState.aksam += 30;
    this.kazaState.yatsi += 30;
    this.kazaState.vitir += 30;
    this.kazaState.lastKey = 'MONTH30';
    this.kazaState.lastDelta = 30;
    this.pulse('long');
    storageHelper.saveKazaState(this.kazaState);
    this.renderRows();
  },

  undoLast: function () {
    if (!this.kazaState || !this.kazaState.lastKey) {
      return;
    }
    var lk = this.kazaState.lastKey;
    var ld = this.kazaState.lastDelta;
    if (lk === 'MONTH30') {
      this.kazaState.sabah = Math.max(0, this.kazaState.sabah - 30);
      this.kazaState.ogle = Math.max(0, this.kazaState.ogle - 30);
      this.kazaState.ikindi = Math.max(0, this.kazaState.ikindi - 30);
      this.kazaState.aksam = Math.max(0, this.kazaState.aksam - 30);
      this.kazaState.yatsi = Math.max(0, this.kazaState.yatsi - 30);
      this.kazaState.vitir = Math.max(0, this.kazaState.vitir - 30);
    } else if (ld === -1) {
      this.kazaState[lk] += 1;
      if (this.kazaState.todayCount > 0) {
        this.kazaState.todayCount -= 1;
      }
    } else if (ld === 1 && this.kazaState[lk] > 0) {
      this.kazaState[lk] -= 1;
    }
    this.kazaState.lastKey = '';
    this.kazaState.lastDelta = 0;
    this.pulse('short');
    storageHelper.saveKazaState(this.kazaState);
    this.renderRows();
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
