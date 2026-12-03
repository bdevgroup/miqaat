#!/usr/bin/env node
/**
 * Generate the Miqāt **desktop app + tray** icon set.
 *
 * Source art lives in `scripts/icon-src/`:
 *   - app-icon.svg       — colored dock/app mark (dark squircle + gold sunrise)
 *   - sunrise-glyph.svg  — standalone monochrome glyph ({{COLOR}} token)
 *
 * Output (placed in `electron/resources/`):
 *   - icon.ico             — 256×256 single-size ICO (Windows app icon)
 *   - icon.png             — 512×512 PNG (macOS / Linux app icon)
 *   - tray-32.png          — 32×32 gold glyph (Windows / Linux tray)
 *   - trayTemplate.png     — 16×16 black glyph (macOS menu-bar TEMPLATE icon)
 *   - trayTemplate@2x.png  — 32×32 black glyph (macOS menu-bar @2x)
 *
 * IMPORTANT: the app/tray mark is deliberately SEPARATE from the kinetic
 * "sundial" brand in `client/public/favicon.svg` (which the animated favicon,
 * the NextPrayerBanner and LogoMark all share). This script does NOT touch
 * favicon.svg, and the sunrise mark reads far better than the sundial at
 * menu-bar size. Re-run after editing anything in `scripts/icon-src/`:
 *
 *   npm run generate:icons
 */
import { readFile, writeFile, mkdir } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';
import pngToIco from 'png-to-ico';

const __dirname = dirname(fileURLToPath(import.meta.url));
const ROOT = join(__dirname, '..');
const SRC_DIR = join(__dirname, 'icon-src');
const OUT_DIR = join(ROOT, 'electron', 'resources');

const GOLD = '#dfae56';
const BLACK = '#000000';

/** Render an SVG buffer to a square PNG of the given pixel size. */
async function svgToPng(svg, size, outPath) {
  await sharp(Buffer.from(svg), { density: 384 })
    .resize(size, size, { fit: 'contain', background: { r: 0, g: 0, b: 0, alpha: 0 } })
    .png()
    .toFile(outPath);
}

async function main() {
  await mkdir(OUT_DIR, { recursive: true });

  const appIcon = await readFile(join(SRC_DIR, 'app-icon.svg'), 'utf8');
  const glyphTpl = await readFile(join(SRC_DIR, 'sunrise-glyph.svg'), 'utf8');
  const goldGlyph = glyphTpl.replaceAll('{{COLOR}}', GOLD);
  const blackGlyph = glyphTpl.replaceAll('{{COLOR}}', BLACK);

  // 512×512 colored app icon (macOS / Linux)
  await svgToPng(appIcon, 512, join(OUT_DIR, 'icon.png'));
  console.log('✓ icon.png  (512×512)');

  // 256×256 PNG → single-size .ico (Windows)
  const png256 = await sharp(Buffer.from(appIcon), { density: 384 })
    .resize(256, 256, { fit: 'contain', background: { r: 0, g: 0, b: 0, alpha: 0 } })
    .png()
    .toBuffer();
  await writeFile(join(OUT_DIR, 'icon.ico'), await pngToIco(png256));
  console.log('✓ icon.ico  (256×256)');

  // Gold glyph for the Windows / Linux tray (exactly 32×32 — no runtime resize)
  await svgToPng(goldGlyph, 32, join(OUT_DIR, 'tray-32.png'));
  console.log('✓ tray-32.png  (32×32, gold glyph)');

  // Monochrome TEMPLATE glyphs for the macOS menu bar (@1x + @2x).
  // Black + alpha only — macOS inverts these for light/dark bars at runtime.
  await svgToPng(blackGlyph, 16, join(OUT_DIR, 'trayTemplate.png'));
  console.log('✓ trayTemplate.png  (16×16, template)');
  await svgToPng(blackGlyph, 32, join(OUT_DIR, 'trayTemplate@2x.png'));
  console.log('✓ trayTemplate@2x.png  (32×32, template)');

  console.log(`\nAll app/tray icons written to ${OUT_DIR}`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
