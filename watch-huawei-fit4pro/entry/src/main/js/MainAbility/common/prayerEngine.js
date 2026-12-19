/**
 * Pure ES5 / JerryScript-safe multi-method astronomical prayer time, Sabah Adhan timing,
 * Ramadan/Fasting countdown, 4-stage urgency color & Kerahat engine
 * for Huawei Watch Fit 4 Pro & Watch GT 5 (HarmonyOS Lite Wearable).
 *
 * Calibrated identically to Android PrayerTimeCalculator.kt, AppSettings.kt & StatusBarCountdownIcon.kt.
 * Works 100% offline with tiny heap footprint.
 */

var PI = Math.PI;

var CALC_METHODS = [
  {
    id: 'DIYANET',
    name: 'Diyanet',
    desc: '18° / 17° + temkin',
    fajrAngle: 18.0,
    ishaAngle: 17.0,
    ishaMinAfterMaghrib: 0,
    asrShadowFactor: 1.0,
    imsakOffsetMin: 0,
    gunesOffsetMin: -7,
    ogleOffsetMin: 5,
    ikindiOffsetMin: 4,
    aksamOffsetMin: 7,
    yatsiOffsetMin: 1
  },
  {
    id: 'MWL',
    name: 'Dünya İslam B. (MWL)',
    desc: '18° / 17°',
    fajrAngle: 18.0,
    ishaAngle: 17.0,
    ishaMinAfterMaghrib: 0,
    asrShadowFactor: 1.0,
    imsakOffsetMin: 0,
    gunesOffsetMin: 0,
    ogleOffsetMin: 0,
    ikindiOffsetMin: 0,
    aksamOffsetMin: 0,
    yatsiOffsetMin: 0
  },
  {
    id: 'UMM_AL_QURA',
    name: "Ümmü'l-Kura (Mekke)",
    desc: '18.5° / +90 dk',
    fajrAngle: 18.5,
    ishaAngle: 0,
    ishaMinAfterMaghrib: 90,
    asrShadowFactor: 1.0,
    imsakOffsetMin: 0,
    gunesOffsetMin: 0,
    ogleOffsetMin: 0,
    ikindiOffsetMin: 0,
    aksamOffsetMin: 0,
    yatsiOffsetMin: 0
  },
  {
    id: 'EGYPT',
    name: 'Mısır Kurumu',
    desc: '19.5° / 17.5°',
    fajrAngle: 19.5,
    ishaAngle: 17.5,
    ishaMinAfterMaghrib: 0,
    asrShadowFactor: 1.0,
    imsakOffsetMin: 0,
    gunesOffsetMin: 0,
    ogleOffsetMin: 0,
    ikindiOffsetMin: 0,
    aksamOffsetMin: 0,
    yatsiOffsetMin: 0
  },
  {
    id: 'ISNA',
    name: 'ISNA (K. Amerika)',
    desc: '15° / 15°',
    fajrAngle: 15.0,
    ishaAngle: 15.0,
    ishaMinAfterMaghrib: 0,
    asrShadowFactor: 1.0,
    imsakOffsetMin: 0,
    gunesOffsetMin: 0,
    ogleOffsetMin: 0,
    ikindiOffsetMin: 0,
    aksamOffsetMin: 0,
    yatsiOffsetMin: 0
  },
  {
    id: 'KARACHI',
    name: 'Karaçi Üniv.',
    desc: '18° / 18°',
    fajrAngle: 18.0,
    ishaAngle: 18.0,
    ishaMinAfterMaghrib: 0,
    asrShadowFactor: 1.0,
    imsakOffsetMin: 0,
    gunesOffsetMin: 0,
    ogleOffsetMin: 0,
    ikindiOffsetMin: 0,
    aksamOffsetMin: 0,
    yatsiOffsetMin: 0
  }
];

function getMethod(methodId) {
  var i;
  for (i = 0; i < CALC_METHODS.length; i++) {
    if (CALC_METHODS[i].id === methodId) {
      return CALC_METHODS[i];
    }
  }
  return CALC_METHODS[0];
}

var PRAYER_NAMES = ['İmsak', 'Güneş', 'Öğle', 'İkindi', 'Akşam', 'Yatsı'];

