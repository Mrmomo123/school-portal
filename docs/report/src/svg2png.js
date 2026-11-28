// Render the sequence-diagram SVGs to PNG with headless Chromium
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
(async () => {
  const list = JSON.parse(fs.readFileSync(path.join(__dirname, 'seq_list.json')));
  const b = await chromium.launch();
  for (const [name, svg] of Object.entries(list)) {
    const content = fs.readFileSync(svg, 'utf8');
    const w = +content.match(/width="(\d+)"/)[1], h = +content.match(/height="(\d+)"/)[1];
    const p = await b.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 2 });
    await p.setContent(`<html><body style="margin:0">${content}</body></html>`);
    await p.locator('svg').screenshot({ path: svg.replace('.svg', '.png') });
    await p.close();
    fs.unlinkSync(svg);
  }
  await b.close();
})();
