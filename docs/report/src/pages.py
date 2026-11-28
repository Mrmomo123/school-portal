"""Find the page number of every heading, figure caption and table caption in the pass-1 PDF.
Writes pages.json for build.js pass 2. Body pages are numbered from 1 at the first chapter."""
import json, subprocess, sys, re
pdf = sys.argv[1]
reg = json.load(open('registry.json'))
n = int(re.search(r'Pages:\s+(\d+)', subprocess.run(['pdfinfo', pdf], capture_output=True, text=True).stdout).group(1))
text = subprocess.run(['pdftotext', '-layout', pdf, '-'], capture_output=True, text=True).stdout.split('\f')
norm = lambda s: re.sub(r'\s+', ' ', s).strip()
pages = [[norm(l) for l in t.split('\n') if l.strip()] for t in text[:n]]

def is_toc_line(l): return '.....' in l or '. . .' in l
# body starts at the first page (after the lists) whose lines contain the first heading as a heading, not a TOC entry
# body pages carry the running header (only the body section has it)
HEAD = 'A Web Based Student-Centric School Communication and Academic Support System'
body_start = next(i for i, ls in enumerate(pages) if ls and ls[0].startswith(HEAD))

def locate(items, prefix_len=60):
    out, cur = [], body_start
    for it in items:
        key = norm(it)[:prefix_len]
        found = None
        for i in range(cur, n):
            if any(l.startswith(key) and not is_toc_line(l) for l in pages[i]):
                found = i; break
        if found is None:
            # long headings may wrap: try a shorter key
            key = key[:30]
            for i in range(cur, n):
                if any(l.startswith(key) and not is_toc_line(l) for l in pages[i]):
                    found = i; break
        if found is None:
            print('NOT FOUND:', it); out.append(''); continue
        out.append(found - body_start + 1); cur = found
    return out

res = {k: locate(reg[k]) for k in ('headings', 'figures', 'tables')}
res['body_start_physical'] = body_start + 1
res['total_pages'] = n
json.dump(res, open('pages.json', 'w'))
code_h = next((p for h, p in zip(reg['headings'], res['headings']) if h.startswith('4.3 Complete Project Coding')), None)
next_h = next((p for h, p in zip(reg['headings'], res['headings']) if h.startswith('5.')), None)
print(f'pages={n} body starts at physical page {body_start+1}; body pages={n-body_start}; '
      f'code listing pages {code_h}-{next_h} ({(next_h or 0)-(code_h or 0)} pages); without code: {n-body_start-((next_h or 0)-(code_h or 0))}')
