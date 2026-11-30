// Helpers for building the project report with docx-js.
const fs = require('fs');
const path = require('path');
const D = require('docx');
const {
  Paragraph, TextRun, HeadingLevel, AlignmentType, Table, TableRow, TableCell, WidthType, BorderStyle,
  ShadingType, ImageRun, PageBreak, TabStopType, LevelFormat, VerticalAlign, PositionalTab,
  PositionalTabAlignment, PositionalTabRelativeTo, PositionalTabLeader,
} = D;

const FIG = path.join(__dirname, '..', 'figures');
const SIZES = JSON.parse(fs.readFileSync(path.join(__dirname, 'sizes.json')));
const FONT = 'Times New Roman';
const MONO = 'Courier New';
const CONTENT_W = 9026 - 0;            // A4 width 11906 - margins (1440 left+ 1440 right) = 9026 DXA
const CONTENT_IN = CONTENT_W / 1440;   // ~6.27 inch

// ---------------------------------------------------------------- registry for TOC / LoF / LoT
const reg = { headings: [], figures: [], tables: [], chapter: 0, fig: 0, tab: 0 };

// ---------------------------------------------------------------- inline markup: **bold**, *italic*, `code`
function runs(text, base = {}) {
  const out = [];
  const re = /(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`)/g;
  let last = 0, m;
  while ((m = re.exec(text)) !== null) {
    if (m.index > last) out.push(new TextRun({ text: text.slice(last, m.index), ...base }));
    const t = m[0];
    if (t.startsWith('**')) out.push(new TextRun({ text: t.slice(2, -2), bold: true, ...base }));
    else if (t.startsWith('`')) out.push(new TextRun({ text: t.slice(1, -1), font: MONO, size: (base.size || 24) - 3, ...base, font: MONO }));
    else out.push(new TextRun({ text: t.slice(1, -1), italics: true, ...base }));
    last = m.index + t.length;
  }
  if (last < text.length) out.push(new TextRun({ text: text.slice(last), ...base }));
  return out;
}

// ---------------------------------------------------------------- block helpers
function p(text, opts = {}) {
  return new Paragraph({
    children: runs(text, opts.run || {}),
    alignment: opts.align || AlignmentType.JUSTIFIED,
    spacing: { after: opts.after ?? 120, before: opts.before ?? 0 },
    indent: opts.indent ? { left: opts.indent } : undefined,
    keepNext: opts.keepNext,
  });
}

function h1(title) {
  reg.chapter += 1; reg.fig = 0; reg.tab = 0;
  const text = `${reg.chapter}. ${title.toUpperCase()}`;
  reg.headings.push({ level: 1, text });
  return [new Paragraph({ children: [new PageBreak()] }),
          new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(text)] })];
}
// unnumbered chapter-level heading (Bibliography, Appendices, Glossary)
function h1u(title) {
  reg.chapter += 1; reg.fig = 0; reg.tab = 0;
  reg.headings.push({ level: 1, text: title.toUpperCase() });
  return [new Paragraph({ children: [new PageBreak()] }),
          new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(title.toUpperCase())] })];
}
function h2(text) { reg.headings.push({ level: 2, text }); return new Paragraph({ heading: HeadingLevel.HEADING_2, children: [new TextRun(text)] }); }
function h3(text) { reg.headings.push({ level: 3, text }); return new Paragraph({ heading: HeadingLevel.HEADING_3, children: [new TextRun(text)] }); }
function h4(text) { return new Paragraph({ children: [new TextRun({ text, bold: true, italics: true })], spacing: { before: 120, after: 60 }, keepNext: true }); }

function bullets(items, level = 0) {
  return items.map(it => Array.isArray(it)
    ? bullets(it, level + 1)
    : new Paragraph({ children: runs(it), numbering: { reference: 'bul', level }, spacing: { after: 60 }, alignment: AlignmentType.LEFT }))
    .flat();
}
function numbered(items, ref = 'num') {
  return items.map(it => new Paragraph({ children: runs(it), numbering: { reference: ref, level: 0 }, spacing: { after: 60 } }));
}

const border = { style: BorderStyle.SINGLE, size: 4, color: '808080' };
const borders = { top: border, bottom: border, left: border, right: border };

