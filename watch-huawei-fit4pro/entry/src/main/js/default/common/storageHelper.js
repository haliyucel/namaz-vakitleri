import storage from '@system.storage';

var KEY_CITY_INDEX = 'namaz_city_index';
var KEY_TESBIH_STATE = 'namaz_tesbih_state';

function loadCityIndex(callback) {
  try {
    storage.get({
      key: KEY_CITY_INDEX,
      default: '0',
      success: function (val) {
        var idx = parseInt(val, 10);
        callback(isNaN(idx) || idx < 0 ? 0 : idx);
      },
      fail: function () {
        callback(0);
      }
    });
  } catch (e) {
    callback(0);
  }
}

function saveCityIndex(index, callback) {
  try {
    storage.set({
      key: KEY_CITY_INDEX,
      value: '' + index,
      success: function () {
        if (callback) {
          callback(true);
        }
      },
      fail: function () {
        if (callback) {
          callback(false);
        }
      }
    });
  } catch (e) {
    if (callback) {
      callback(false);
    }
  }
}

function loadTesbihState(callback) {
  try {
    storage.get({
      key: KEY_TESBIH_STATE,
      default: '',
      success: function (raw) {
        if (!raw) {
          callback(null);
          return;
        }
        try {
          callback(JSON.parse(raw));
        } catch (e) {
          callback(null);
        }
      },
      fail: function () {
        callback(null);
      }
    });
  } catch (e) {
    callback(null);
  }
}

function saveTesbihState(stateObj) {
  try {
    storage.set({
      key: KEY_TESBIH_STATE,
      value: JSON.stringify(stateObj),
      success: function () {},
      fail: function () {}
    });
  } catch (e) {
    // Ignore storage write error on previewer
  }
}

export default {
  loadCityIndex: loadCityIndex,
  saveCityIndex: saveCityIndex,
  loadTesbihState: loadTesbihState,
  saveTesbihState: saveTesbihState
};
