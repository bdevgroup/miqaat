// Render one or more screen animations to deterministic PNG sequences.
// Usage: node build/render-anim.mjs home qibla verse radio surah   (default: all)
import puppeteer from 'puppeteer';
import { fileURLToPath } from 'url';
import { dirname, resolve } from 'path';
import { mkdirSync, existsSync, rmSync } from 'fs';
const __dirname = dirname(fileURLToPath(import.meta.url));
const proj = resolve(__dirname, '..');
const ALL = ['home', 'qibla', 'verse', 'radio', 'surah'];
const DUR = { home: 5.6, qibla: 5.0, verse: 5.2, radio: 4.6, surah: 4.6 };
const FPS = 30;
const screens = process.argv.slice(2).length ? process.argv.slice(2) : ALL;

const browser = await puppeteer.launch({ args: ['--no-sandbox', '--force-color-profile=srgb'] });
for (const name of screens) {
  const html = resolve(__dirname, `${name}-anim.html`);
  if (!existsSync(html)) { console.log(`skip ${name} (no ${name}-anim.html)`); continue; }
  const out = resolve(proj, `footage/anim-${name}`);
  if (existsSync(out)) rmSync(out, { recursive: true });
  mkdirSync(out, { recursive: true });
  const N = Math.round(FPS * (DUR[name] || 4));
  const page = await browser.newPage();
  await page.setViewport({ width: 500, height: 1083, deviceScaleFactor: 2 });
  await page.goto('file://' + html);
  await page.waitForFunction('window.READY === true');
  for (let i = 0; i < N; i++) {
    await page.evaluate((tt) => window.render(tt), i / FPS);
    await page.screenshot({ path: `${out}/f-${String(i).padStart(3, '0')}.png` });
  }
  await page.close();
  console.log(`${name}: ${N} frames -> footage/anim-${name}`);
}
await browser.close();
