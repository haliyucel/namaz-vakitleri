import router from '@system.router';
import guideData from '../../common/guideData';

export default {
  data: {
    showList: true,
    showDetail: false,
    topics: [],
    selectedCategory: '',
    selectedTitle: '',
    selectedBullets: []
  },

  onInit: function () {
    this.topics = guideData.GUIDE_TOPICS;
  },

  openTopic: function (item) {
    if (!item) {
      return;
    }
    this.selectedCategory = item.category;
    this.selectedTitle = item.title;
    var bullets = [];
    var i;
    for (i = 0; i < item.items.length; i++) {
      bullets.push({ id: i, text: item.items[i] });
    }
    this.selectedBullets = bullets;
    this.showList = false;
    this.showDetail = true;
  },

  closeDetail: function () {
    this.showDetail = false;
    this.showList = true;
  },

  handleSwipe: function (e) {
    if (e.direction === 'right') {
      if (this.showDetail) {
        this.closeDetail();
      } else {
        this.goMenu();
      }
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
