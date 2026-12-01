// Sinh icon launcher Monigram từ logo (chữ M trắng trên gradient Ocean->Emerald).
// Chạy: node scripts/gen-monika-icons.js   (cần playwright + chromium)
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const RES = path.join(__dirname, '../TMessagesProj/src/main/res');
const M_PATH = 'M220,358H398Q407,358 412,366L599,648L763,370Q769,360 780,356L1073,268L969,533V986H799V607L596,871L392,607V986H221Z M756,453L1023,314L836,488L830,465Z';
// bbox của chữ M: x 220..1073, y 268..986 (tâm 646.5, 627)
const CX = 646.5, CY = 627, MW = 853;
const GRAD = '<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0758C8"/><stop offset="0.52" stop-color="#079CB3"/><stop offset="1" stop-color="#12BA7A"/></linearGradient></defs>';

function svg(size, kind) {
  // kind: fg = nền trong suốt, M thu nhỏ vào vùng an toàn; square/round = icon legacy có nền
  const frac = kind === 'fg' ? 0.46 : (kind === 'round' ? 0.52 : 0.62);
  const s = (size * frac) / MW;
  const tx = size / 2 - CX * s, ty = size / 2 - CY * s;
  const m = `<path transform="translate(${tx} ${ty}) scale(${s})" fill="#FFFFFF" fill-rule="evenodd" d="${M_PATH}"/>`;
  let bg = '';
  if (kind === 'square') bg = `<rect width="${size}" height="${size}" rx="${size * 0.23}" fill="url(#g)"/>`;
  if (kind === 'round') bg = `<circle cx="${size / 2}" cy="${size / 2}" r="${size / 2}" fill="url(#g)"/>`;
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">${GRAD}${bg}${m}</svg>`;
}

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  const dens = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 };
  for (const [d, f] of Object.entries(dens)) {
    const jobs = [
      ['ic_launcher', 48 * f, 'square'],
      ['ic_launcher_round', 48 * f, 'round'],
      ['icon_foreground', 108 * f, 'fg'],
      ['icon_foreground_round', 108 * f, 'fg'],
      ['icon_foreground_sa', 108 * f, 'fg'],
    ];
    for (const [name, size, kind] of jobs) {
      await page.setViewportSize({ width: size, height: size });
      await page.setContent(`<html><body style="margin:0;background:transparent">${svg(size, kind)}</body></html>`);
      const out = path.join(RES, `mipmap-${d}`, `${name}.png`);
      await page.screenshot({ path: out, omitBackground: true, clip: { x: 0, y: 0, width: size, height: size } });
      console.log('ghi', path.relative(RES, out), size);
    }
  }
  await browser.close();
})();
