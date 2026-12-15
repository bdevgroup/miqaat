import puppeteer from 'puppeteer';
import { fileURLToPath } from 'url';
import { dirname, resolve } from 'path';
import { mkdirSync } from 'fs';

const __dirname = dirname(fileURLToPath(import.meta.url));
const html = 'file://' + resolve(__dirname, 'carousel.html');
const outDir = resolve(__dirname, '..', 'out', 'carousel');
mkdirSync(outDir, { recursive: true });

const browser = await puppeteer.launch({ headless: 'new', args: ['--no-sandbox', '--force-color-profile=srgb'] });
const page = await browser.newPage();
await page.setViewport({ width: 1080, height: 1350, deviceScaleFactor: 1 });
for (let i = 1; i <= 8; i++) {
  await page.goto(`${html}?slide=${i}`, { waitUntil: 'networkidle0' });
  await new Promise(r => setTimeout(r, 400));
  const file = resolve(outDir, `slide-${String(i).padStart(2, '0')}.png`);
  await page.screenshot({ path: file });
  console.log('wrote', file);
}
await browser.close();
