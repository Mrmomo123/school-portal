"""ER diagrams (crow's foot notation) generated from schema.json."""
import json, os
from common import *
S = json.load(open(os.path.join(os.path.dirname(__file__), 'schema.json')))
fkset = {(t, c) for t, c, *_ in S['fks']}
nullable = {(t, c['name']): c['null'] == 'YES' for t in S['columns'] for c in S['columns'][t]}

def entity(t, detailed=True):
    rows = []
    for c in S['columns'][t]:
        k = 'PK' if c['key'] == 'PRI' else ''
        if (t, c['name']) in fkset: k = (k + ',' if k else '') + 'FK'
        if c['key'] == 'UNI' and not k: k = 'UK'
        ty = c['type'].replace("enum(", "enum(").split('(')[0] if c['type'].startswith('enum') else c['type']
        name = f'<b>{esc(c["name"])}</b>' if 'PK' in k else esc(c['name'])
        rows.append(f'<tr><td align="left" width="26">{('<font color="#c62828">' + k + '</font>') if k else ' '}</td><td align="left">{name}</td>'
                    + (f'<td align="left"><font color="#666666">{esc(ty)}</font></td>' if detailed else '') + '</tr>')
    span = 3 if detailed else 2
    return (f'{t} [shape=plain, label=<<table border="1" cellborder="0" cellspacing="0" cellpadding="2" bgcolor="white" color="#1f4e79" style="rounded">'
            f'<tr><td colspan="{span}" bgcolor="#1f4e79"><font color="white"><b>{t}</b></font></td></tr>{"".join(rows)}</table>>];')

def rel_edges(tables):
    out = []
    for t, c, rt, rc, name, rule in S['fks']:
        if t in tables and rt in tables:
            # parent (one) -> child (many). Optional FK = zero-or-one on parent side.
            one = 'teeodot' if nullable[(t, c)] else 'teetee'
            out.append(f'{rt} -> {t} [arrowtail={one}, arrowhead=crowodot, dir=both, color="#555555", label=" {c}", fontsize=8];')
    return ' '.join(out)

def er(name, tables, detailed=True, rankdir='LR', extra='', names_only=False):
    if names_only:
        body = ' '.join(f'{t} [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79", fontsize=11, label="{t}"];' for t in tables)
        body += rel_edges(tables).replace(', label=" ', ', xlabel=" ').replace('fontsize=8', 'fontsize=1')
    else:
        body = ' '.join(entity(t, detailed) for t in tables) + rel_edges(tables)
    render(name, f'digraph ER {{ rankdir={rankdir}; {HEADER} nodesep=0.3; ranksep=0.7; {extra} {body} }}')

CORE = ['departments', 'users', 'teachers', 'students', 'classes', 'subjects', 'teacher_assignments']
ACAD = ['users', 'classes', 'subjects', 'students', 'notes', 'timetable', 'timetable_changes', 'assessments', 'results']
COMM = ['users', 'classes', 'subjects', 'students', 'notices', 'doubts', 'doubt_replies', 'doubt_upvotes',
        'grievances', 'grievance_updates', 'remarks', 'parent_notifications', 'notifications']
er('er_overview', S['tables'], names_only=True, rankdir='LR', extra='ranksep=1.1; nodesep=0.25;')
er('er_core', CORE)
er('er_academic', ACAD)
er('er_communication', COMM, rankdir='LR')
print('er ok')
