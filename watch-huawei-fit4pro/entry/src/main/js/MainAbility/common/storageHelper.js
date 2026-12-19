import storage from '@system.storage';
import cities from './cities';

var KEY_CITY_INDEX = 'namaz_city_index';
var KEY_GPS_LOC = 'namaz_gps_loc';
var KEY_TESBIH_STATE = 'namaz_tesbih_state';
var KEY_SETTINGS = 'namaz_watch_settings';
var KEY_KAZA_STATE = 'namaz_kaza_state';

var DEFAULT_SETTINGS = {
  warn15: true,
  warn5: true,
  warnKerahat: true,
  warnFriday: true,
  fastingMode: false,
  sabahMode: 'DIYANET',
  sabahDelayMin: 30,
  vibrationLevel: 'strong',
  methodId: 'DIYANET'
};

function cloneSettings(src) {
  var s = src || {};
  var delay = typeof s.sabahDelayMin === 'number' ? Math.floor(s.sabahDelayMin) : 30;
  if (delay < 0) {
    delay = 0;
  } else if (delay > 90) {
    delay = 90;
  }
  return {
    warn15: s.warn15 !== false,
    warn5: s.warn5 !== false,
    warnKerahat: s.warnKerahat !== false,
    warnFriday: s.warnFriday !== false,
    fastingMode: s.fastingMode === true,
    sabahMode: s.sabahMode === 'IMSAK_PLUS' ? 'IMSAK_PLUS' : 'DIYANET',
    sabahDelayMin: delay,
    vibrationLevel: (s.vibrationLevel === 'normal' || s.vibrationLevel === 'light') ? s.vibrationLevel : 'strong',
    methodId: s.methodId ? ('' + s.methodId) : 'DIYANET'
  };
}

function getTodayDateKey() {
  var d = new Date();
  var m = d.getMonth() + 1;
  var day = d.getDate();
  return d.getFullYear() + '-' + (m < 10 ? '0' + m : m) + '-' + (day < 10 ? '0' + day : day);
}

function normalizeKazaState(raw) {
  var s = raw || {};
  var todayKey = getTodayDateKey();
  var sameDay = (s.todayDateKey === todayKey);
  return {
    sabah: s.sabah > 0 ? Math.floor(s.sabah) : 0,
    ogle: s.ogle > 0 ? Math.floor(s.ogle) : 0,
    ikindi: s.ikindi > 0 ? Math.floor(s.ikindi) : 0,
    aksam: s.aksam > 0 ? Math.floor(s.aksam) : 0,
    yatsi: s.yatsi > 0 ? Math.floor(s.yatsi) : 0,
    vitir: s.vitir > 0 ? Math.floor(s.vitir) : 0,
    oruc: s.oruc > 0 ? Math.floor(s.oruc) : 0,
    todayDateKey: todayKey,
    todayCount: sameDay && s.todayCount > 0 ? Math.floor(s.todayCount) : 0,
    lastKey: s.lastKey || '',
    lastDelta: typeof s.lastDelta === 'number' ? s.lastDelta : 0
  };
}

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
    // Switching back to a manual city clears active GPS override
    storage.set({
      key: KEY_GPS_LOC,
      value: '',
      success: function () {},
      fail: function () {}
    });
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

function saveGpsLocation(locObj, callback) {
  try {
    storage.set({
      key: KEY_GPS_LOC,
      value: JSON.stringify(locObj),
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

/**
 * Loads active location: GPS override if saved, otherwise selected offline city.
 * Returns { mode: 'gps'|'city', cityIndex, name, lat, lon }.
 */
function loadLocation(callback) {
  try {
    storage.get({
      key: KEY_GPS_LOC,
      default: '',
      success: function (raw) {
        if (raw) {
          try {
            var parsed = JSON.parse(raw);
            if (parsed && typeof parsed.lat === 'number' && typeof parsed.lon === 'number') {
              callback({
                mode: 'gps',
                cityIndex: typeof parsed.cityIndex === 'number' ? parsed.cityIndex : -1,
                name: parsed.name || 'GPS Konum',
                lat: parsed.lat,
                lon: parsed.lon
              });
              return;
            }
          } catch (e) {
            // Fall through to city index
          }
        }
        loadCityIndex(function (idx) {
          var c = cities.getCity(idx);
          callback({
            mode: 'city',
            cityIndex: c.index,
            name: c.name,
            lat: c.lat,
            lon: c.lon
          });
        });
      },
      fail: function () {
        loadCityIndex(function (idx) {
          var c = cities.getCity(idx);
          callback({
            mode: 'city',
            cityIndex: c.index,
            name: c.name,
            lat: c.lat,
            lon: c.lon
          });
        });
      }
    });
  } catch (e) {
    var fallback = cities.getCity(0);
    callback({
      mode: 'city',
      cityIndex: fallback.index,
      name: fallback.name,
      lat: fallback.lat,
      lon: fallback.lon
    });
  }
}

function loadSettings(callback) {
  try {
    storage.get({
      key: KEY_SETTINGS,
      default: '',
      success: function (raw) {
        if (!raw) {
          callback(cloneSettings(DEFAULT_SETTINGS));
          return;
        }
        try {
          callback(cloneSettings(JSON.parse(raw)));
        } catch (e) {
          callback(cloneSettings(DEFAULT_SETTINGS));
        }
      },
      fail: function () {
        callback(cloneSettings(DEFAULT_SETTINGS));
      }
    });
  } catch (e) {
    callback(cloneSettings(DEFAULT_SETTINGS));
  }
}

function saveSettings(settingsObj, callback) {
  var clean = cloneSettings(settingsObj);
  try {
    storage.set({
      key: KEY_SETTINGS,
      value: JSON.stringify(clean),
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

function loadKazaState(callback) {
  try {
    storage.get({
      key: KEY_KAZA_STATE,
      default: '',
      success: function (raw) {
        if (!raw) {
          callback(normalizeKazaState(null));
          return;
        }
        try {
          callback(normalizeKazaState(JSON.parse(raw)));
        } catch (e) {
          callback(normalizeKazaState(null));
        }
      },
      fail: function () {
        callback(normalizeKazaState(null));
      }
    });
  } catch (e) {
    callback(normalizeKazaState(null));
  }
}

function saveKazaState(stateObj, callback) {
  try {
    storage.set({
      key: KEY_KAZA_STATE,
      value: JSON.stringify(stateObj),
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
  DEFAULT_SETTINGS: DEFAULT_SETTINGS,
  cloneSettings: cloneSettings,
  normalizeKazaState: normalizeKazaState,
  loadCityIndex: loadCityIndex,
  saveCityIndex: saveCityIndex,
  saveGpsLocation: saveGpsLocation,
  loadLocation: loadLocation,
  loadSettings: loadSettings,
  saveSettings: saveSettings,
  loadKazaState: loadKazaState,
  saveKazaState: saveKazaState,
  loadTesbihState: loadTesbihState,
  saveTesbihState: saveTesbihState
};
