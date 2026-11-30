// Builds Project_Report.docx.  Usage: node build.js [pages.json]
// Pass 1 (no pages.json): page numbers in the TOC / lists are placeholders.
// Pass 2: pages.json (produced by pages.py from the pass-1 PDF) fills in real page numbers.
const fs = require('fs');
const path = require('path');
const lib = require('./lib');
const { D, reg, leaderLine, FONT } = lib;
const { Document, Packer, Paragraph, TextRun, AlignmentType, Footer, Header, PageNumber, NumberFormat,
        LevelFormat, BorderStyle, PageBreak } = D;

const pagesFile = process.argv[2];
const pages = pagesFile && fs.existsSync(pagesFile) ? JSON.parse(fs.readFileSync(pagesFile)) : null;
const only = process.env.ONLY ? process.env.ONLY.split(',') : null;   // e.g. ONLY=c1,c2a for quick previews

const front = require('./front');
const parts = ['c1', 'c2a', 'c2b', 'c3', 'c4', 'c5', 'c6', 'c7', 'c8', 'c9', 'back']
  .filter(n => (!only || only.includes(n)) && fs.existsSync(path.join(__dirname, n + '.js')));

// ---- body first (so headings / figures / tables are registered before building the lists)
const body = parts.flatMap(n => require('./' + n)());
// first body paragraph is a page break from h1 -> drop it (new section starts on a new page anyway)
body.shift();

// ---- TOC / List of Figures / List of Tables
function pageOf(kind, i) { return pages ? (pages[kind][i] ?? '') : '00'; }
const center = (t, size = 28) => new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 300 },
  children: [new TextRun({ text: t, bold: true, size })] });

const toc = [center('TABLE OF CONTENTS'),
  ...reg.headings.map((h, i) => leaderLine(h.text, pageOf('headings', i), (h.level - 1) * 360, h.level === 1, h.level === 1 ? 22 : 21))];
const lof = [new Paragraph({ children: [new PageBreak()] }), center('LIST OF FIGURES'),
  ...reg.figures.map((f, i) => leaderLine(f.text, pageOf('figures', i), 0, false, 20))];
const lot = [new Paragraph({ children: [new PageBreak()] }), center('LIST OF TABLES'),
  ...reg.tables.map((t, i) => leaderLine(t.text, pageOf('tables', i), 0, false, 20))];

// keep registry for pages.py
fs.writeFileSync(path.join(__dirname, 'registry.json'), JSON.stringify(
  { headings: reg.headings.map(h => h.text), figures: reg.figures.map(f => f.text), tables: reg.tables.map(t => t.text) }, null, 1));

// ---- page furniture
const pageNum = (fmt) => new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER,
  children: [new TextRun({ children: [PageNumber.CURRENT], size: 20 })] })] });
const runningHead = new Header({ children: [new Paragraph({ alignment: AlignmentType.RIGHT,
  border: { bottom: { style: BorderStyle.SINGLE, size: 4, color: 'A6A6A6', space: 2 } },
  children: [new TextRun({ text: 'A Web Based Student-Centric School Communication and Academic Support System', size: 16, italics: true, color: '666666' })] })] });
const page = { size: { width: 11906, height: 16838 }, margin: { top: 1440, bottom: 1300, left: 1440, right: 1440, header: 600, footer: 600 } };

const doc = new Document({
  creator: 'Vikas Kumar Rana',
  title: 'A Web Based Student-Centric School Communication and Academic Support System - Project Report',
  description: 'BCSP-064 Project Report, IGNOU BCA',
  styles: {
    default: { document: { run: { font: FONT, size: 24 }, paragraph: { spacing: { line: 252, lineRule: D.LineRuleType.AUTO } } } },
    paragraphStyles: [
      { id: 'Heading1', name: 'Heading 1', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 32, bold: true, color: '1F3864' },
        paragraph: { spacing: { before: 0, after: 300 }, keepNext: true, outlineLevel: 0,
          border: { bottom: { style: BorderStyle.SINGLE, size: 8, color: '1F3864', space: 4 } } } },
      { id: 'Heading2', name: 'Heading 2', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 28, bold: true, color: '1F3864' },
        paragraph: { spacing: { before: 280, after: 120 }, keepNext: true, outlineLevel: 1 } },
      { id: 'Heading3', name: 'Heading 3', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 25, bold: true, color: '2F5496' },
        paragraph: { spacing: { before: 200, after: 100 }, keepNext: true, outlineLevel: 2 } },
    ],
  },
  numbering: { config: [
    { reference: 'bul', levels: [
      { level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 270 } } } },
      { level: 1, format: LevelFormat.BULLET, text: '–', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 1080, hanging: 270 } } } }] },
    { reference: 'num', levels: [
      { level: 0, format: LevelFormat.DECIMAL, text: '%1.', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 540, hanging: 360 } } } }] },
  ] },
  sections: [
    { properties: { page }, children: front.cover() },
    { properties: { page: { ...page, pageNumbers: { start: 1, formatType: NumberFormat.LOWER_ROMAN } } },
      footers: { default: pageNum() },
      children: [...(process.env.NO_PLACEHOLDERS ? [] : front.placeholders().slice(1)), ...(process.env.NO_PLACEHOLDERS ? front.acknowledgement().slice(1) : front.acknowledgement()), ...front.abstract(),
                 new Paragraph({ children: [new PageBreak()] }), ...toc, ...lof, ...lot] },
    { properties: { page: { ...page, pageNumbers: { start: 1, formatType: NumberFormat.DECIMAL } } },
      headers: { default: runningHead }, footers: { default: pageNum() }, children: body },
  ],
});

const out = path.join(__dirname, '..', 'Project_Report.docx');
Packer.toBuffer(doc).then(buf => {
  fs.writeFileSync(out, buf);
  console.log('written', out, (buf.length / 1048576).toFixed(1) + ' MB',
    `headings=${reg.headings.length} figures=${reg.figures.length} tables=${reg.tables.length}`, pages ? '(with page numbers)' : '(pass 1)');
});
