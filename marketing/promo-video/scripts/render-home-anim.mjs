import puppeteer from 'puppeteer';
import { fileURLToPath } from 'url';
import { dirname, resolve } from 'path';
import { mkdirSync, existsSync, rmSync } from 'fs';
const __dirname = dirname(fileURLToPath(import.meta.url));
const proj = resolve(__dirname, '..');
const out = resolve(proj, 'footage/home-anim');
if (existsSync(out)) rmSync(out, { recursive: true });
mkdirSync(out, { recursive: true });

const FPS = 30, DUR = 3.0, N = Math.round(FPS * DUR);
const browser = await puppeteer.launch({ args: ['--no-sandbox', '--force-color-profile=srgb'] });
const page = await browser.newPage();
await page.setViewport({ width: 500, height: 1083, deviceScaleFactor: 2 });
await page.goto('file://' + resolve(__dirname, 'home-anim.html'));
await page.waitForFunction('window.READY === true');
for (let i = 0; i < N; i++) {
  const t = i / FPS;
  await page.evaluate((tt) => window.render(tt), t);
  await page.screenshot({ path: `${out}/f-${String(i).padStart(3, '0')}.png`, omitBackground: false });
}
await browser.close();
console.log(`rendered ${N} frames to ${out}`);
