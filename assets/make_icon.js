/* Fuji Remote's icon: a lens's aperture on the page's wine: six white blades, one in sage, over a see-through disc.
 *
 *     node assets/make_icon.js [<file.png>]      writes the app's icons, or one 512 px picture of it (needs Playwright and its Chromium)
 *
 * Its units are 512 across what launchers show, about the middle 72 dp of the adaptive icon's 108. It is round, so it stands exactly in the
 * middle. The drawing is Budgetwise's way: white that fades to a tint of the ground, one part in the accent,
 * see-through parts behind and a soft shade.
 */
'use strict';
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, '..'), RES = path.join(ROOT, 'app/src/main/res');
const PARTS = [ // back to front; turn: degrees and what it turns about
  { fill: 'clear', much: 0.22, d: 'M256 42A214 214 0 1 1 256 470A214 214 0 1 1 256 42Z' },
  { fill: 'white', size: 0.93, d: 'M419.5 347.6L421.2 347.7L422.0 347.6L423.2 347.3L423.9 346.9L424.9 346.2L425.8 345.3L426.3 344.7L429.5 338.1L432.2 332.3L434.6 326.5L437.8 317.8L439.7 311.8L441.5 305.6L443.0 299.5L444.3 293.4L445.9 284.2L446.7 278.0L447.4 271.6L447.8 265.4L448.0 259.1L448.0 252.8L447.8 246.5L447.4 240.3L446.7 234.0L445.9 227.8L444.9 221.6L443.0 212.5L441.4 206.3L438.8 197.2L435.7 188.4L433.1 181.9L432.7 181.1L432.0 180.1L430.8 179.0L429.3 178.3L427.6 178.0L426.0 178.1L424.8 178.5L423.3 179.3L422.4 180.1L303.8 314.4L303.1 315.4L302.7 316.1L302.4 317.3L302.3 318.2L302.3 319.0L302.5 320.2L302.9 321.4L303.6 322.5L304.1 323.1L305.1 323.9L306.2 324.5L307.0 324.8Z' },
  { fill: 'accent', size: 0.93, d: 'M280.4 65.6L278.7 65.6L277.1 66.0L275.7 66.8L274.8 67.7L273.8 69.1L273.3 70.7L273.2 72.3L273.5 73.9L330.6 244.1L331.2 245.2L332.0 246.2L332.6 246.8L333.7 247.4L334.9 247.9L336.1 248.1L337.3 248.1L338.6 247.8L340.1 247.0L341.3 245.9L417.1 160.2L418.0 158.8L418.6 157.3L418.7 155.6L418.4 154.0L417.7 152.5L415.6 149.3L412.0 144.1L408.3 139.1L404.5 134.2L400.4 129.4L393.9 122.4L389.5 118.0L385.0 113.8L377.8 107.5L372.9 103.7L367.9 100.0L360.0 94.6L352.0 89.7L346.5 86.6L341.0 83.8L332.3 79.8L326.5 77.4L320.7 75.2L311.7 72.3L305.6 70.5L299.6 69.0L290.3 67.1Z' },
  { fill: 'white', size: 0.93, d: 'M103.3 139.7L102.4 141.1L102.0 142.7L102.0 144.4L102.5 146.0L103.3 147.4L104.1 148.3L105.5 149.3L107.1 149.8L283.0 185.5L284.3 185.5L285.5 185.3L286.7 184.9L287.8 184.2L288.4 183.7L289.2 182.7L289.8 181.6L290.2 180.4L290.3 178.7L290.0 177.1L253.6 68.6L252.8 67.1L251.8 65.8L250.4 64.9L248.9 64.3L247.2 64.2L243.4 64.4L237.1 64.9L230.9 65.6L224.7 66.6L218.6 67.7L209.3 69.8L203.3 71.4L197.3 73.2L188.3 76.3L182.6 78.6L176.8 81.1L168.2 85.2L160.0 89.7L154.6 93.0L149.4 96.3L141.6 101.8L136.6 105.6L131.8 109.6L124.7 115.9L120.3 120.2L115.9 124.7L109.6 131.8Z' },
  { fill: 'white', size: 0.93, d: 'M78.9 330.1L79.7 331.5L80.9 332.7L82.4 333.5L84.0 334.0L85.6 334.0L87.2 333.5L88.3 332.9L89.6 331.9L208.4 197.3L209.1 196.3L209.4 195.5L209.7 194.3L209.7 193.0L209.5 191.8L209.1 190.6L208.4 189.5L207.6 188.6L206.2 187.7L204.6 187.1L92.5 164.4L90.8 164.3L89.2 164.6L87.7 165.3L86.5 166.3L85.5 167.7L83.8 171.1L81.1 176.8L78.6 182.6L76.3 188.3L74.2 194.2L71.4 203.3L69.7 209.4L68.3 215.4L66.6 224.8L65.6 230.9L64.9 237.1L64.2 246.6L64.0 252.8L64.0 259.1L64.4 268.5L65.3 278.0L66.1 284.1L67.1 290.3L69.0 299.6L70.6 305.7L72.3 311.7L75.2 320.7Z' },
  { fill: 'white', size: 0.93, d: 'M171.0 265.8L94.4 352.5L93.8 353.6L93.4 355.1L93.3 356.0L93.4 357.2L93.7 358.4L94.1 359.1L98.1 365.2L101.8 370.4L105.6 375.4L111.6 382.6L115.9 387.3L120.3 391.8L124.8 396.2L131.7 402.4L136.6 406.4L141.6 410.2L146.8 413.9L152.0 417.4L157.3 420.7L162.8 423.9L168.3 426.8L174.0 429.6L179.7 432.2L185.5 434.6L194.2 437.8L200.2 439.7L206.4 441.5L215.5 443.7L224.7 445.4L231.6 446.4L233.3 446.4L234.9 446.0L236.3 445.2L237.2 444.3L237.7 443.6L238.5 442.1L238.8 440.9L238.8 439.3L238.5 438.1L181.5 268.3L181.2 267.5L180.6 266.4L180.0 265.8L179.0 265.0L178.3 264.6L177.1 264.1L176.3 264.0L175.1 263.9L173.8 264.1L172.7 264.5L171.6 265.2Z' },
  { fill: 'white', size: 0.93, d: 'M229.4 326.6L227.7 326.5L226.5 326.7L224.9 327.3L223.6 328.3L222.6 329.7L221.9 331.2L221.7 332.9L221.9 334.5L258.4 443.4L259.2 444.9L260.2 446.2L261.6 447.1L263.1 447.7L264.8 447.8L271.7 447.4L277.9 446.7L284.1 445.9L293.5 444.3L299.5 443.0L305.6 441.5L314.8 438.8L320.6 436.8L326.5 434.6L335.3 430.9L341.0 428.2L346.5 425.4L354.8 420.7L360.1 417.3L365.2 413.9L372.9 408.3L377.8 404.4L382.6 400.4L389.6 393.9L394.0 389.5L398.3 384.9L404.4 377.8L408.3 372.9L409.2 371.6L409.8 370.1L410.0 368.9L410.0 367.6L409.7 366.4L409.2 365.3L408.4 364.3L407.5 363.4L406.5 362.7L405.3 362.3Z' },
];
const CENTRE = [256, 256], SIZE = 0.85; // the mark's middle, and how large it stands
const CLEAR = '#F2A9BE';

