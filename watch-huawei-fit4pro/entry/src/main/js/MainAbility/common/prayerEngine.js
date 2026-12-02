/**
 * Pure ES5 / JerryScript-safe Diyanet astronomical prayer time & Kerahat engine
 * for Huawei Watch Fit 4 Pro (HarmonyOS Lite Wearable).
 *
 * Calibrated identically to Android PrayerTimeCalculator.kt (Diyanet 18 / 17 deg + temkin offsets).
 * Works 100% offline with tiny heap footprint.
 */

var PI = Math.PI;

var DIYANET = {
  fajrAngle: 18.0,
  ishaAngle: 17.0,
  asrShadowFactor: 1.0,
  imsakOffsetMin: 0,
  gunesOffsetMin: -7,
  ogleOffsetMin: 5,
  ikindiOffsetMin: 4,
  aksamOffsetMin: 7,
  yatsiOffsetMin: 1
};

var PRAYER_NAMES = ['İmsak', 'Güneş', 'Öğle', 'İkindi', 'Akşam', 'Yatsı'];

var HIJRI_MONTHS_TR = [
  'Muharrem', 'Safer', 'Rebiülevvel', 'Rebiülahir',
  'Cemaziyelevvel', 'Cemaziyelahir', 'Recep', 'Şaban',
  'Ramazan', 'Şevval', 'Zilkade', 'Zilhicce'
];

var KERAHAT_MINUTES = 45;

function positiveMod(value, mod) {
  var r = value % mod;
  return r < 0 ? r + mod : r;
}

function fixAngle(a) {
  return positiveMod(a, 360.0);
}

function fixHour(h) {
  return positiveMod(h, 24.0);
}

function sinDeg(deg) {
  return Math.sin(deg * PI / 180.0);
}

function cosDeg(deg) {
  return Math.cos(deg * PI / 180.0);
}

function tanDeg(deg) {
  return Math.tan(deg * PI / 180.0);
}

function asinDeg(x) {
  return Math.asin(x) * 180.0 / PI;
}

function acosDeg(x) {
  return Math.acos(x) * 180.0 / PI;
}

function atanDeg(x) {
  return Math.atan(x) * 180.0 / PI;
}

function atan2Deg(y, x) {
  return Math.atan2(y, x) * 180.0 / PI;
}

function julianDay(year, month, day) {
  var y = year;
  var m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  var a = Math.floor(y / 100.0);
  var b = 2.0 - a + Math.floor(a / 4.0);
  return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
}

function sunPosition(jd) {
  var d = jd - 2451545.0;
  var g = fixAngle(357.529 + 0.98560028 * d);
  var q = fixAngle(280.459 + 0.98564736 * d);
  var l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g));
  var e = 23.439 - 0.00000036 * d;
  var ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0;
  var eqt = q / 15.0 - fixHour(ra);
  var decl = asinDeg(sinDeg(e) * sinDeg(l));
  return { decl: decl, eqt: eqt };
}

function midDay(jd) {
  var pos = sunPosition(jd);
  return fixHour(12.0 - pos.eqt);
}

function sunAngleTime(jd, latitude, altitudeDeg, isMorning) {
  var pos = sunPosition(jd);
  var noon = midDay(jd);
  var cosH = (sinDeg(altitudeDeg) - sinDeg(latitude) * sinDeg(pos.decl)) /
    (cosDeg(latitude) * cosDeg(pos.decl));
  if (cosH < -1.0 || cosH > 1.0) {
    return NaN;
  }
  var t = acosDeg(cosH) / 15.0;
  return isMorning ? (noon - t) : (noon + t);
}

function asrTime(jd, latitude, shadowFactor) {
  var pos = sunPosition(jd);
  var altitudeDeg = atanDeg(1.0 / (shadowFactor + tanDeg(Math.abs(latitude - pos.decl))));
  return sunAngleTime(jd, latitude, altitudeDeg, false);
}

function hoursToTotalMinutes(hours) {
  if (isNaN(hours) || !isFinite(hours)) {
    return 0;
  }
  var normalized = positiveMod(hours, 24.0);
  return Math.round(normalized * 60.0) % 1440;
}

function pad2(n) {
  var v = Math.floor(n);
  return v < 10 ? ('0' + v) : ('' + v);
}

function formatMinutes(totalMin) {
  var m = positiveMod(totalMin, 1440);
  var hh = Math.floor(m / 60);
  var mm = m % 60;
  return pad2(hh) + ':' + pad2(mm);
}

function formatDurationHMS(totalSeconds) {
  var sec = totalSeconds < 0 ? 0 : Math.floor(totalSeconds);
  var h = Math.floor(sec / 3600);
  var m = Math.floor((sec % 3600) / 60);
  var s = sec % 60;
  return pad2(h) + ':' + pad2(m) + ':' + pad2(s);
}

