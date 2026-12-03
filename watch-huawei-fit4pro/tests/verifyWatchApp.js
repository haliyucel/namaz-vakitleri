/**
 * Automated Node.js verification suite for Huawei Watch Fit 4 Pro (HarmonyOS Lite Wearable).
 * Validates all 6 calculation methods, Kerahat exit countdowns, Friday 30m reminder,
 * Qibla bearing/distance/dial geometry, 87 cities + GPS nearest-city lookup,
 * Guide topics, config.json/permissions/9 pages, and strict Lite Wearable HML/CSS/ES5 rules.
 */

const assert = require('assert');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const MAIN = path.join(ROOT, 'entry', 'src', 'main');
const JS_DEFAULT = path.join(MAIN, 'js', 'MainAbility');

function loadWatchModule(relPath) {
  const full = path.join(JS_DEFAULT, relPath);
  const src = fs.readFileSync(full, 'utf8')
    .replace(/export\s+default\s+/, 'module.exports = ');
  const mod = { exports: {} };
  const fn = new Function('module', 'exports', src);
  fn(mod, mod.exports);
  return mod.exports;
}

const prayerEngine = loadWatchModule('common/prayerEngine.js');
const cities = loadWatchModule('common/cities.js');
const qiblaEngine = loadWatchModule('common/qiblaEngine.js');
const guideData = loadWatchModule('common/guideData.js');
const appInfo = loadWatchModule('common/appInfo.js');

let passed = 0;
function test(name, fn) {
  fn();
  passed++;
  console.log('PASS:', name);
}

// 1. Istanbul Diyanet winter prayer times sanity & exact ordering
test('Istanbul winter Diyanet times are accurate and strictly ordered', () => {
  const day = prayerEngine.calculatePrayerDay(2026, 12, 3, 41.0082, 28.9784, 3, 'DIYANET');
  assert.strictEqual(day.items.length, 6);
  for (let i = 1; i < 6; i++) {
    assert(day.minutes[i] > day.minutes[i - 1], 'Prayer times must strictly increase');
  }
  assert(day.minutes[0] >= 380 && day.minutes[0] <= 415, 'Imsak range: ' + day.items[0].timeText);
  assert(day.minutes[1] >= 480 && day.minutes[1] <= 505, 'Gunes range: ' + day.items[1].timeText);
  assert(day.minutes[2] >= 770 && day.minutes[2] <= 795, 'Ogle range: ' + day.items[2].timeText);
  assert(day.minutes[4] >= 1050 && day.minutes[4] <= 1080, 'Aksam range: ' + day.items[4].timeText);
  assert(day.hijriText.length > 5, 'Hijri date populated');
});

// 2. All 6 calculation methods produce ordered valid times
test('All 6 calculation methods (Diyanet, MWL, Umm al-Qura, Egypt, ISNA, Karachi) work', () => {
  assert.strictEqual(prayerEngine.CALC_METHODS.length, 6);
  for (const m of prayerEngine.CALC_METHODS) {
    const day = prayerEngine.calculatePrayerDay(2026, 6, 21, 41.0082, 28.9784, 3, m.id);
    assert.strictEqual(day.methodId, m.id);
    for (let i = 1; i < 6; i++) {
      assert(day.minutes[i] > day.minutes[i - 1], m.id + ' times strictly ordered');
    }
  }
  // Umm al-Qura Isha is exactly +90 min after Maghrib
  const uq = prayerEngine.calculatePrayerDay(2026, 12, 3, 21.4225, 39.8262, 3, 'UMM_AL_QURA');
  assert(Math.abs((uq.minutes[5] - uq.minutes[4]) - 90) <= 1, 'Umm al-Qura Isha = Maghrib + 90m');
});

