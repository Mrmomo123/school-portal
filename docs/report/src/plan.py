"""Project planning: activity table, PERT chart (critical path) and Gantt chart."""
import datetime as dt, json, os
from common import *
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import matplotlib.dates as mdates

# id, name, duration (working days, Mon-Sat), predecessors
ACT = [
    ('A', 'Requirement gathering & study of existing system', 10, []),
    ('B', 'Feasibility study & project planning',            5, ['A']),
    ('C', 'Software Requirement Specification (SRS)',        7, ['B']),
    ('D', 'System design (DFD, ER, UML)',                    12, ['C']),
    ('E', 'Database design & creation',                      5, ['D']),
    ('F', 'User interface design (layouts, CSS)',            6, ['D']),
    ('G', 'Module 1: Authentication & Role Management',      8, ['E', 'F']),
    ('H', 'Module 2: Academic Notes Management',             7, ['G']),
    ('I', 'Module 3: Timetable & Notice Management',         12, ['H']),
    ('J', 'Module 4: Doubt Discussion',                      7, ['I']),
    ('K', 'Module 5: Grievance Redressal',                   7, ['J']),
    ('L', 'Module 6: Result Viewing',                        8, ['K']),
    ('M', 'Module 7: Remarks & Parent Notification',         8, ['L']),
    ('N', 'Integration, system & security testing',          10, ['M']),
    ('O', 'Project report & user documentation',             14, ['M']),
    ('P', 'Final review, corrections & submission',          3, ['N', 'O']),
]
START = dt.date(2026, 1, 5)          # Monday

def add_workdays(d, n):              # n working days after d (Mon-Sat working, Sunday off)
    while n > 0:
        d += dt.timedelta(days=1)
        if d.weekday() != 6:
            n -= 1
    return d

def workday(n):                      # date of the n-th working day (0-based) from START
    d = START
    i = 0
    while i < n:
        d += dt.timedelta(days=1)
        if d.weekday() != 6:
            i += 1
    return d

# forward pass
es, ef = {}, {}
for a, _, d, pre in ACT:
    es[a] = max([ef[p] for p in pre], default=0)
    ef[a] = es[a] + d
total = max(ef.values())
# backward pass
lf, ls = {}, {}
for a, _, d, pre in reversed(ACT):
    succ = [x for x, _, _, pp in ACT if a in pp]
    lf[a] = min([ls[s] for s in succ], default=total)
    ls[a] = lf[a] - d
slack = {a: ls[a] - es[a] for a in es}
critical = [a for a, *_ in ACT if slack[a] == 0]

rows = []
for a, name, d, pre in ACT:
    start = workday(es[a]); end = workday(ef[a] - 1)
    rows.append(dict(id=a, name=name, dur=d, pre=','.join(pre) or '-', es=es[a], ef=ef[a], ls=ls[a], lf=lf[a],
                     slack=slack[a], start=start.strftime('%d-%b-%Y'), end=end.strftime('%d-%b-%Y'), critical=a in critical))
json.dump(dict(rows=rows, total=total, critical=critical, start=START.strftime('%d-%b-%Y'),
               end=workday(total - 1).strftime('%d-%b-%Y')),
          open(os.path.join(FIG, '..', 'src', 'plan.json'), 'w'), indent=1)

