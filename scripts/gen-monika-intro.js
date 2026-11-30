// Sinh texture màn chào: thay cánh máy bay Telegram (intro_tg_plane) bằng chữ M trắng của Monigram.
// Chạy: NODE_PATH=/opt/node-tools/node_modules node scripts/gen-monika-intro.js  (cần playwright + chromium + python3 PIL)
const { chromium } = require('playwright');
const path = require('path');
const { execFileSync } = require('child_process');

const RES = path.join(__dirname, '../TMessagesProj/src/main/res');
const M_PATH = 'M220,358H398Q407,358 412,366L599,648L763,370Q769,360 780,356L1073,268L969,533V986H799V607L596,871L392,607V986H221Z M756,453L1023,314L836,488L830,465Z';
const X0 = 220, Y0 = 268, MW = 853, MH = 718;
const SIZES = { mdpi: [82, 74], hdpi: [123, 111], xhdpi: [164, 148], xxhdpi: [246, 222] };

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  for (const [d, [w, h]] of Object.entries(SIZES)) {
    const s = Math.min((w * 0.9) / MW, (h * 0.9) / MH);
    const tx = (w - MW * s) / 2 - X0 * s, ty = (h - MH * s) / 2 - Y0 * s;
    await page.setViewportSize({ width: w, height: h });
    await page.setContent(`<html><body style="margin:0;background:transparent"><svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}"><path transform="translate(${tx} ${ty}) scale(${s})" fill="#fff" fill-rule="evenodd" d="${M_PATH}"/></svg></body></html>`);
    const png = `/tmp/intro_tg_plane_${d}.png`;
    await page.screenshot({ path: png, omitBackground: true, clip: { x: 0, y: 0, width: w, height: h } });
    const out = path.join(RES, `drawable-${d}`, 'intro_tg_plane.webp');
    execFileSync('python3', ['-c', `from PIL import Image; Image.open('${png}').save('${out}', 'WEBP', lossless=True)`]);
    console.log('ghi', path.relative(RES, out), w, h);
  }
  await browser.close();
})();
