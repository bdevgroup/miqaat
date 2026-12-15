import puppeteer from 'puppeteer';
import { fileURLToPath } from 'url';
import { dirname, resolve } from 'path';
import { readdirSync, writeFileSync } from 'fs';
const __dirname = dirname(fileURLToPath(import.meta.url));
const dir = resolve(__dirname, '..', 'out', 'carousel');
const imgs = readdirSync(dir).filter(f => /^slide-\d+\.png$/.test(f)).sort();
const html = `<!doctype html><html><head><style>
  @page{size:1080px 1350px;margin:0}
  *{margin:0;padding:0}
  img{width:1080px;height:1350px;display:block;page-break-after:always}
  img:last-child{page-break-after:auto}
</style></head><body>${imgs.map(f=>`<img src="${f}">`).join('')}</body></html>`;
const htmlPath = resolve(dir,'_print.html');
writeFileSync(htmlPath, html);
const browser = await puppeteer.launch({ headless: 'new', args:['--no-sandbox','--allow-file-access-from-files'] });
const page = await browser.newPage();
await page.goto('file://'+htmlPath, { waitUntil: 'networkidle0' });
await new Promise(r=>setTimeout(r,500));
await page.pdf({ path: resolve(dir,'carousel.pdf'), width:'1080px', height:'1350px', printBackground:true });
await browser.close();
console.log('wrote carousel.pdf', imgs.length, 'pages');