// 3. Kerahat windows (45 min) & Friday detection
test('Kerahat windows, rollover, and Friday (Cuma) live status work accurately', () => {
  // 2026-12-04 is a Friday!
  const fri = prayerEngine.calculatePrayerDay(2026, 12, 4, 41.0082, 28.9784, 3, 'DIYANET');
  const sat = prayerEngine.calculatePrayerDay(2026, 12, 5, 41.0082, 28.9784, 3, 'DIYANET');

  assert.strictEqual(fri.kerahat.length, 3);
  assert.strictEqual(fri.kerahat[0].endMin - fri.kerahat[0].startMin, 45);
  assert.strictEqual(fri.kerahat[1].endMin - fri.kerahat[1].startMin, 45);
  assert.strictEqual(fri.kerahat[2].endMin - fri.kerahat[2].startMin, 45);

  const sabahStartMin = fri.kerahat[0].startMin + 10;
  const fakeSabah = new Date(2026, 11, 4, Math.floor(sabahStartMin / 60), sabahStartMin % 60, 0);
  const stSabah = prayerEngine.evaluateLiveStatus(fri, sat, fakeSabah);
  assert(stSabah.activeKerahat !== null && stSabah.activeKerahat.key === 'SABAH');
  assert.strictEqual(stSabah.activeKerahat.remainingText, '35:00');
  assert.strictEqual(stSabah.isFriday, true);
  assert(stSabah.fridayOgleRemainingSec > 0);

  // 25 minutes before Friday Ogle
  const preCumaMin = fri.minutes[2] - 25;
  const fakeCuma = new Date(2026, 11, 4, Math.floor(preCumaMin / 60), preCumaMin % 60, 0);
  const stCuma = prayerEngine.evaluateLiveStatus(fri, sat, fakeCuma);
  assert.strictEqual(stCuma.nextName, 'Cuma (Öğle)');
  assert.strictEqual(stCuma.fridayOgleRemainingSec, 1500);
});

// 4. All 87 cities & GPS nearest-city finder
test('Cities dataset contains 87 valid cities and GPS nearest-city matcher works', () => {
  assert.strictEqual(cities.CITIES.length, 87);
  const names = new Set(cities.CITIES.map(c => c[0]));
  assert.strictEqual(names.size, 87);
  const nearIst = cities.findNearestCity(41.01, 28.97);
  assert.strictEqual(nearIst.name, 'İstanbul');
  assert(nearIst.distanceKm < 10);
  const nearAnk = cities.findNearestCity(39.92, 32.85);
  assert.strictEqual(nearAnk.name, 'Ankara');
  assert(nearAnk.distanceKm < 10);
});

// 5. Qibla bearing, distance, and dial geometry
test('Qibla bearing, Kaaba distance, and watch compass dial math are accurate', () => {
  // Istanbul -> Makkah: ~151.6 deg (GD), ~2400 km
  const bIst = qiblaEngine.bearingDegrees(41.0193, 28.9479);
  const dIst = qiblaEngine.distanceKm(41.0193, 28.9479);
  assert(bIst > 149 && bIst < 154, 'Istanbul Qibla bearing: ' + bIst);
  assert(dIst > 2350 && dIst < 2450, 'Istanbul Kaaba distance: ' + dIst);
  assert.strictEqual(qiblaEngine.cardinalDirectionTr(bIst), 'GD');

  const aligned = qiblaEngine.computeDialState(151.5, 151.6, 224);
  assert.strictEqual(aligned.isAligned, true);
  assert(aligned.turnText.includes('KIBLE TAMAM'));
  assert(aligned.qiblaX.endsWith('px') && aligned.qiblaY.endsWith('px'));

  const turnRight = qiblaEngine.computeDialState(100, 152, 214, 210);
  assert.strictEqual(turnRight.isAligned, false);
  assert(turnRight.turnText.includes('SAĞA'));
  assert(turnRight.sunX.endsWith('px') && turnRight.sunY.endsWith('px'));

  // Solar noon in Istanbul (~10:00 UTC) -> Sun is roughly due South (~170-190 deg)
  const solNoon = qiblaEngine.solarPosition(new Date(Date.UTC(2026, 5, 21, 10, 5, 0)), 41.0193, 28.9479);
  assert.strictEqual(solNoon.isDaylight, true);
  assert(solNoon.azimuthDeg > 165 && solNoon.azimuthDeg < 195, 'Istanbul solar noon azimuth: ' + solNoon.azimuthDeg);
});