var HIJRI_MONTHS_TR = [
  'Muharrem', 'Safer', 'Rebiülevvel', 'Rebiülahir',
  'Cemaziyelevvel', 'Cemaziyelahir', 'Recep', 'Şaban',
  'Ramazan', 'Şevval', 'Zilkade', 'Zilhicce'
];

var KERAHAT_MINUTES = 45;
var DIYANET_SABAH_BEFORE_SUNRISE_MIN = 60;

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
  var delta = Math.abs(latitude - pos.decl);
  if (delta > 89.5) {
    delta = 89.5;
  }
  var altitudeDeg = atanDeg(1.0 / (shadowFactor + tanDeg(delta)));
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

function computeHijriInfo(year, month, day) {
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
  return {
    day: hDay,
    month: hMonth,
    year: hYear,
    isRamadan: (hMonth === 9),
    text: hDay + ' ' + HIJRI_MONTHS_TR[hMonth - 1] + ' ' + hYear
  };
}

function computeHijriDateTurkish(year, month, day) {
  return computeHijriInfo(year, month, day).text;
}

/**
 * Calculates 6 prayer times in minutes since midnight for (year, month 1..12, day).
 * Includes polar latitude safety (aqrab al-bilad ±65°), per-prayer DST conversion,
 * and post-midnight Yatsı handling.
 */
function calculatePrayerDay(year, month, day, latitude, longitude, tzOffsetHours, methodId) {
  var method = getMethod(methodId);
  var useLocalDst = (tzOffsetHours === undefined || tzOffsetHours === null || isNaN(tzOffsetHours));
  var jd0 = julianDay(year, month, day) - longitude / (15.0 * 24.0);

  // Polar safety: if sunrise or sunset cannot occur at this latitude on this date, clamp to ±65°
  var probeRise = sunAngleTime(jd0 + 6.0 / 24.0, latitude, -0.8333, true);
  var probeSet = sunAngleTime(jd0 + 18.0 / 24.0, latitude, -0.8333, false);
  var calcLat = latitude;
  if (isNaN(probeRise) || isNaN(probeSet)) {
    if (calcLat > 65.0) {
      calcLat = 65.0;
    } else if (calcLat < -65.0) {
      calcLat = -65.0;
    }
  }

  var tImsak = 5.0 / 24.0;
  var tGunes = 6.0 / 24.0;
  var tOgle = 12.0 / 24.0;
  var tIkindi = 13.0 / 24.0;
  var tAksam = 18.0 / 24.0;
  var tYatsi = 18.0 / 24.0;

  var pass;
  for (pass = 0; pass < 2; pass++) {
    var fajrH = sunAngleTime(jd0 + tImsak, calcLat, -method.fajrAngle, true);
    var sunriseH = sunAngleTime(jd0 + tGunes, calcLat, -0.8333, true);
    var dhuhrH = midDay(jd0 + tOgle);
    var asrH = asrTime(jd0 + tIkindi, calcLat, method.asrShadowFactor);
    var sunsetH = sunAngleTime(jd0 + tAksam, calcLat, -0.8333, false);
    var ishaH;
    if (method.ishaMinAfterMaghrib > 0) {
      ishaH = sunsetH + method.ishaMinAfterMaghrib / 60.0;
    } else {
      ishaH = sunAngleTime(jd0 + tYatsi, calcLat, -method.ishaAngle, false);
    }

    var nightHours = positiveMod(sunriseH - sunsetH, 24.0);
    var safeFajr = isNaN(fajrH) ? (sunriseH - (method.fajrAngle / 60.0) * nightHours) : fajrH;
    var safeIsha = isNaN(ishaH) ? (sunsetH + ((method.ishaAngle || 17.0) / 60.0) * nightHours) : ishaH;

    tImsak = safeFajr / 24.0;
    tGunes = sunriseH / 24.0;
    tOgle = dhuhrH / 24.0;
    tIkindi = asrH / 24.0;
    tAksam = sunsetH / 24.0;
    tYatsi = safeIsha / 24.0;
  }

  var lonHours = longitude / 15.0;
  var utcDayMs = Date.UTC(year, month - 1, day, 0, 0, 0);

  function toPrayerMinute(solarFrac, offsetMin) {
    var solarHours = solarFrac * 24.0;
    if (isNaN(solarHours) || !isFinite(solarHours)) {
      return 0;
    }
    if (!useLocalDst) {
      return hoursToTotalMinutes(solarHours + (tzOffsetHours - lonHours) + offsetMin / 60.0);
    }
    var utcHours = solarHours - lonHours + offsetMin / 60.0;
    var d = new Date(utcDayMs + Math.round(utcHours * 60.0) * 60000);
    return d.getHours() * 60 + d.getMinutes();
  }

  var mins = [
    toPrayerMinute(tImsak, method.imsakOffsetMin),
    toPrayerMinute(tGunes, method.gunesOffsetMin),
    toPrayerMinute(tOgle, method.ogleOffsetMin),
    toPrayerMinute(tIkindi, method.ikindiOffsetMin),
    toPrayerMinute(tAksam, method.aksamOffsetMin),
    toPrayerMinute(tYatsi, method.yatsiOffsetMin)
  ];

  // Post-midnight Yatsı (e.g. summer Europe 00:30 / 01:08) belongs after Akşam on the timeline
  if (mins[5] < mins[4]) {
    mins[5] += 1440;
  }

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

  var hijri = computeHijriInfo(year, month, day);
  return {
    dateKey: year + '-' + pad2(month) + '-' + pad2(day),
    methodId: method.id,
    methodName: method.name,
    hijriText: hijri.text,
    hijriMonth: hijri.month,
    isRamadan: hijri.isRamadan,
    minutes: mins,
    items: items,
    kerahat: kerahat
  };
}

