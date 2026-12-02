import router from '@system.router';
import vibrator from '@system.vibrator';
import cities from '../../common/cities';
import storageHelper from '../../common/storageHelper';

export default {
  data: {
    selectedIndex: 0,
    currentCityName: 'İstanbul',
    cityRows: []
  },

  onInit: function () {
    var self = this;
    storageHelper.loadCityIndex(function (idx) {
      self.buildList(idx);
    });
  },

  buildList: function (selectedIdx) {
    var c = cities.getCity(selectedIdx);
    this.selectedIndex = c.index;
    this.currentCityName = c.name;

    var rows = [];
    var i;
    for (i = 0; i < cities.CITIES.length; i++) {
      var sel = (i === c.index);
      rows.push({
        id: i,
        index: i,
        name: cities.CITIES[i][0],
        selected: sel,
        bgColor: sel ? '#0D3528' : '#0E1915',
        borderColor: sel ? '#E5B95C' : '#1D3129',
        nameColor: sel ? '#FFFFFF' : '#E3EFEA'
      });
    }
    this.cityRows = rows;
  },

  selectCity: function (item) {
    var index = item && typeof item.index === 'number' ? item.index : 0;
    try {
      vibrator.vibrate({ mode: 'short' });
    } catch (e) {
      // Ignore on previewer
    }
    storageHelper.saveCityIndex(index, function () {
      router.replace({ uri: 'pages/index/index' });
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
  }
};
