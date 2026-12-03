/**
 * Pure ES5 / JerryScript-safe Qibla bearing, Kaaba distance, and <stack> compass dial math.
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

function pointOnCircle(cx, cy, radius, angleDeg, halfW, halfH) {
  var rad = toRad(angleDeg);
  var x = Math.round(cx + radius * Math.sin(rad) - halfW);
  var y = Math.round(cy - radius * Math.cos(rad) - halfH);
  return { x: x + 'px', y: y + 'px' };
}

/**
 * Computes <stack> pixel coordinates for the circular 224x224 watch compass dial.
 * angleDeg = 0 is top (12 o'clock), clockwise positive.
 */
function computeDialState(headingDeg, qiblaBearingDeg, dialSize) {
  var size = dialSize || 224;
  var cx = size / 2;
  var cy = size / 2;
  var diff = signedAngleDifference(headingDeg, qiblaBearingDeg);
  var absDiff = Math.abs(diff);
  var isAligned = (absDiff <= 8.0);

  // Relative angles on watch face (0 = top of watch)
  var qiblaRel = diff;
  var northRel = -headingDeg;

  var qiblaOrb = pointOnCircle(cx, cy, 86, qiblaRel, 16, 16);
  var northBadge = pointOnCircle(cx, cy, 88, northRel, 12, 12);
  var dot1 = pointOnCircle(cx, cy, 32, qiblaRel, 4, 4);
  var dot2 = pointOnCircle(cx, cy, 52, qiblaRel, 5, 5);
  var dot3 = pointOnCircle(cx, cy, 70, qiblaRel, 6, 6);

  var turnText;
  if (isAligned) {
    turnText = 'KIBLE TAMAM ✓';
  } else if (diff > 0) {
    turnText = 'SAĞA ' + Math.round(absDiff) + '° →';
  } else {
    turnText = '← SOLA ' + Math.round(absDiff) + '°';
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
  computeDialState: computeDialState
};
