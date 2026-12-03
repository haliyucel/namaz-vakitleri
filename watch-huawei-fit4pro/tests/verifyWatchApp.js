/**
 * Automated Node.js verification suite for Huawei Watch Fit 4 Pro (HarmonyOS Lite Wearable).
 * Validates Diyanet prayer math, Kerahat exit countdowns, 81 provinces data,
 * config.json schema, PNG icons, and Lite Wearable HML/CSS compatibility rules.
 */

const assert = require('assert');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const MAIN = path.join(ROOT, 'entry', 'src', 'main');
const JS_DEFAULT = path.join(MAIN, 'js', 'MainAbility');

// Load ES-module style common files safely in CommonJS Node test runner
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
const appInfo = loadWatchModule('common/appInfo.js');

let passed = 0;
function test(name, fn) {
  fn();
  passed++;
  console.log('PASS:', name);
}

// 1. Istanbul Diyanet winter prayer times sanity & exact ordering
test('Istanbul winter Diyanet times are accurate and strictly ordered', () => {
  const day = prayerEngine.calculatePrayerDay(2026, 12, 3, 41.0082, 28.9784, 3);
  assert.strictEqual(day.items.length, 6);
  for (let i = 1; i < 6; i++) {
    assert(day.minutes[i] > day.minutes[i - 1], 'Prayer times must strictly increase');
  }
  // Istanbul Dec 3: Imsak ~06:30-06:45, Gunes ~08:05-08:18, Ogle ~12:55-13:05, Aksam ~17:35-17:50
  assert(day.minutes[0] >= 380 && day.minutes[0] <= 415, 'Imsak range: ' + day.items[0].timeText);
  assert(day.minutes[1] >= 480 && day.minutes[1] <= 505, 'Gunes range: ' + day.items[1].timeText);
  assert(day.minutes[2] >= 770 && day.minutes[2] <= 795, 'Ogle range: ' + day.items[2].timeText);
  assert(day.minutes[4] >= 1050 && day.minutes[4] <= 1080, 'Aksam range: ' + day.items[4].timeText);
  assert(day.hijriText.length > 5, 'Hijri date populated');
});

// 2. Istanbul summer Diyanet times
test('Istanbul summer Diyanet times are accurate', () => {
  const day = prayerEngine.calculatePrayerDay(2026, 6, 21, 41.0082, 28.9784, 3);
  // Summer solstice Istanbul: Imsak ~03:20-03:45, Ogle ~13:05-13:18, Aksam ~20:40-20:58
  assert(day.minutes[0] >= 195 && day.minutes[0] <= 230, 'Summer Imsak: ' + day.items[0].timeText);
  assert(day.minutes[2] >= 780 && day.minutes[2] <= 805, 'Summer Ogle: ' + day.items[2].timeText);
  assert(day.minutes[4] >= 1235 && day.minutes[4] <= 1265, 'Summer Aksam: ' + day.items[4].timeText);
});

// 3. Kerahat windows (45 min standard) & live countdown evaluation
test('Kerahat windows and live countdown work for Sabah, Ogle, and Aksam', () => {
  const today = prayerEngine.calculatePrayerDay(2026, 12, 3, 41.0082, 28.9784, 3);
  const tomorrow = prayerEngine.calculatePrayerDay(2026, 12, 4, 41.0082, 28.9784, 3);

  assert.strictEqual(today.kerahat.length, 3);
  assert.strictEqual(today.kerahat[0].endMin - today.kerahat[0].startMin, 45);
  assert.strictEqual(today.kerahat[1].endMin - today.kerahat[1].startMin, 45);
  assert.strictEqual(today.kerahat[2].endMin - today.kerahat[2].startMin, 45);

  // Inside Sabah Kerahat (+10 minutes after Gunes -> 35:00 left)
  const sabahStartMin = today.kerahat[0].startMin + 10;
  const fakeSabah = new Date(2026, 11, 3, Math.floor(sabahStartMin / 60), sabahStartMin % 60, 0);
  const stSabah = prayerEngine.evaluateLiveStatus(today, tomorrow, fakeSabah);
  assert(stSabah.activeKerahat !== null, 'Sabah Kerahat must be active');
  assert.strictEqual(stSabah.activeKerahat.key, 'SABAH');
  assert.strictEqual(stSabah.activeKerahat.remainingText, '35:00');

  // After Yatsi -> rolls over to tomorrow's Imsak cleanly
  const lateNight = new Date(2026, 11, 3, 23, 30, 0);
  const stLate = prayerEngine.evaluateLiveStatus(today, tomorrow, lateNight);
  assert.strictEqual(stLate.isTomorrow, true);
  assert.strictEqual(stLate.nextName, 'İmsak');
  assert.strictEqual(stLate.activeKerahat, null);
  assert(stLate.remainingSec > 0);
});