/**
 * Resolves effective Sabah Adhan minute for [day] matching Android AppSettings.resolveSabahAdhanTime:
 * - 'DIYANET': Güneş - 60 dk outside Ramadan, exact İmsak during Ramadan.
 * - 'IMSAK_PLUS': İmsak + sabahDelayMin.
 * Always clamped to [İmsak, Güneş - 5 dk].
 */
function resolveSabahAdhanMin(day, settings) {
  var cfg = settings || {};
  var imsakMin = day.minutes[0];
  var gunesMin = day.minutes[1];
  var latestSafe = gunesMin - 5;
  var maxAllowed = latestSafe > imsakMin ? latestSafe : imsakMin;
  var mode = cfg.sabahMode === 'IMSAK_PLUS' ? 'IMSAK_PLUS' : 'DIYANET';
  var raw;

  if (mode === 'DIYANET') {
    raw = day.isRamadan ? imsakMin : (gunesMin - DIYANET_SABAH_BEFORE_SUNRISE_MIN);
  } else {
    var delay = typeof cfg.sabahDelayMin === 'number' ? Math.floor(cfg.sabahDelayMin) : 30;
    if (delay < 0) {
      delay = 0;
    } else if (delay > 90) {
      delay = 90;
    }
    raw = imsakMin + delay;
  }

  if (raw < imsakMin) {
    return imsakMin;
  }
  if (raw > maxAllowed) {
    return maxAllowed;
  }
  return raw;
}

/**
 * 4-stage urgency color matching Android v1.2.4 (floor minutes so number matches live MM:SS):
 * - 60..31 min: Green (#22C55E)
 * - 30..16 min: Gold (#E5B95C)
 * - 15..6 min: Orange (#F97316)
 * - 5..1 min: Red (#EF4444)
 */