// 6. Guide data completeness
test('Offline Turkish fiqh guide contains Abdest, Namaz, and Oruc topics', () => {
  assert(guideData.GUIDE_TOPICS.length >= 9);
  const cats = new Set(guideData.GUIDE_TOPICS.map(t => t.category));
  assert(cats.has('Abdest') && cats.has('Namaz') && cats.has('Oruç'));
  for (const t of guideData.GUIDE_TOPICS) {
    assert(t.id && t.title && Array.isArray(t.items) && t.items.length >= 2);
  }
});

// 7. config.json, permissions, strings, all 9 pages, and PNG icons integrity
test('config.json, permissions, strings, all 9 pages, and PNG icons are valid', () => {
  const cfg = JSON.parse(fs.readFileSync(path.join(MAIN, 'config.json'), 'utf8'));
  const strings = JSON.parse(fs.readFileSync(path.join(MAIN, 'resources', 'base', 'element', 'string.json'), 'utf8'));
  const strNames = new Set(strings.string.map(s => s.name));

  assert(cfg.module.deviceType.includes('liteWearable'));
  assert.strictEqual(cfg.module.js[0].window.designWidth, 408);
  assert.strictEqual(cfg.app.version.name, appInfo.VERSION_NAME);
  assert(appInfo.CREDIT_LINE.includes('Hasan Ali Yücel') && appInfo.CREDIT_LINE.includes(appInfo.VERSION_NAME));
  assert(strNames.has('MainAbility_label') && strNames.has('reason_vibrate') && strNames.has('reason_location'));

  const perms = new Set(cfg.module.reqPermissions.map(p => p.name));
  assert(perms.has('ohos.permission.VIBRATE') && perms.has('ohos.permission.LOCATION'));

  const pages = cfg.module.js[0].pages;
  assert.strictEqual(pages.length, 9);
  for (const p of pages) {
    for (const ext of ['.hml', '.css', '.js']) {
      const f = path.join(JS_DEFAULT, p + ext);
      assert(fs.existsSync(f), 'Missing page file: ' + f);
    }
  }

  for (const iconName of ['icon.png', 'icon_small.png']) {
    const iconBuf = fs.readFileSync(path.join(MAIN, 'resources', 'base', 'media', iconName));
    assert.strictEqual(iconBuf[0], 137);
    assert.strictEqual(iconBuf[1], 80);
    assert.strictEqual(iconBuf[2], 78);
    assert.strictEqual(iconBuf[3], 71);
  }
});

// 8. Static linter for Lite Wearable HML, CSS, and JerryScript ES5 safety across all 9 pages
test('All 9 pages strictly conform to HarmonyOS Lite Wearable HML/CSS/ES5 rules', () => {
  const pages = ['index', 'vakitler', 'kible', 'menu', 'tesbih', 'kaza', 'rehber', 'sehir', 'ayarlar'];
  for (const p of pages) {
    const hml = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.hml'), 'utf8');
    const css = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.css'), 'utf8');
    const js = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.js'), 'utf8');

    assert(!/<(span|button|table|svg|p)\b/i.test(hml), 'Forbidden HTML tag in ' + p + '.hml');
    assert(!/class="\{\{[^"]*\?/.test(hml), 'Ternary inside class attr forbidden: ' + p + '.hml');
    assert(!/\{\{[^}]*\?[^}]*:/.test(hml), 'Ternary inside HML mustache forbidden: ' + p + '.hml');
    assert(!/\b(gap|box-shadow|linear-gradient|grid-template)\s*:/i.test(css), 'Unsupported CSS property in ' + p + '.css');
    assert(!/\b(const|let)\s+[A-Za-z_$]/.test(js), 'Use ES5 var for JerryScript in ' + p + '.js');
    assert(!/=>/.test(js), 'Avoid arrow functions for JerryScript in ' + p + '.js');

    // Lite Wearable ace_engine_lite collapses flex containers without explicit width & height to 0px
    const ruleRe = /(\.[a-zA-Z0-9_-]+)\s*\{([^}]+)\}/g;
    let m;
    while ((m = ruleRe.exec(css)) !== null) {
      const sel = m[1];
      const body = m[2];
      if (/display\s*:\s*flex|flex-direction\s*:/.test(body)) {
        assert(/\bwidth\s*:/.test(body), 'Missing explicit width on flex container ' + p + '.css ' + sel);
        assert(/\bheight\s*:/.test(body), 'Missing explicit height on flex container ' + p + '.css ' + sel);
      }
    }
  }
});