// 4. All 81 Turkish provinces + 6 world cities exist with valid lat/lon
test('Cities dataset contains all 81 Turkish provinces + 6 world cities with valid coords', () => {
  assert.strictEqual(cities.CITIES.length, 87);
  const names = new Set(cities.CITIES.map(c => c[0]));
  assert.strictEqual(names.size, 87, 'No duplicate city names');
  for (const required of ['İstanbul', 'Ankara', 'İzmir', 'Erzurum', 'Trabzon', 'Mekke', 'Medine', 'Berlin']) {
    assert(names.has(required), 'Missing city: ' + required);
  }
  for (const c of cities.CITIES) {
    assert(c[1] >= -90 && c[1] <= 90, 'Valid lat for ' + c[0]);
    assert(c[2] >= -180 && c[2] <= 180, 'Valid lon for ' + c[0]);
  }
});

// 5. config.json, string.json, registered pages, and PNG icons integrity
test('config.json, strings, all 4 pages, and PNG icons are valid for Lite Wearable', () => {
  const cfg = JSON.parse(fs.readFileSync(path.join(MAIN, 'config.json'), 'utf8'));
  const strings = JSON.parse(fs.readFileSync(path.join(MAIN, 'resources', 'base', 'element', 'string.json'), 'utf8'));
  const strNames = new Set(strings.string.map(s => s.name));

  assert(cfg.module.deviceType.includes('liteWearable'), 'Must target liteWearable');
  assert.strictEqual(cfg.module.js[0].window.designWidth, 408, 'Watch Fit 4 Pro designWidth=408');
  assert.strictEqual(cfg.app.version.name, appInfo.VERSION_NAME, 'config.json version must match appInfo.VERSION_NAME');
  assert(appInfo.CREDIT_LINE.includes('Hasan Ali Yücel') && appInfo.CREDIT_LINE.includes(appInfo.VERSION_NAME));
  assert(strNames.has('MainAbility_label') && strNames.has('MainAbility_desc') && strNames.has('reason_vibrate'));

  const pages = cfg.module.js[0].pages;
  assert.strictEqual(pages.length, 4);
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

// 6. Static linter for Lite Wearable HML & CSS compatibility (no forbidden tags/CSS/ternary classes)
test('All HML and CSS files strictly conform to HarmonyOS Lite Wearable rules', () => {
  const pages = ['index', 'vakitler', 'tesbih', 'sehir'];
  for (const p of pages) {
    const hml = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.hml'), 'utf8');
    const css = fs.readFileSync(path.join(JS_DEFAULT, 'pages', p, p + '.css'), 'utf8');

    assert(!/<(span|button|table|svg|p)\b/i.test(hml), 'Forbidden HTML tag in ' + p + '.hml');
    assert(!/class="\{\{[^"]*\?/.test(hml), 'Ternary inside class attr forbidden in Lite Wearable: ' + p + '.hml');
    assert(!/\{\{[^}]*\?[^}]*:/.test(hml), 'Avoid ternary inside HML mustache for JerryScript safety: ' + p + '.hml');
    assert(!/\b(gap|box-shadow|linear-gradient|grid-template)\s*:/i.test(css), 'Unsupported CSS property in ' + p + '.css');
  }
});

// 7. Watch 15m / 5m / Kerahat milestone alert detection & deduplication
test('watchAlert triggers 15m, 5m, and Kerahat alerts once per milestone', () => {
  const alertSrc = fs.readFileSync(path.join(JS_DEFAULT, 'common', 'watchAlert.js'), 'utf8')
    .replace(/import\s+vibrator[^;]+;\s*/, 'var vibrator = { vibrate: function(){} };\n')
    .replace(/import\s+brightness[^;]+;\s*/, 'var brightness = { setKeepScreenOn: function(){} };\n')
    .replace(/export\s+default\s+/, 'module.exports = ');
  const mod = { exports: {} };
  new Function('module', 'exports', alertSrc)(mod, mod.exports);
  const watchAlert = mod.exports;

  const fired = {};
  const st15 = { nextIndex: 2, isTomorrow: false, nextName: 'Öğle', nextTimeText: '13:00', remainingSec: 890, activeKerahat: null };
  const m15 = watchAlert.detectAlertMilestone(st15, '2026-12-03', fired);
  assert(m15 && m15.kind === 'WARN15' && m15.pulses === 2, '15m alert fires');
  fired[m15.key] = true;
  assert.strictEqual(watchAlert.detectAlertMilestone(st15, '2026-12-03', fired), null, '15m alert deduplicated');

  const st5 = { nextIndex: 2, isTomorrow: false, nextName: 'Öğle', nextTimeText: '13:00', remainingSec: 295, activeKerahat: null };
  const m5 = watchAlert.detectAlertMilestone(st5, '2026-12-03', fired);
  assert(m5 && m5.kind === 'WARN5' && m5.pulses === 3, '5m alert fires with 3 pulses');
  fired[m5.key] = true;
  assert.strictEqual(watchAlert.detectAlertMilestone(st5, '2026-12-03', fired), null, '5m alert deduplicated');

  const stK = { nextIndex: 2, isTomorrow: false, nextName: 'Öğle', nextTimeText: '13:00', remainingSec: 2400, activeKerahat: { key: 'OGLE', title: 'Öğle Kerahati', rangeText: '12:15 - 13:00' } };
  const mK = watchAlert.detectAlertMilestone(stK, '2026-12-03', fired);
  assert(mK && mK.kind === 'KERAHAT', 'Kerahat alert fires');
});

console.log('\nALL ' + passed + ' WATCH APP CHECKS PASSED!');