function urgencyStage(remainingSec) {
  var safeSec = remainingSec > 0 ? remainingSec : 0;
  var displayMin = Math.floor(safeSec / 60);
  if (displayMin < 1 && safeSec > 0) {
    displayMin = 1;
  }
  if (displayMin <= 0 || displayMin > 60) {
    return {
      inLast60: false,
      displayMin: displayMin,
      borderColor: '#156248',
      accentColor: '#E5B95C',
      fsBgColor: '#061C15',
      tagBg: '#156248',
      tagText: ''
    };
  }
  if (displayMin <= 5) {
    return {
      inLast60: true,
      displayMin: displayMin,
      borderColor: '#EF4444',
      accentColor: '#FF6B6B',
      fsBgColor: '#360F0F',
      tagBg: '#C9382B',
      tagText: 'SON ' + displayMin + ' DK!'
    };
  }
  if (displayMin <= 15) {
    return {
      inLast60: true,
      displayMin: displayMin,
      borderColor: '#F97316',
      accentColor: '#FB923C',
      fsBgColor: '#2B1506',
      tagBg: '#C2510C',
      tagText: 'SON ' + displayMin + ' DK'
    };
  }
  if (displayMin <= 30) {
    return {
      inLast60: true,
      displayMin: displayMin,
      borderColor: '#E5B95C',
      accentColor: '#F6DF9E',
      fsBgColor: '#1E1A07',
      tagBg: '#9C6B12',
      tagText: 'SON ' + displayMin + ' DK'
    };
  }
  return {
    inLast60: true,
    displayMin: displayMin,
    borderColor: '#22C55E',
    accentColor: '#4ADE80',
    fsBgColor: '#062417',
    tagBg: '#15803D',
    tagText: 'SON ' + displayMin + ' DK'
  };
}

/**
 * Computes Ramadan / Fasting countdown (İftara Kalan or Sahura Kalan).
 */
function computeFastingStatus(todayDay, tomorrowDay, nowDate) {
  var nowSec = nowDate.getHours() * 3600 + nowDate.getMinutes() * 60 + nowDate.getSeconds();
  var imsakSec = todayDay.minutes[0] * 60;
  var aksamSec = todayDay.minutes[4] * 60;
  var rem;
  if (nowSec >= imsakSec && nowSec < aksamSec) {
    rem = aksamSec - nowSec;
    return {
      isIftar: true,
      label: 'İftara',
      fullLabel: 'İftara Kalan',
      targetText: todayDay.items[4].timeText,
      remainingSec: rem,
      remainingText: formatDurationHMS(rem)
    };
  }
  if (nowSec < imsakSec) {
    rem = imsakSec - nowSec;
    return {
      isIftar: false,
      label: 'Sahura',
      fullLabel: 'Sahura Kalan',
      targetText: todayDay.items[0].timeText,
      remainingSec: rem,
      remainingText: formatDurationHMS(rem)
    };
  }
  rem = (86400 + tomorrowDay.minutes[0] * 60) - nowSec;
  return {
    isIftar: false,
    label: 'Sahura',
    fullLabel: 'Sahura Kalan',
    targetText: tomorrowDay.items[0].timeText,
    remainingSec: rem,
    remainingText: formatDurationHMS(rem)
  };
}

/**
 * Builds chronological day timeline (6 or 7 slots when Sabah Adhan is shifted after İmsak).
 */
function buildTimeline(day, isFriday, settings) {
  var slots = [];
  var sabahMin = resolveSabahAdhanMin(day, settings);
  var showSabah = (sabahMin > day.minutes[0]);
  slots.push({
    prayerIndex: 0,
    isSabahAdhan: false,
    name: PRAYER_NAMES[0],
    shortName: 'İmsak',
    minutes: day.minutes[0],
    timeText: day.items[0].timeText
  });
  if (showSabah) {
    slots.push({
      prayerIndex: 6,
      isSabahAdhan: true,
      name: 'Sabah',
      shortName: 'Sabah',
      minutes: sabahMin,
      timeText: formatMinutes(sabahMin)
    });
  }
  var i;
  for (i = 1; i < 6; i++) {
    slots.push({
      prayerIndex: i,
      isSabahAdhan: false,
      name: (isFriday && i === 2) ? 'Cuma (Öğle)' : PRAYER_NAMES[i],
      shortName: (isFriday && i === 2) ? 'Cuma' : PRAYER_NAMES[i],
      minutes: day.minutes[i],
      timeText: day.items[i].timeText
    });
  }
  return slots;
}

/**
 * Evaluates live countdown, Sabah Adhan slot, 4-stage urgency color, active Kerahat,
 * Friday (Cuma), and Ramadan/Fasting status at [nowDate].
 */