function formatDurationMS(totalSeconds) {
  var sec = totalSeconds < 0 ? 0 : Math.floor(totalSeconds);
  var m = Math.floor(sec / 60);
  var s = sec % 60;
  return pad2(m) + ':' + pad2(s);
}

function computeHijriDateTurkish(year, month, day) {
  var jd = Math.floor(julianDay(year, month, day)) + 1;
  var l0 = jd - 1948440 + 10632;
  var n = Math.floor((l0 - 1) / 10631);
  var l1 = l0 - 10631 * n + 354;
  var j = Math.floor((10985 - l1) / 5316) * Math.floor((50 * l1) / 17719) +
    Math.floor(l1 / 5670) * Math.floor((43 * l1) / 15238);
  var l2 = l1 - Math.floor((30 - j) / 15) * Math.floor((17719 * j) / 50) -
    Math.floor(j / 16) * Math.floor((15238 * j) / 43) + 29;
  var hMonth = Math.floor((24 * l2) / 709);
  if (hMonth < 1) {
    hMonth = 1;
  } else if (hMonth > 12) {
    hMonth = 12;
  }
  var hDay = l2 - Math.floor((709 * hMonth) / 24);
  if (hDay < 1) {
    hDay = 1;
  } else if (hDay > 30) {
    hDay = 30;
  }
  var hYear = 30 * n + j - 30;
  return hDay + ' ' + HIJRI_MONTHS_TR[hMonth - 1] + ' ' + hYear;
}

/**
 * Calculates 6 Diyanet prayer times in minutes since midnight for (year, month 1..12, day).
 * If tzOffsetHours is omitted, uses the device's current timezone offset for that date.
 */
function calculatePrayerDay(year, month, day, latitude, longitude, tzOffsetHours) {
  var tz = tzOffsetHours;
  if (tz === undefined || tz === null || isNaN(tz)) {
    var localNoon = new Date(year, month - 1, day, 12, 0, 0);
    tz = -localNoon.getTimezoneOffset() / 60.0;
  }

  var jd0 = julianDay(year, month, day) - longitude / (15.0 * 24.0);

  var tImsak = 5.0 / 24.0;
  var tGunes = 6.0 / 24.0;
  var tOgle = 12.0 / 24.0;
  var tIkindi = 13.0 / 24.0;
  var tAksam = 18.0 / 24.0;
  var tYatsi = 18.0 / 24.0;

  var pass;
  for (pass = 0; pass < 2; pass++) {
    var fajrH = sunAngleTime(jd0 + tImsak, latitude, -DIYANET.fajrAngle, true);
    var sunriseH = sunAngleTime(jd0 + tGunes, latitude, -0.8333, true);
    var dhuhrH = midDay(jd0 + tOgle);
    var asrH = asrTime(jd0 + tIkindi, latitude, DIYANET.asrShadowFactor);
    var sunsetH = sunAngleTime(jd0 + tAksam, latitude, -0.8333, false);
    var ishaH = sunAngleTime(jd0 + tYatsi, latitude, -DIYANET.ishaAngle, false);

    var nightHours = positiveMod(sunriseH - sunsetH, 24.0);
    var safeFajr = isNaN(fajrH) ? (sunriseH - (DIYANET.fajrAngle / 60.0) * nightHours) : fajrH;
    var safeIsha = isNaN(ishaH) ? (sunsetH + (DIYANET.ishaAngle / 60.0) * nightHours) : ishaH;

    tImsak = safeFajr / 24.0;
    tGunes = sunriseH / 24.0;
    tOgle = dhuhrH / 24.0;
    tIkindi = asrH / 24.0;
    tAksam = sunsetH / 24.0;
    tYatsi = safeIsha / 24.0;
  }

  var shift = tz - longitude / 15.0;
  var mins = [
    hoursToTotalMinutes(tImsak * 24.0 + shift + DIYANET.imsakOffsetMin / 60.0),
    hoursToTotalMinutes(tGunes * 24.0 + shift + DIYANET.gunesOffsetMin / 60.0),
    hoursToTotalMinutes(tOgle * 24.0 + shift + DIYANET.ogleOffsetMin / 60.0),
    hoursToTotalMinutes(tIkindi * 24.0 + shift + DIYANET.ikindiOffsetMin / 60.0),
    hoursToTotalMinutes(tAksam * 24.0 + shift + DIYANET.aksamOffsetMin / 60.0),
    hoursToTotalMinutes(tYatsi * 24.0 + shift + DIYANET.yatsiOffsetMin / 60.0)
  ];

  var items = [];
  var i;
  for (i = 0; i < 6; i++) {
    items.push({
      index: i,
      name: PRAYER_NAMES[i],
      minutes: mins[i],
      timeText: formatMinutes(mins[i])
    });
  }

  var kerahat = [
    {
      key: 'SABAH',
      title: 'Sabah Kerahati',
      note: 'İşrak vaktine kadar namaz kılınmaz',
      startMin: mins[1],
      endMin: mins[1] + KERAHAT_MINUTES,
      rangeText: formatMinutes(mins[1]) + ' - ' + formatMinutes(mins[1] + KERAHAT_MINUTES)
    },
    {
      key: 'OGLE',
      title: 'Öğle Kerahati',
      note: 'Güneş tepedeyken namaz kılınmaz',
      startMin: mins[2] - KERAHAT_MINUTES,
      endMin: mins[2],
      rangeText: formatMinutes(mins[2] - KERAHAT_MINUTES) + ' - ' + formatMinutes(mins[2])
    },
    {
      key: 'AKSAM',
      title: 'Akşam Kerahati',
      note: 'Sadece o günün ikindi farzı kılınabilir',
      startMin: mins[4] - KERAHAT_MINUTES,
      endMin: mins[4],
      rangeText: formatMinutes(mins[4] - KERAHAT_MINUTES) + ' - ' + formatMinutes(mins[4])
    }
  ];

  return {
    dateKey: year + '-' + pad2(month) + '-' + pad2(day),
    hijriText: computeHijriDateTurkish(year, month, day),
    minutes: mins,
    items: items,
    kerahat: kerahat
  };
}