const blend = (id, [x1, y1, x2, y2], stops) => `<linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}">${stops.map(([at, c]) => `<stop offset="${at}" stop-color="${c}"/>`).join('')}</linearGradient>`;
const DEFS = `<defs>${blend('ground', [0, 0, 0, 512], [[0, '#5A2036'], [1, '#12060B']])}
  ${blend('white', [0, 85, 0, 427], [[0, '#FFFFFF'], [.35, '#FEFDFD'], [.6, '#FBF3F5'], [.82, '#F5E2E7'], [1, '#F0D3DB']])}
  ${blend('accent', [256, 83, 418, 232], [[0, '#E9EDB6'], [1, '#93A35F']])}
  <filter id="shade" filterUnits="userSpaceOnUse" x="-60" y="-60" width="640" height="640" color-interpolation-filters="sRGB"><feDropShadow dx="0" dy="13" stdDeviation="13" flood-color="#000" flood-opacity=".4"/></filter></defs>`;
const GROUP = {}; // parts of one light share their shade, so none falls on its neighbour
for (const p of PARTS) (GROUP[p.fill] ||= []).push(p);
const about = ({ turn, size = 1 }) => (turn ? ` transform="rotate(${turn.join(' ')})"` : size !== 1 ? ` transform="translate(256 256) scale(${size}) translate(-256 -256)"` : '');
const MARK = `<g transform="translate(256 256) scale(${SIZE}) translate(${-CENTRE[0]} ${-CENTRE[1]})">${Object.entries(GROUP).map(([fill, parts]) => fill === 'clear'
  ? parts.map((p) => `<path d="${p.d}" fill="${CLEAR}" fill-opacity="${p.much}" fill-rule="evenodd"${about(p)}/>`).join('')
  : `<g${fill === 'lamps' ? '' : ' filter="url(#shade)"'}>${parts.map((p) => `<path d="${p.d}" fill="url(#${fill === 'white' ? 'white' : 'accent'})"${about(p)}/>`).join('')}</g>`).join('')}</g>`;
