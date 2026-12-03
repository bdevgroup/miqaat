#!/usr/bin/env node
/**
 * Generate the Miqāt **mobile app** (Expo / React Native) icon set.
 *
 * Reuses the same sunrise brand art as the desktop/tray icons:
 *   scripts/icon-src/app-icon.svg       — dark squircle + gold sunrise
 *   scripts/icon-src/sunrise-glyph.svg  — standalone monochrome glyph ({{COLOR}})
 *
 * Output (placed in `mobile/assets/`, wired in `mobile/app.json`):
 *   - icon.png                    1024x1024 full-square app icon (iOS + Android
 *                                 legacy). No transparency, full-bleed to the
 *                                 edges so each OS applies its own corner mask.
 *   - adaptive-icon.png           1024x1024 gold glyph on transparent, sized to
 *                                 sit inside the Android adaptive-icon safe zone.
 *   - adaptive-icon-monochrome.png 1024x1024 black glyph on transparent, for the
 *                                 Android 13+ themed (monochrome) icon.
 *   - splash-icon.png             1024x1024 gold glyph on transparent, centred,
 *                                 shown on the dark splash background.
 *
 * IMPORTANT: like the desktop script, this uses the sunrise app/tray mark and
 * does NOT touch the kinetic "sundial" favicon at client/public/favicon.svg.
 *
 * Run from the repo root (resolves `sharp` from the root node_modules):
 *   npm run generate:mobile-icons
 */
import { readFile, mkdir } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';

const __dirname = dirname(fileURLToPath(import.meta.url));
const ROOT = join(__dirname, '..');
const SRC_DIR = join(__dirname, 'icon-src');
const OUT_DIR = join(ROOT, 'mobile', 'assets');

const GOLD = '#dfae56';
const BLACK = '#000000';
const DARK = '#0e0c0a'; // squircle / splash / adaptive background

const SIZE = 1024;

/**
 * Render an SVG to a transparent square PNG buffer at the given pixel size.
 * `inner` (0..1) scales the glyph within the canvas, leaving transparent
 * padding around it (used to keep the Android adaptive glyph in the safe zone).
 */
async function glyphPng(svg, inner) {
  const glyphPx = Math.round(SIZE * inner);
  const rendered = await sharp(Buffer.from(svg), { density: 384 })
    .resize(glyphPx, glyphPx, { fit: 'contain', background: { r: 0, g: 0, b: 0, alpha: 0 } })
    .png()
    .toBuffer();
  const pad = Math.round((SIZE - glyphPx) / 2);
  return sharp({
    create: { width: SIZE, height: SIZE, channels: 4, background: { r: 0, g: 0, b: 0, alpha: 0 } },
  })
    .composite([{ input: rendered, top: pad, left: pad }])
    .png()
    .toBuffer();
}

async function main() {
  await mkdir(OUT_DIR, { recursive: true });

  const appIcon = await readFile(join(SRC_DIR, 'app-icon.svg'), 'utf8');
  const glyphTpl = await readFile(join(SRC_DIR, 'sunrise-glyph.svg'), 'utf8');
  const goldGlyph = glyphTpl.replaceAll('{{COLOR}}', GOLD);
  const blackGlyph = glyphTpl.replaceAll('{{COLOR}}', BLACK);

  // Full-square app icon: reuse the squircle art but drop the rounded clip so
  // the dark field reaches every edge (no alpha corners — iOS requires opaque
  // square icons and masks the corners itself; Android legacy does likewise).
  const squareIcon = appIcon.replace(/rx="115" ry="115"/g, 'rx="0" ry="0"');
  await sharp(Buffer.from(squareIcon), { density: 384 })
    .resize(SIZE, SIZE, { fit: 'contain', background: DARK })
    .flatten({ background: DARK })
    .png()
    .toFile(join(OUT_DIR, 'icon.png'));
  console.log('✓ icon.png                     (1024x1024, full square)');

  // Android adaptive foreground: gold glyph on transparent, ~60% so it stays
  // inside the 66% safe zone once the launcher applies its mask.
  await sharp(await glyphPng(goldGlyph, 0.6)).toFile(join(OUT_DIR, 'adaptive-icon.png'));
  console.log('✓ adaptive-icon.png            (1024x1024, gold glyph, safe zone)');

  // Android 13+ themed (monochrome) icon: black glyph on transparent.
  await sharp(await glyphPng(blackGlyph, 0.6)).toFile(join(OUT_DIR, 'adaptive-icon-monochrome.png'));
  console.log('✓ adaptive-icon-monochrome.png (1024x1024, monochrome glyph)');

  // Splash: gold glyph on transparent, centred on the dark splash background.
  await sharp(await glyphPng(goldGlyph, 0.42)).toFile(join(OUT_DIR, 'splash-icon.png'));
  console.log('✓ splash-icon.png              (1024x1024, gold glyph)');

  console.log(`\nAll mobile icons written to ${OUT_DIR}`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
