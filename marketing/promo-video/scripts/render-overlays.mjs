import puppeteer from 'puppeteer';
import { fileURLToPath } from 'url';
import { dirname, resolve } from 'path';
const __dirname = dirname(fileURLToPath(import.meta.url));
const out = resolve(__dirname,'..','footage');
const browser = await puppeteer.launch({ headless:'new', args:['--no-sandbox'] });
const page = await browser.newPage();
await page.setViewport({ width:1080, height:1920, deviceScaleFactor:1 });
// frame
await page.goto('file://'+resolve(__dirname,'iphone-frame.html'),{waitUntil:'networkidle0'});
await new Promise(r=>setTimeout(r,150));
await page.screenshot({ path: resolve(out,'iphone-frame.png'), omitBackground:true });
console.log('frame');
// captions
for (const c of ['home','qibla','verse','radio','daily']) {
  await page.goto('file://'+resolve(__dirname,'caption.html')+'?c='+c,{waitUntil:'networkidle0'});
  await new Promise(r=>setTimeout(r,150));
  await page.screenshot({ path: resolve(out,`cap-${c}.png`), omitBackground:true });
  console.log('cap',c);
}
await browser.close();
