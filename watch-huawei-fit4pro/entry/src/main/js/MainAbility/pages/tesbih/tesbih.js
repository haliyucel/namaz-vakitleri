import router from '@system.router';
import vibrator from '@system.vibrator';
import storageHelper from '../../common/storageHelper';

var ZIKIR_LIST = [
  'Sübhanallah',
  'Elhamdülillah',
  'Allahu Ekber',
  'Estağfirullah'
];

export default {
  data: {
    zikirIndex: 0,
    zikirName: 'Sübhanallah',
    count: 0,
    targetCount: 33,
    totalCount: 0
  },

  onInit: function () {
    var self = this;
    storageHelper.loadTesbihState(function (saved) {
      if (saved) {
        self.zikirIndex = (saved.zikirIndex >= 0 && saved.zikirIndex < ZIKIR_LIST.length) ? saved.zikirIndex : 0;
        self.zikirName = ZIKIR_LIST[self.zikirIndex];
        self.count = saved.count >= 0 ? saved.count : 0;
        self.targetCount = (saved.targetCount === 99) ? 99 : 33;
        self.totalCount = saved.totalCount >= 0 ? saved.totalCount : 0;
      }
    });
  },

  persist: function () {
    storageHelper.saveTesbihState({
      zikirIndex: this.zikirIndex,
      count: this.count,
      targetCount: this.targetCount,
      totalCount: this.totalCount
    });
  },

  pulse: function (mode) {
    try {
      vibrator.vibrate({ mode: mode });
    } catch (e) {
      // Ignore on previewer without vibrator
    }
  },

  increment: function () {
    this.count += 1;
    this.totalCount += 1;
    if (this.count >= this.targetCount) {
      this.pulse('long');
      this.count = 0;
      if (this.targetCount === 33) {
        this.zikirIndex = (this.zikirIndex + 1) % 3;
        this.zikirName = ZIKIR_LIST[this.zikirIndex];
      }
    } else {
      this.pulse('short');
    }
    this.persist();
  },

  resetCount: function () {
    this.count = 0;
    this.pulse('short');
    this.persist();
  },

  nextZikir: function () {
    this.zikirIndex = (this.zikirIndex + 1) % ZIKIR_LIST.length;
    this.zikirName = ZIKIR_LIST[this.zikirIndex];
    this.count = 0;
    this.pulse('short');
    this.persist();
  },

  toggleTarget: function () {
    this.targetCount = (this.targetCount === 33) ? 99 : 33;
    this.count = 0;
    this.pulse('short');
    this.persist();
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

  goKible: function () {
    router.replace({ uri: 'pages/kible/kible' });
  },

  goMenu: function () {
    router.replace({ uri: 'pages/menu/menu' });
  }
};