/**
 * Evaluates live countdown & active Kerahat state at [nowDate] (JS Date).
 */
function evaluateLiveStatus(todayDay, tomorrowDay, nowDate) {
  var nowSec = nowDate.getHours() * 3600 + nowDate.getMinutes() * 60 + nowDate.getSeconds();
  var nextIndex = -1;
  var nextName = PRAYER_NAMES[0];
  var nextTimeText = tomorrowDay.items[0].timeText;
  var remainingSec = 0;
  var prevSec = 0;
  var targetSec = 0;
  var isTomorrow = false;

  var i;
  for (i = 0; i < 6; i++) {
    var pSec = todayDay.minutes[i] * 60;
    if (pSec > nowSec) {
      nextIndex = i;
      nextName = PRAYER_NAMES[i];
      nextTimeText = todayDay.items[i].timeText;
      remainingSec = pSec - nowSec;
      targetSec = pSec;
      prevSec = i > 0 ? (todayDay.minutes[i - 1] * 60) : (todayDay.minutes[5] * 60 - 86400);
      break;
    }
  }

  if (nextIndex === -1) {
    isTomorrow = true;
    nextIndex = 0;
    nextName = PRAYER_NAMES[0];
    nextTimeText = tomorrowDay.items[0].timeText;
    prevSec = todayDay.minutes[5] * 60;
    targetSec = 86400 + tomorrowDay.minutes[0] * 60;
    remainingSec = targetSec - nowSec;
  }

  var span = targetSec - prevSec;
  if (span <= 0) {
    span = 1;
  }
  var elapsed = nowSec - prevSec;
  if (elapsed < 0) {
    elapsed = 0;
  }
  var progressPercent = Math.round((elapsed * 100) / span);
  if (progressPercent < 0) {
    progressPercent = 0;
  } else if (progressPercent > 100) {
    progressPercent = 100;
  }

  // Active Kerahat window check
  var activeKerahat = null;
  var k;
  for (k = 0; k < todayDay.kerahat.length; k++) {
    var w = todayDay.kerahat[k];
    var startSec = w.startMin * 60;
    var endSec = w.endMin * 60;
    if (nowSec >= startSec && nowSec < endSec) {
      var kRem = endSec - nowSec;
      activeKerahat = {
        key: w.key,
        title: w.title,
        note: w.note,
        rangeText: w.rangeText,
        remainingSec: kRem,
        remainingText: formatDurationMS(kRem)
      };
      break;
    }
  }

  return {
    nextIndex: nextIndex,
    isTomorrow: isTomorrow,
    nextName: nextName,
    nextTimeText: nextTimeText,
    remainingSec: remainingSec,
    remainingText: formatDurationHMS(remainingSec),
    progressPercent: progressPercent,
    activeKerahat: activeKerahat
  };
}

export default {
  PRAYER_NAMES: PRAYER_NAMES,
  calculatePrayerDay: calculatePrayerDay,
  evaluateLiveStatus: evaluateLiveStatus,
  computeHijriDateTurkish: computeHijriDateTurkish,
  formatMinutes: formatMinutes,
  formatDurationHMS: formatDurationHMS,
  formatDurationMS: formatDurationMS
};
