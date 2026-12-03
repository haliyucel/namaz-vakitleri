import vibrator from '@system.vibrator';
import brightness from '@system.brightness';

var activeTimers = [];

function clearTimers() {
  var i;
  for (i = 0; i < activeTimers.length; i++) {
    clearTimeout(activeTimers[i]);
  }
  activeTimers = [];
}

function vibrateOnce(mode) {
  try {
    vibrator.vibrate({
      mode: mode || 'long',
      success: function () {},
      fail: function () {}
    });
  } catch (e) {
    // Ignore on previewer
  }
}

/**
 * Triggers a wrist vibration pattern scaled by vibrationLevel ('strong' | 'normal' | 'light').
 */
function vibrateAlert(pulseCount, vibrationLevel) {
  clearTimers();
  var level = vibrationLevel || 'strong';
  var mode = (level === 'light') ? 'short' : 'long';
  var count = pulseCount && pulseCount > 0 ? pulseCount : 3;
  if (level === 'normal' && count > 2) {
    count = 2;
  } else if (level === 'light') {
    count = 2;
  }
  var gapMs = (level === 'light') ? 450 : 650;

  vibrateOnce(mode);
  var i;
  for (i = 1; i < count; i++) {
    (function (delayMs) {
      var id = setTimeout(function () {
        vibrateOnce(mode);
      }, delayMs);
      activeTimers.push(id);
    })(i * gapMs);
  }
}

function setKeepScreenOn(enabled) {
  try {
    brightness.setKeepScreenOn({
      keepScreenOn: !!enabled,
      success: function () {},
      fail: function () {}
    });
  } catch (e) {
    // Ignore on previewer
  }
}

/**
 * Pure helper: determines whether a 15m / 5m / Friday-30m / Kerahat milestone should fire now.
 * Respects user toggle settings ({ warn15, warn5, warnKerahat, warnFriday }).
 */
function detectAlertMilestone(status, todayDateKey, lastFiredMap, settings) {
  if (!status) {
    return null;
  }
  var cfg = settings || {};
  var enable15 = cfg.warn15 !== false;
  var enable5 = cfg.warn5 !== false;
  var enableKerahat = cfg.warnKerahat !== false;
  var enableFriday = cfg.warnFriday !== false;

  var prefix = todayDateKey + '#' + status.nextIndex + '#' + (status.isTomorrow ? 'T' : 'D');

  // 1. 5-minute urgent warning window (5:00 down to 0:01)
  if (enable5 && status.remainingSec <= 300 && status.remainingSec > 0) {
    var key5 = prefix + '#WARN5';
    if (!lastFiredMap[key5]) {
      return {
        key: key5,
        kind: 'WARN5',
        badge: '5 DK KALA • SON UYARI',
        title: status.nextName + ' Vaktine 5 dk!',
        subtitle: 'Vakit saati: ' + status.nextTimeText,
        pulses: 3,
        bgColor: '#4A1212',
        borderColor: '#FF6B57'
      };
    }
  } else if (enable15 && status.remainingSec <= 900 && status.remainingSec > 300) {
    // 2. 15-minute first warning window (15:00 down to 5:01)
    var key15 = prefix + '#WARN15';
    if (!lastFiredMap[key15]) {
      return {
        key: key15,
        kind: 'WARN15',
        badge: '15 DK KALA • 1. UYARI',
        title: status.nextName + ' Vaktine 15 dk',
        subtitle: 'Vakit saati: ' + status.nextTimeText,
        pulses: 2,
        bgColor: '#0A3527',
        borderColor: '#E5B95C'
      };
    }
  }

  // 3. Friday (Cuma) special 30-minute reminder before Ogle
  if (enableFriday && status.isFriday && status.fridayOgleRemainingSec > 900 && status.fridayOgleRemainingSec <= 1800) {
    var keyCuma = todayDateKey + '#CUMA30';
    if (!lastFiredMap[keyCuma]) {
      return {
        key: keyCuma,
        kind: 'CUMA30',
        badge: 'CUMA VAKTİ HATIRLATMA',
        title: 'Cuma Namazına 30 dk!',
        subtitle: 'Cuma (Öğle): ' + status.fridayOgleTimeText,
        pulses: 2,
        bgColor: '#0A3527',
        borderColor: '#2EE69A'
      };
    }
  }

  // 4. Active Kerahat window start
  if (enableKerahat && status.activeKerahat) {
    var keyK = todayDateKey + '#KERAHAT#' + status.activeKerahat.key;
    if (!lastFiredMap[keyK]) {
      return {
        key: keyK,
        kind: 'KERAHAT',
        badge: 'KERAHAT VAKTİ BAŞLADI',
        title: status.activeKerahat.title,
        subtitle: status.activeKerahat.rangeText,
        pulses: 2,
        bgColor: '#421B06',
        borderColor: '#E07A20'
      };
    }
  }

  return null;
}

export default {
  vibrateOnce: vibrateOnce,
  vibrateAlert: vibrateAlert,
  clearTimers: clearTimers,
  setKeepScreenOn: setKeepScreenOn,
  detectAlertMilestone: detectAlertMilestone
};