/** Table with a numbered caption above it. widths are relative numbers. */
function table(caption, head, rows, widths, opts = {}) {
  reg.tab += 1;
  const num = `Table ${reg.chapter}.${reg.tab}`;
  reg.tables.push({ text: `${num}: ${caption}` });
  const total = widths.reduce((a, b) => a + b, 0);
  const cw = widths.map(w => Math.floor(CONTENT_W * w / total));
  cw[cw.length - 1] += CONTENT_W - cw.reduce((a, b) => a + b, 0);
  const size = opts.size || 20;
  const cell = (txt, i, isHead, shade) => new TableCell({
    borders, width: { size: cw[i], type: WidthType.DXA },
    shading: isHead ? { fill: 'D9E2F3', type: ShadingType.CLEAR, color: 'auto' } : (shade ? { fill: shade, type: ShadingType.CLEAR, color: 'auto' } : undefined),
    margins: { top: 40, bottom: 40, left: 80, right: 80 },
    verticalAlign: VerticalAlign.TOP,
    children: String(txt).split('\n').map(line => new Paragraph({
      children: runs(line, { size, bold: isHead || undefined }), alignment: AlignmentType.LEFT, spacing: { after: 0 } })),
  });
  const trs = [new TableRow({ tableHeader: true, cantSplit: true, children: head.map((h, i) => cell(h, i, true)) })];
  rows.forEach(r => trs.push(new TableRow({ cantSplit: true, children: r.map((c, i) => cell(c, i, false, opts.shade && opts.shade(r))) })));
  return [
    new Paragraph({ children: [new TextRun({ text: `${num}: ${caption}`, bold: true, size: 21 })], alignment: AlignmentType.CENTER,
                    spacing: { before: 160, after: 80 }, keepNext: true }),
    new Table({ width: { size: CONTENT_W, type: WidthType.DXA }, columnWidths: cw, rows: trs }),
    new Paragraph({ children: [], spacing: { after: 100 } }),
  ];
}

/** Image with a numbered caption below. widthIn = max width; maxHIn limits height. */
function fig(file, caption, widthIn = CONTENT_IN, maxHIn = 8.3) {
  if (process.env.SHORT && file.startsWith('ui/')) { widthIn = Math.min(widthIn || CONTENT_IN, 4.2); maxHIn = Math.min(maxHIn || 8.3, 3.1); }
  reg.fig += 1;
  const num = `Figure ${reg.chapter}.${reg.fig}`;
  reg.figures.push({ text: `${num}: ${caption}` });
  const [w, h] = SIZES[file];
  let wi = Math.min(widthIn, CONTENT_IN), hi = wi * h / w;
  if (hi > maxHIn) { hi = maxHIn; wi = hi * w / h; }
  const type = file.endsWith('.jpg') ? 'jpg' : 'png';
  return [
    new Paragraph({ alignment: AlignmentType.CENTER, keepNext: true, spacing: { before: 120, after: 60 },
      children: [new ImageRun({ type, data: fs.readFileSync(path.join(FIG, file)),
        transformation: { width: Math.round(wi * 96), height: Math.round(hi * 96) },
        altText: { title: caption, description: caption, name: path.basename(file) } })] }),
    new Paragraph({ children: [new TextRun({ text: `${num}: ${caption}`, bold: true, size: 21 })], alignment: AlignmentType.CENTER, spacing: { after: 200 } }),
  ];
}

/** Code listing: one paragraph per line, monospace, light left border. */
function code(text, size = 16) {
  if (process.env.SHORT) size = Math.min(size, 14);
  const lines = text.replace(/\t/g, '    ').replace(/\r/g, '').split('\n');
  if (lines.length && lines[lines.length - 1] === '') lines.pop();
  return lines.map((ln, i) => new Paragraph({
    children: [new TextRun({ text: ln.length ? ln : ' ', font: MONO, size })],
    spacing: { after: 0, line: process.env.SHORT ? 200 : 220, lineRule: D.LineRuleType.AUTO }, alignment: AlignmentType.LEFT,
    border: { left: { style: BorderStyle.SINGLE, size: 6, color: 'A6A6A6', space: 6 } },
    indent: { left: 120 },
    shading: { fill: 'F7F7F7', type: ShadingType.CLEAR, color: 'auto' },
  }));
}
function fileTitle(name) {
  return new Paragraph({ children: [new TextRun({ text: name, bold: true, font: MONO, size: 18 })],
    spacing: { before: 200, after: 60 }, keepNext: true,
    border: { bottom: { style: BorderStyle.SINGLE, size: 4, color: '1F4E79', space: 2 } } });
}
function pb() { return new Paragraph({ children: [new PageBreak()] }); }
function blank(n = 1) { return Array.from({ length: n }, () => new Paragraph({ children: [] })); }

// ---------------------------------------------------------------- TOC-like lists with dot leaders and page numbers
function leaderLine(text, page, indentTw, bold = false, size = 22) {
  return new Paragraph({
    spacing: { after: 40 }, indent: { left: indentTw, right: 400 },
    tabStops: [{ type: TabStopType.RIGHT, position: CONTENT_W, leader: 'dot' }],
    children: [new TextRun({ text, bold, size }), new TextRun({ text: '\t' + String(page), bold, size })],
  });
}

/** Number the n-th next figure / table will get (for cross references written before the figure). */
function nextFig(n = 1) { return `Figure ${reg.chapter}.${reg.fig + n}`; }
function nextTab(n = 1) { return `Table ${reg.chapter}.${reg.tab + n}`; }

module.exports = { nextFig, nextTab, D, reg, runs, p, h1, h1u, h2, h3, h4, bullets, numbered, table, fig, code, fileTitle, pb, blank, leaderLine,
  FONT, MONO, CONTENT_W, CONTENT_IN };
