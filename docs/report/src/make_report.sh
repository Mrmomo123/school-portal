#!/bin/bash
# Builds docs/report/Project_Report.docx and Project_Report.pdf (two passes for page numbers).
set -e
cd "$(dirname "$0")"
OUT=$(cd .. && pwd)
TMP=$(mktemp -d)
python3 sizes.py
node build.js                         # pass 1
cp "$OUT/Project_Report.docx" "$TMP/"
(cd "$TMP" && soffice --headless --convert-to pdf Project_Report.docx >/dev/null 2>&1)
python3 pages.py "$TMP/Project_Report.pdf"
cp pages.json pages_pass1.json
node build.js pages_pass1.json        # pass 2 with page numbers
cp "$OUT/Project_Report.docx" "$TMP/"
(cd "$TMP" && rm -f Project_Report.pdf && soffice --headless --convert-to pdf Project_Report.docx >/dev/null 2>&1)
python3 pages.py "$TMP/Project_Report.pdf"
python3 -c "
import json;a=json.load(open('pages_pass1.json'));b=json.load(open('pages.json'))
assert all(a[k]==b[k] for k in ('headings','figures','tables')), 'pagination changed between passes'
print('page numbers verified')"
cp "$TMP/Project_Report.pdf" "$OUT/Project_Report.pdf"
echo "done: $OUT/Project_Report.docx  $OUT/Project_Report.pdf"