function evaluateLiveStatus(todayDay, tomorrowDay, nowDate, settings) {
  var nowSec = nowDate.getHours() * 3600 + nowDate.getMinutes() * 60 + nowDate.getSeconds();
  var isFriday = (nowDate.getDay() === 5);
  var todaySlots = buildTimeline(todayDay, isFriday, settings);
  var tomorrowIsFriday = (nowDate.getDay() === 4);
  var tomorrowSlots = buildTimeline(tomorrowDay, tomorrowIsFriday, settings);

  var nextSlotIdx = -1;
  var nextIndex = 0;
  var nextName = tomorrowSlots[0].name;
  var nextTimeText = tomorrowSlots[0].timeText;
  var remainingSec = 0;
  var prevSec = 0;
  var targetSec = 0;
  var isTomorrow = false;

  var i;
  for (i = 0; i < todaySlots.length; i++) {
    var pSec = todaySlots[i].minutes * 60;
    if (pSec > nowSec) {
      nextSlotIdx = i;
      nextIndex = todaySlots[i].prayerIndex;
      nextName = todaySlots[i].name;
      nextTimeText = todaySlots[i].timeText;
      remainingSec = pSec - nowSec;
      targetSec = pSec;
      prevSec = i > 0
        ? (todaySlots[i - 1].minutes * 60)
        : (todaySlots[todaySlots.length - 1].minutes * 60 - 86400);
      break;
    }
  }

  if (nextSlotIdx === -1) {
    isTomorrow = true;
    nextSlotIdx = 0;
    nextIndex = tomorrowSlots[0].prayerIndex;
    nextName = tomorrowSlots[0].name;
    nextTimeText = tomorrowSlots[0].timeText;
    prevSec = todaySlots[todaySlots.length - 1].minutes * 60;
    targetSec = 86400 + tomorrowSlots[0].minutes * 60;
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

  // Friday (Cuma) remaining seconds until Ogle (index 2)
  var fridayOgleRemainingSec = -1;
  var fridayOgleTimeText = todayDay.items[2].timeText;
  if (isFriday) {
    var ogleSec = todayDay.minutes[2] * 60;
    if (ogleSec > nowSec) {
      fridayOgleRemainingSec = ogleSec - nowSec;
    }
  }

  // Upcoming 3 slots for bottom preview strip
  var upcoming = [];
  var srcSlots = isTomorrow ? tomorrowSlots : todaySlots;
  var u;
  for (u = 0; u < 3; u++) {
    var idx = nextSlotIdx + u;
    if (idx < srcSlots.length) {
      upcoming.push({ name: srcSlots[idx].shortName, timeText: srcSlots[idx].timeText });
    } else {
      var wrap = tomorrowSlots[(idx - srcSlots.length) % tomorrowSlots.length];
      upcoming.push({ name: wrap.shortName, timeText: wrap.timeText });
    }
  }

  var sabahMin = resolveSabahAdhanMin(todayDay, settings);
  var urgency = urgencyStage(remainingSec);
  var fasting = computeFastingStatus(todayDay, tomorrowDay, nowDate);

  return {
    nextIndex: nextIndex,
    nextSlotIdx: nextSlotIdx,
    isTomorrow: isTomorrow,
    isFriday: isFriday,
    fridayOgleRemainingSec: fridayOgleRemainingSec,
    fridayOgleTimeText: fridayOgleTimeText,
    nextName: nextName,
    nextTimeText: nextTimeText,
    remainingSec: remainingSec,
    remainingText: formatDurationHMS(remainingSec),
    progressPercent: progressPercent,
    activeKerahat: activeKerahat,
    sabahAdhanMin: sabahMin,
    sabahAdhanText: formatMinutes(sabahMin),
    urgency: urgency,
    fasting: fasting,
    upcoming: upcoming,
    todaySlots: todaySlots
  };
}

export default {
  CALC_METHODS: CALC_METHODS,
  getMethod: getMethod,
  PRAYER_NAMES: PRAYER_NAMES,
  calculatePrayerDay: calculatePrayerDay,
  evaluateLiveStatus: evaluateLiveStatus,
  computeHijriInfo: computeHijriInfo,
  computeHijriDateTurkish: computeHijriDateTurkish,
  resolveSabahAdhanMin: resolveSabahAdhanMin,
  urgencyStage: urgencyStage,
  computeFastingStatus: computeFastingStatus,
  buildTimeline: buildTimeline,
  formatMinutes: formatMinutes,
  formatDurationHMS: formatDurationHMS,
  formatDurationMS: formatDurationMS
};