const GROUND = '<rect x="-128" y="-128" width="768" height="768" fill="url(#ground)"/>';
const SHOWN = [0, 512], WHOLE = [-128, 768];

/** The silhouette for themed icons, on the 108 grid: the see-through parts see-through, as in the icon. */
function silhouette() {
  const k = 72 / 512, two = (n) => +n.toFixed(5);
  const path = ({ fill, much, turn, size = 1, d }) => {
    const p = `<path android:fillColor="#FFFFFFFF"${fill === 'clear' ? ` android:fillAlpha="${Math.max(.3, much)}" android:fillType="evenOdd"` : ''} android:pathData="${d}" />`;
    if (turn) return `<group android:rotation="${turn[0]}" android:pivotX="${turn[1]}" android:pivotY="${turn[2]}">${p}</group>`;
    return size !== 1 ? `<group android:scaleX="${size}" android:scaleY="${size}" android:pivotX="256" android:pivotY="256">${p}</group>` : p;
  };
  const parts = PARTS;
  return `<?xml version="1.0" encoding="utf-8"?>
<!-- The themed icon's silhouette: the aperture's blades, drawn by assets/make_icon.js -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <group android:translateX="${two(54 - CENTRE[0] * SIZE * k)}" android:translateY="${two(54 - CENTRE[1] * SIZE * k)}" android:scaleX="${two(SIZE * k)}" android:scaleY="${two(SIZE * k)}">
${parts.map((p) => '        ' + path(p)).join('\n')}
    </group>
</vector>
`;
}

(async () => {
  const browser = await chromium.launch(), page = await browser.newPage();
  const shoot = async (file, w, h, inner, quality = 1) => {
    await page.setViewportSize({ width: w, height: h });
    await page.setContent(`<style>html,body{margin:0;background:none}svg{display:block}</style>${inner}`);
    let shot = await page.screenshot({ omitBackground: true });
    if (file && file.endsWith('.webp')) { // Chromium writes the file; quality 1 keeps every pixel
      const url = await page.evaluate(async ([png, quality]) => {
        const img = new Image();
        img.src = png;
        await img.decode();
        const c = Object.assign(document.createElement('canvas'), { width: img.width, height: img.height });
        c.getContext('2d').drawImage(img, 0, 0);
        return c.toDataURL('image/webp', quality);
      }, ['data:image/png;base64,' + shot.toString('base64'), quality]);
      shot = Buffer.from(url.split(',')[1], 'base64');
    }
    if (file) fs.writeFileSync(file, shot);
    return shot;
  };
  const draw = (file, px, { view = SHOWN, mark = true, back = true, round = 0, quality }) => shoot(file, px, px,
    `<svg width="${px}" height="${px}" viewBox="${view[0]} ${view[0]} ${view[1]} ${view[1]}" style="border-radius:${round * 100}%">${DEFS}${back ? GROUND : ''}${mark ? MARK : ''}</svg>`, quality);
  if (process.argv[2]) await draw(process.argv[2], 512, { round: .22 });
  else {
    for (const [dpi, k] of [['mdpi', 1], ['hdpi', 1.5], ['xhdpi', 2], ['xxhdpi', 3], ['xxxhdpi', 4]]) {
      const to = (name) => path.join(RES, `mipmap-${dpi}`, name + '.webp');
      await draw(to('ic_launcher_foreground'), 108 * k, { view: WHOLE, back: false });
      await draw(to('ic_launcher_background'), 108 * k, { view: WHOLE, mark: false });
    }
    await draw(path.join(ROOT, 'assets/icon.png'), 512, { round: .22 });
    fs.writeFileSync(path.join(RES, 'drawable/ic_launcher_monochrome.xml'), silhouette());
  }
  await browser.close();
})();
