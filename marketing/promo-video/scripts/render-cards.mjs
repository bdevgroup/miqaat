import puppeteer from 'puppeteer';
import { fileURLToPath } from 'url';
import { dirname, resolve } from 'path';

const __dirname = dirname(fileURLToPath(import.meta.url));
const cardHtml = 'file://' + resolve(__dirname, 'card.html');
const outDir = resolve(__dirname, '..', 'footage');

const cards = ['open', 'jumuah', 'end', 'end-store'];

const browser = await puppeteer.launch({ headless: 'new', args: ['--no-sandbox', '--force-color-profile=srgb'] });
const page = await browser.newPage();
await page.setViewport({ width: 1080, height: 1920, deviceScaleFactor: 1 });
for (const c of cards) {
  await page.goto(`${cardHtml}?card=${c}`, { waitUntil: 'networkidle0' });
  await new Promise(r => setTimeout(r, 300));
  const file = resolve(outDir, `card-${c}.png`);
  await page.screenshot({ path: file });
  console.log('wrote', file);
}
await browser.close();
