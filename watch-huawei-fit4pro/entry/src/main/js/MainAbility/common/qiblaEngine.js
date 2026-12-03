/**
 * Pure ES5 / JerryScript-safe Qibla bearing, Kaaba distance, solar azimuth, and <stack> compass dial math.
 * Identical spherical trigonometry to Android QiblaCalculator.kt.
 */

var PI = Math.PI;
var KAABA_LAT = 21.422487;
var KAABA_LON = 39.826206;
var EARTH_RADIUS_KM = 6371.0088;

function toRad(deg) {
  return deg * PI / 180.0;
}

function toDeg(rad) {
  return rad * 180.0 / PI;
}

function norm360(deg) {
  var r = deg % 360.0;
  return r < 0 ? r + 360.0 : r;
}

function bearingDegrees(latitude, longitude) {
  var phi1 = toRad(latitude);
  var phi2 = toRad(KAABA_LAT);
  var dLon = toRad(KAABA_LON - longitude);
  var y = Math.sin(dLon) * Math.cos(phi2);
  var x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);
  return norm360(toDeg(Math.atan2(y, x)));
}

function distanceKm(latitude, longitude) {
  var dLat = toRad(KAABA_LAT - latitude);
  var dLon = toRad(KAABA_LON - longitude);
  var sLat = Math.sin(dLat / 2.0);
  var sLon = Math.sin(dLon / 2.0);
  var a = sLat * sLat + Math.cos(toRad(latitude)) * Math.cos(toRad(KAABA_LAT)) * sLon * sLon;
  var c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
  return EARTH_RADIUS_KM * c;
}

function signedAngleDifference(currentHeadingDeg, qiblaBearingDeg) {
  var diff = (qiblaBearingDeg - currentHeadingDeg) % 360.0;
  if (diff > 180.0) {
    diff -= 360.0;
  }
  if (diff < -180.0) {
    diff += 360.0;
  }
  return diff;
}

function cardinalDirectionTr(bearingDeg) {
  var dirs = ['K', 'KD', 'D', 'GD', 'G', 'GB', 'B', 'KB'];
  var idx = Math.floor(norm360(bearingDeg) / 45.0 + 0.5) % 8;
  return dirs[idx];
}

/**
 * Computes current solar azimuth (0..360 clockwise from North) and altitude (deg)
 * for Sun-assisted Qibla alignment when magnetometer is unavailable.
 */
function solarPosition(dateObj, latitude, longitude) {
  var jd = dateObj.getTime() / 86400000.0 + 2440587.5;
  var d = jd - 2451545.0;
  var g = toRad(norm360(357.529 + 0.98560028 * d));
  var q = norm360(280.459 + 0.98564736 * d);
  var l = toRad(norm360(q + 1.915 * Math.sin(g) + 0.020 * Math.sin(2.0 * g)));
  var e = toRad(23.439 - 0.00000036 * d);

  var decl = Math.asin(Math.sin(e) * Math.sin(l));
  var ra = norm360(toDeg(Math.atan2(Math.cos(e) * Math.sin(l), Math.cos(l))));
  var gmst = norm360(280.46061837 + 360.98564736629 * d);
  var haDeg = norm360(gmst + longitude - ra);
  if (haDeg > 180.0) {
    haDeg -= 360.0;
  }
  var ha = toRad(haDeg);
  var lat = toRad(latitude);

  var sinAlt = Math.sin(lat) * Math.sin(decl) + Math.cos(lat) * Math.cos(decl) * Math.cos(ha);
  if (sinAlt > 1.0) {
    sinAlt = 1.0;
  } else if (sinAlt < -1.0) {
    sinAlt = -1.0;
  }
  var altitudeDeg = toDeg(Math.asin(sinAlt));
  var azY = -Math.sin(ha) * Math.cos(decl);
  var azX = Math.sin(decl) * Math.cos(lat) - Math.cos(decl) * Math.sin(lat) * Math.cos(ha);
  var azimuthDeg = norm360(toDeg(Math.atan2(azY, azX)));

  return {
    azimuthDeg: azimuthDeg,
    altitudeDeg: altitudeDeg,
    isDaylight: altitudeDeg > 0.0
  };
}

function pointOnCircle(cx, cy, radius, angleDeg, halfW, halfH) {
  var rad = toRad(angleDeg);
  var x = Math.round(cx + radius * Math.sin(rad) - halfW);
  var y = Math.round(cy - radius * Math.cos(rad) - halfH);
  return { x: x + 'px', y: y + 'px' };
}

/**
 * Computes <stack> pixel coordinates for the circular watch compass dial.
 * angleDeg = 0 is top (12 o'clock), clockwise positive.
 */
function computeDialState(headingDeg, qiblaBearingDeg, dialSize, sunAzimuthDeg) {
  var size = dialSize || 214;
  var cx = size / 2;
  var cy = size / 2;
  var diff = signedAngleDifference(headingDeg, qiblaBearingDeg);
  var absDiff = Math.abs(diff);
  var isAligned = (absDiff <= 8.0);

  var qiblaRel = diff;
  var northRel = -headingDeg;

  var qiblaOrb = pointOnCircle(cx, cy, 82, qiblaRel, 16, 16);
  var northBadge = pointOnCircle(cx, cy, 84, northRel, 12, 12);
  var dot1 = pointOnCircle(cx, cy, 30, qiblaRel, 4, 4);
  var dot2 = pointOnCircle(cx, cy, 48, qiblaRel, 5, 5);
  var dot3 = pointOnCircle(cx, cy, 66, qiblaRel, 6, 6);

  var sunPt = { x: '0px', y: '0px' };
  if (typeof sunAzimuthDeg === 'number' && !isNaN(sunAzimuthDeg)) {
    var sunRel = signedAngleDifference(headingDeg, sunAzimuthDeg);
    sunPt = pointOnCircle(cx, cy, 84, sunRel, 11, 11);
  }

  var turnText;
  if (isAligned) {
    turnText = 'KIBLE TAMAM';
  } else if (diff > 0) {
    turnText = 'SAĞA ' + Math.round(absDiff) + '° >';
  } else {
    turnText = '< SOLA ' + Math.round(absDiff) + '°';
  }

  return {
    diffDeg: Math.round(diff),
    absDiffDeg: Math.round(absDiff),
    isAligned: isAligned,
    turnText: turnText,
    ringColor: isAligned ? '#2EE69A' : '#E5B95C',
    orbColor: isAligned ? '#2EE69A' : '#E5B95C',
    qiblaX: qiblaOrb.x,
    qiblaY: qiblaOrb.y,
    northX: northBadge.x,
    northY: northBadge.y,
    sunX: sunPt.x,
    sunY: sunPt.y,
    dot1X: dot1.x,
    dot1Y: dot1.y,
    dot2X: dot2.x,
    dot2Y: dot2.y,
    dot3X: dot3.x,
    dot3Y: dot3.y
  };
}

export default {
  KAABA_LAT: KAABA_LAT,
  KAABA_LON: KAABA_LON,
  bearingDegrees: bearingDegrees,
  distanceKm: distanceKm,
  signedAngleDifference: signedAngleDifference,
  cardinalDirectionTr: cardinalDirectionTr,
  solarPosition: solarPosition,
  computeDialState: computeDialState
};
