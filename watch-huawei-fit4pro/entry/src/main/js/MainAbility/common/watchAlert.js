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
 * Triggers an unmistakable multi-pulse wrist vibration pattern for
 * 15-min (2 long), 5-min (3 long), Prayer Arrival (3 long), or Kerahat (2 long).
 */
function vibrateAlert(pulseCount) {
  clearTimers();
  var count = pulseCount && pulseCount > 0 ? pulseCount : 3;
  vibrateOnce('long');
  var i;
  for (i = 1; i < count; i++) {
    (function (delayMs) {
      var id = setTimeout(function () {
        vibrateOnce('long');
      }, delayMs);
      activeTimers.push(id);
    })(i * 650);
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
 * Pure helper: determines whether a 15m / 5m / Kerahat / Prayer milestone should fire now.
 * Returns { key, kind, badge, title, subtitle, pulses, bgColor, borderColor } or null.
 */
function detectAlertMilestone(status, todayDateKey, lastFiredMap) {
  if (!status) {
    return null;
  }
  var prefix = todayDateKey + '#' + status.nextIndex + '#' + (status.isTomorrow ? 'T' : 'D');

  // 1. 5-minute urgent warning window (5:00 down to 0:01)
  if (status.remainingSec <= 300 && status.remainingSec > 0) {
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
  } else if (status.remainingSec <= 900 && status.remainingSec > 300) {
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

  // 3. Active Kerahat window start
  if (status.activeKerahat) {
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
