/**
 * Automated Node.js verification suite for Huawei Watch Fit 4 Pro & Watch GT 5 (HarmonyOS Lite Wearable).
 * Validates all 6 calculation methods, Kerahat exit countdowns, Friday 30m reminder,
 * 87 cities + GPS nearest-city lookup, Guide topics, config.json/permissions/8 pages,
 * dual-screen (408x480 rect & 466x466 round) responsive CSS rules, and strict Lite Wearable HML/CSS/ES5 rules.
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
  const uq = prayerEngine.calculatePrayerDay(2026, 12, 3, 21.4225, 39.8262, 3, 'UMM_AL_QURA');
  assert(Math.abs((uq.minutes[5] - uq.minutes[4]) - 90) <= 1, 'Umm al-Qura Isha = Maghrib + 90m');
});

// 3. Kerahat windows (45 min) & Friday detection
test('Kerahat windows, rollover, and Friday (Cuma) live status work accurately', () => {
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

// 5. Guide data completeness (Abdest, Namaz, Oruc, Dualar, Kandiller)
test('Offline Turkish guide contains Abdest, Namaz, Oruc, Dualar, and Kandiller topics', () => {
  assert(guideData.GUIDE_TOPICS.length >= 14);
  const cats = new Set(guideData.GUIDE_TOPICS.map(t => t.category));
  assert(cats.has('Abdest') && cats.has('Namaz') && cats.has('Oruç') && cats.has('Dualar') && cats.has('Kandiller'));
  for (const t of guideData.GUIDE_TOPICS) {
    assert(t.id && t.title && Array.isArray(t.items) && t.items.length >= 2);
  }
});

// 6. config.json, permissions, strings, all 8 live pages, and PNG icons integrity
test('config.json, permissions, strings, all 8 pages (no kible), and PNG icons are valid', () => {
  const cfg = JSON.parse(fs.readFileSync(path.join(MAIN, 'config.json'), 'utf8'));
  const strings = JSON.parse(fs.readFileSync(path.join(MAIN, 'resources', 'base', 'element', 'string.json'), 'utf8'));
  const strNames = new Set(strings.string.map(s => s.name));

  assert(cfg.module.deviceType.includes('liteWearable'));
  assert.strictEqual(cfg.app.version.name, appInfo.VERSION_NAME);
  assert(appInfo.CREDIT_LINE.includes('Hasan Ali Yücel') && appInfo.CREDIT_LINE.includes(appInfo.VERSION_NAME));
  assert(strNames.has('MainAbility_label') && strNames.has('reason_vibrate') && strNames.has('reason_location'));

  const perms = new Set(cfg.module.reqPermissions.map(p => p.name));
  assert(perms.has('ohos.permission.VIBRATE') && perms.has('ohos.permission.LOCATION'));

  const pages = cfg.module.js[0].pages;
  assert.strictEqual(pages.length, 8);
  assert(!pages.some(p => p.includes('kible')), 'kible page must be removed');
  assert(!fs.existsSync(path.join(JS_DEFAULT, 'pages', 'kible')), 'kible directory must be deleted');
  assert(!fs.existsSync(path.join(JS_DEFAULT, 'common', 'qiblaEngine.js')), 'qiblaEngine.js must be deleted');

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

// 7. Static linter for Lite Wearable HML, CSS, ES5, and dual-screen (Fit 4 Pro + GT 5 round) rules
test('All 8 pages strictly conform to Lite Wearable and dual-watch (Fit 4 Pro + GT 5) rules', () => {
  const pages = ['index', 'vakitler', 'tesbih', 'menu', 'kaza', 'rehber', 'sehir', 'ayarlar'];
  for (const p of pages) {
    const hml = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.hml'), 'utf8');
    const css = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.css'), 'utf8');
    const js = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.js'), 'utf8');

    assert(!/<(span|button|table|svg|p)\b/i.test(hml), 'Forbidden HTML tag in ' + p + '.hml');
    assert(!/class="\{\{[^"]*\?/.test(hml), 'Ternary inside class attr forbidden: ' + p + '.hml');
    assert(!/\{\{[^}]*\?[^}]*:/.test(hml), 'Ternary inside HML mustache forbidden: ' + p + '.hml');
    assert(!/goKible|pages\/kible/i.test(hml + js), 'Dangling kible route reference in ' + p);
    assert(!/\b(gap|box-shadow|linear-gradient|grid-template)\s*:/i.test(css), 'Unsupported CSS property in ' + p + '.css');
    assert(!/\b(const|let)\s+[A-Za-z_$]/.test(js), 'Use ES5 var for JerryScript in ' + p + '.js');
    assert(!/=>/.test(js), 'Avoid arrow functions for JerryScript in ' + p + '.js');

    // Dual-screen (408x480 & 466x466 round): .root must fill 100%x100% and .nav-bar must fit round bezel (<= 304px)
    const rootMatch = css.match(/\.root\s*\{([^}]+)\}/);
    assert(rootMatch && /width\s*:\s*100%/.test(rootMatch[1]) && /height\s*:\s*100%/.test(rootMatch[1]),
      '.root must be 100%x100% for dual-watch centering in ' + p + '.css');
    const navMatch = css.match(/\.nav-bar\s*\{([^}]+)\}/);
    assert(navMatch, 'Missing .nav-bar in ' + p + '.css');
    const navW = parseInt((navMatch[1].match(/width\s*:\s*(\d+)px/) || [])[1], 10);
    assert(navW > 0 && navW <= 304, '.nav-bar width must be <= 304px for Watch GT 5 round bezel in ' + p + '.css (got ' + navW + ')');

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

// 8. Watch 15m / 5m / Friday 30m / Kerahat milestone detection & settings toggles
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
  assert.strictEqual(watchAlert.detectAlertMilestone(st15, '2026-12-03', fired, { warn15: false }), null);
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

// 9. v1.4.0 upgrades: Sabah timing, 4-stage urgency (floor), Fasting countdown, polar & post-midnight Yatsi safety
test('Sabah timing, 4-stage urgency colors, Fasting countdown, polar safety & post-midnight Yatsi work', () => {
  // Kastamonu Dec 14, 2026 (non-Ramadan): DIYANET Sabah = Gunes - 60 dk
  const kast = prayerEngine.calculatePrayerDay(2026, 12, 14, 41.3765, 33.7770, 3, 'DIYANET');
  assert.strictEqual(kast.isRamadan, false);
  const sabahDiyanet = prayerEngine.resolveSabahAdhanMin(kast, { sabahMode: 'DIYANET' });
  assert.strictEqual(sabahDiyanet, kast.minutes[1] - 60);
  const sabahPlus30 = prayerEngine.resolveSabahAdhanMin(kast, { sabahMode: 'IMSAK_PLUS', sabahDelayMin: 30 });
  assert.strictEqual(sabahPlus30, kast.minutes[0] + 30);

  // Ramadan day (Feb 15, 2027 -> Ramadan 1448): DIYANET Sabah snaps to exact Imsak
  const ram = prayerEngine.calculatePrayerDay(2027, 2, 15, 41.3765, 33.7770, 3, 'DIYANET');
  assert.strictEqual(ram.isRamadan, true);
  assert.strictEqual(prayerEngine.resolveSabahAdhanMin(ram, { sabahMode: 'DIYANET' }), ram.minutes[0]);

  // 4-stage urgency colors & floor minute parity (31:29 -> 31 min Green, 20:45 -> 20 min Gold, 10:10 -> Orange, 4:50 -> Red)
  const u31 = prayerEngine.urgencyStage(31 * 60 + 29);
  assert.strictEqual(u31.displayMin, 31);
  assert.strictEqual(u31.borderColor, '#22C55E');
  const u20 = prayerEngine.urgencyStage(20 * 60 + 45);
  assert.strictEqual(u20.displayMin, 20);
  assert.strictEqual(u20.borderColor, '#E5B95C');
  const u10 = prayerEngine.urgencyStage(10 * 60 + 10);
  assert.strictEqual(u10.borderColor, '#F97316');
  const u4 = prayerEngine.urgencyStage(4 * 60 + 50);
  assert.strictEqual(u4.borderColor, '#EF4444');

  // Fasting countdown (midday -> Iftara, night -> Sahura)
  const kastNext = prayerEngine.calculatePrayerDay(2026, 12, 15, 41.3765, 33.7770, 3, 'DIYANET');
  const fNoon = prayerEngine.computeFastingStatus(kast, kastNext, new Date(2026, 11, 14, 12, 0, 0));
  assert.strictEqual(fNoon.isIftar, true);
  assert.strictEqual(fNoon.label, 'İftara');
  const fNight = prayerEngine.computeFastingStatus(kast, kastNext, new Date(2026, 11, 14, 21, 0, 0));
  assert.strictEqual(fNight.isIftar, false);
  assert.strictEqual(fNight.label, 'Sahura');

  // Post-midnight Yatsi in Paris summer stays strictly > Aksam
  const parisSummer = prayerEngine.calculatePrayerDay(2026, 6, 21, 48.8566, 2.3522, 2, 'MWL');
  assert(parisSummer.minutes[5] > parisSummer.minutes[4], 'Post-midnight Yatsi must be > Aksam');

  // Polar latitude (Tromso 69.65 N) summer & winter never produce 0/NaN
  const tromsoSummer = prayerEngine.calculatePrayerDay(2026, 6, 21, 69.6492, 18.9553, 2, 'MWL');
  const tromsoWinter = prayerEngine.calculatePrayerDay(2026, 12, 21, 69.6492, 18.9553, 1, 'MWL');
  assert(tromsoSummer.minutes[1] > 0 && tromsoSummer.minutes[4] > tromsoSummer.minutes[1]);
  assert(tromsoWinter.minutes[1] > 0 && tromsoWinter.minutes[4] > tromsoWinter.minutes[1]);
});

console.log('\nALL ' + passed + ' WATCH APP CHECKS PASSED!');