# ---------------- PERT chart (activity on node), snake layout with fixed positions ----------------
order = ['start', 'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'finish']
# grid positions (column, row): rows of the snake; parallel activities stacked
pos = {'start': (0, 0), 'A': (1, 0), 'B': (2, 0), 'C': (3, 0), 'D': (4, 0), 'E': (5, -0.55), 'F': (5, 0.55),
       'G': (5, 2), 'H': (4, 2), 'I': (3, 2), 'J': (2, 2), 'K': (1, 2), 'L': (0, 2),
       'M': (0, 4), 'N': (1, 3.45), 'O': (1, 4.55), 'P': (2, 4), 'finish': (3, 4)}
XS, YS = 190, 95
nodes = []
for r in rows:
    col = '#c62828' if r['critical'] else '#1f4e79'
    bg = '#fdecec' if r['critical'] else '#eef4fb'
    name = r['name'].replace('Module ', 'M').replace(': ', ': ')
    words, lines, cur = name.split(), [], ''
    for w in words:
        if len(cur) + len(w) > 22: lines.append(cur); cur = w
        else: cur = (cur + ' ' + w).strip()
    lines.append(cur)
    lbl = f'''<<table border="0" cellborder="1" cellspacing="0" cellpadding="2" bgcolor="{bg}" color="{col}">
      <tr><td width="38">{r['es']}</td><td width="38"><b>{r['id']}</b></td><td width="38">{r['ef']}</td></tr>
      <tr><td colspan="3"><font point-size="8">{'<br/>'.join(esc(l) for l in lines[:3])}</font></td></tr>
      <tr><td>{r['ls']}</td><td>{r['dur']} d</td><td>{r['lf']}</td></tr></table>>'''
    x, y = pos[r['id']]
    nodes.append(f'{r["id"]} [shape=plain, label={lbl}, pos="{x*XS},{-y*YS}!"];')
edges = []
for a, _, _, pre in ACT:
    for p in pre:
        crit = p in critical and a in critical and ef[p] == es[a]
        edges.append(f'{p} -> {a} [color="{"#c62828" if crit else "#555555"}", penwidth={"2.2" if crit else "1"}];')
dot = f'''digraph PERT {{ {HEADER} layout=neato; splines=true; overlap=false;
  start [shape=circle, label="Start", style=filled, fillcolor="#dddddd", width=0.6, pos="{pos['start'][0]*XS},0!"];
  finish [shape=circle, label="End", style=filled, fillcolor="#dddddd", width=0.6, pos="{pos['finish'][0]*XS},{-pos['finish'][1]*YS}!"];
  legend [shape=plain, pos="{4*XS},{-4*YS}!", label=<<table border="0" cellborder="1" cellspacing="0" cellpadding="2">
     <tr><td>ES</td><td>Activity</td><td>EF</td></tr><tr><td colspan="3">Description</td></tr>
     <tr><td>LS</td><td>Duration</td><td>LF</td></tr>
     <tr><td colspan="3"><font color="#c62828"><b>Red = critical path</b></font></td></tr></table>>];
  start -> A [color="#c62828", penwidth=2.2]; P -> finish [color="#c62828", penwidth=2.2];
  {' '.join(nodes)} {' '.join(edges)} }}'''
render('pert', dot)

# ---------------- Gantt chart ----------------
fig, ax = plt.subplots(figsize=(11, 6.2))
for i, r in enumerate(rows):
    s = workday(r['es']); e = workday(r['ef'] - 1) + dt.timedelta(days=1)
    ax.barh(i, (e - s).days, left=mdates.date2num(s), height=0.55,
            color='#c62828' if r['critical'] else '#2e75b6', edgecolor='black', linewidth=0.4)
    ax.text(mdates.date2num(e) + 1, i, f"{r['dur']}d", va='center', fontsize=7.5)
ax.set_yticks(range(len(rows)))
ax.set_yticklabels([f"{r['id']}. {r['name']}" for r in rows], fontsize=8)
ax.invert_yaxis()
ax.xaxis.set_major_locator(mdates.WeekdayLocator(byweekday=mdates.MO, interval=2))
ax.xaxis.set_major_formatter(mdates.DateFormatter('%d %b'))
plt.setp(ax.get_xticklabels(), rotation=45, ha='right', fontsize=8)
ax.grid(axis='x', linestyle=':', alpha=0.6)
ax.set_title('Gantt Chart - Project Schedule (red = critical path)', fontsize=11)
plt.tight_layout()
plt.savefig(os.path.join(FIG, 'gantt.png'), dpi=180)
print('total working days', total, 'critical', critical, rows[-1]['end'])