// 9. Watch 15m / 5m / Friday 30m / Kerahat milestone detection & settings toggles
test('watchAlert triggers 15m, 5m, Friday 30m, and Kerahat alerts and respects toggles', () => {
  const alertSrc = fs.readFileSync(path.join(JS_DEFAULT, 'common', 'watchAlert.js'), 'utf8')
    .replace(/import\s+vibrator[^;]+;\s*/, 'var vibrator = { vibrate: function(){} };\n')
    .replace(/import\s+brightness[^;]+;\s*/, 'var brightness = { setKeepScreenOn: function(){} };\n')
    .replace(/export\s+default\s+/, 'module.exports = ');
  const mod = { exports: {} };
  new Function('module', 'exports', alertSrc)(mod, mod.exports);
  const watchAlert = mod.exports;

  const fired = {};
  const st15 = { nextIndex: 2, isTomorrow: false, isFriday: false, fridayOgleRemainingSec: -1, nextName: 'Öğle', nextTimeText: '13:00', remainingSec: 890, activeKerahat: null };
  // Disabled via settings -> returns null
  assert.strictEqual(watchAlert.detectAlertMilestone(st15, '2026-12-03', fired, { warn15: false }), null);
  // Enabled -> fires once
  const m15 = watchAlert.detectAlertMilestone(st15, '2026-12-03', fired, { warn15: true });
  assert(m15 && m15.kind === 'WARN15');
  fired[m15.key] = true;
  assert.strictEqual(watchAlert.detectAlertMilestone(st15, '2026-12-03', fired, { warn15: true }), null);

  const st5 = { nextIndex: 2, isTomorrow: false, isFriday: false, fridayOgleRemainingSec: -1, nextName: 'Öğle', nextTimeText: '13:00', remainingSec: 295, activeKerahat: null };
  const m5 = watchAlert.detectAlertMilestone(st5, '2026-12-03', fired, { warn5: true });
  assert(m5 && m5.kind === 'WARN5' && m5.pulses === 3);

  const stCuma = { nextIndex: 2, isTomorrow: false, isFriday: true, fridayOgleRemainingSec: 1700, fridayOgleTimeText: '13:00', nextName: 'Cuma (Öğle)', nextTimeText: '13:00', remainingSec: 1700, activeKerahat: null };
  const mCuma = watchAlert.detectAlertMilestone(stCuma, '2026-12-04', fired, { warnFriday: true });
  assert(mCuma && mCuma.kind === 'CUMA30');

  const stK = { nextIndex: 2, isTomorrow: false, isFriday: false, fridayOgleRemainingSec: -1, nextName: 'Öğle', nextTimeText: '13:00', remainingSec: 2400, activeKerahat: { key: 'OGLE', title: 'Öğle Kerahati', rangeText: '12:15 - 13:00' } };
  const mK = watchAlert.detectAlertMilestone(stK, '2026-12-03', fired, { warnKerahat: true });
  assert(mK && mK.kind === 'KERAHAT');
});

console.log('\nALL ' + passed + ' WATCH APP CHECKS PASSED!');
