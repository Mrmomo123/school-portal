"""Shared helpers for generating report figures (Graphviz -> PNG)."""
import subprocess, os, html
FIG = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'figures')
FONT = 'Liberation Sans'

def render(name, dot_source, dpi=200):
    path = os.path.join(FIG, name + '.png')
    p = subprocess.run(['dot', '-Tpng', f'-Gdpi={dpi}', '-o', path], input=dot_source.encode(),
                       capture_output=True)
    if p.returncode != 0:
        raise SystemExit(f'graphviz failed for {name}: {p.stderr.decode()}')
    return path

def esc(s):
    return html.escape(str(s))

HEADER = f'''
  graph [fontname="{FONT}", fontsize=11, bgcolor="white", pad=0.2];
  node  [fontname="{FONT}", fontsize=10];
  edge  [fontname="{FONT}", fontsize=9];
'''
