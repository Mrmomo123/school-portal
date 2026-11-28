"""UML sequence diagrams rendered as SVG and converted to PNG with headless Chromium (Playwright)."""
import os, html, subprocess, json
from common import FIG

W_GAP, TOP, STEP = 165, 70, 34

def seq(name, parts, msgs, title):
    """parts: list of (id, label, kind) kind in actor|object|db ; msgs: (from, to, text, kind) kind: call|ret|self|note"""
    x = {p[0]: 90 + i * W_GAP for i, p in enumerate(parts)}
    width = 90 + (len(parts) - 1) * W_GAP + 110
    height = TOP + 40 + len(msgs) * STEP + 40
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" font-family="Liberation Sans, Arial" font-size="12">',
           '<defs><marker id="a" markerWidth="10" markerHeight="8" refX="9" refY="4" orient="auto"><path d="M0,0 L10,4 L0,8 z" fill="#222"/></marker>'
           '<marker id="o" markerWidth="10" markerHeight="8" refX="9" refY="4" orient="auto"><path d="M0,0 L10,4 L0,8" fill="none" stroke="#222"/></marker></defs>',
           f'<rect width="100%" height="100%" fill="white"/><text x="10" y="18" font-weight="bold" font-size="13">sd {html.escape(title)}</text>']
    for pid, label, kind in parts:
        cx = x[pid]
        if kind == 'actor':
            out.append(f'<circle cx="{cx}" cy="{TOP-38}" r="7" fill="none" stroke="#222" stroke-width="1.5"/>'
                       f'<path d="M{cx},{TOP-31} v14 M{cx-10},{TOP-25} h20 M{cx},{TOP-17} l-8,11 M{cx},{TOP-17} l8,11" stroke="#222" stroke-width="1.5" fill="none"/>'
                       f'<text x="{cx}" y="{TOP+10}" text-anchor="middle" font-weight="bold">{html.escape(label)}</text>')
            top = TOP + 16
        elif kind == 'db':
            out.append(f'<path d="M{cx-48},{TOP-30} v36 a48,8 0 0 0 96,0 v-36" fill="#e8f5e9" stroke="#2e7d32"/>'
                       f'<ellipse cx="{cx}" cy="{TOP-30}" rx="48" ry="8" fill="#e8f5e9" stroke="#2e7d32"/>'
                       f'<text x="{cx}" y="{TOP-4}" text-anchor="middle" font-size="11">{html.escape(label)}</text>')
            top = TOP + 14
        else:
            lines = label.split('\n')
            out.append(f'<rect x="{cx-72}" y="{TOP-38}" width="144" height="{20+12*len(lines)}" fill="#eef4fb" stroke="#1f4e79" rx="3"/>')
            for i, l in enumerate(lines):
                out.append(f'<text x="{cx}" y="{TOP-20+i*13}" text-anchor="middle" font-size="11"><tspan text-decoration="underline">{html.escape(l)}</tspan></text>')
            top = TOP - 18 + 12 * len(lines) + 6
        out.append(f'<line x1="{cx}" y1="{top}" x2="{cx}" y2="{height-20}" stroke="#888" stroke-dasharray="5,4"/>')
    y = TOP + 40
    for f, t, text, kind in msgs:
        if kind == 'note':
            xs = sorted([x[f], x[t]])
            out.append(f'<rect x="{xs[0]-60}" y="{y-14}" width="{xs[1]-xs[0]+120}" height="22" fill="#fff6ea" stroke="#ef6c00"/>'
                       f'<text x="{(xs[0]+xs[1])/2}" y="{y+1}" text-anchor="middle" font-size="11" font-style="italic">{html.escape(text)}</text>')
        elif f == t:
            cx = x[f]
            out.append(f'<path d="M{cx},{y-6} h34 v16 h-32" fill="none" stroke="#222" marker-end="url(#a)"/>'
                       f'<text x="{cx+40}" y="{y+4}" font-size="11">{html.escape(text)}</text>')
        else:
            x1, x2 = x[f], x[t]
            dash = ' stroke-dasharray="6,4"' if kind == 'ret' else ''
            mk = 'o' if kind == 'ret' else 'a'
            out.append(f'<line x1="{x1}" y1="{y}" x2="{x2 - (6 if x2 > x1 else -6)}" y2="{y}" stroke="#222"{dash} marker-end="url(#{mk})"/>'
                       f'<text x="{(x1+x2)/2}" y="{y-5}" text-anchor="middle" font-size="11">{html.escape(text)}</text>')
        y += STEP
    out.append('</svg>')
    svg_path = os.path.join(FIG, f'{name}.svg')
    open(svg_path, 'w').write('\n'.join(out))
    return svg_path, width, height

D = {}
D['seq_login'] = seq('seq_login', [('u', 'User', 'actor'), ('f', 'AuthFilter /\nCsrfFilter', 'object'), ('l', 'LoginServlet', 'object'),
    ('d', 'UserDAO', 'object'), ('p', 'PasswordUtil', 'object'), ('db', 'MySQL', 'db')], [
    ('u', 'f', 'POST /login (email, password, _csrf)', 'call'), ('f', 'f', 'public URL; verify CSRF token', 'call'),
    ('f', 'l', 'doPost()', 'call'), ('l', 'd', 'findByEmail(email)', 'call'), ('d', 'db', 'SELECT ... WHERE email = ?', 'call'),
    ('db', 'd', 'row (role, hash, active)', 'ret'), ('d', 'l', 'User (Student / Teacher / Admin)', 'ret'),
    ('l', 'p', 'verify(password, hash)', 'call'), ('p', 'l', 'true', 'ret'), ('l', 'l', 'invalidate old session; new session', 'call'),
    ('l', 'd', 'touchLastLogin(id)', 'call'), ('d', 'db', 'UPDATE users SET last_login', 'call'),
    ('l', 'u', '302 redirect to role dashboard', 'ret'), ('u', 'f', 'GET /student/dashboard', 'call'),
    ('f', 'd', 'findById(id)  (reload: active? role?)', 'call'), ('f', 'f', 'isAllowed(path, role)', 'call'), ('f', 'u', 'dashboard page', 'ret')],
    'Login and role-based access')

D['seq_notes'] = seq('seq_notes', [('cr', 'Class Rep.', 'actor'), ('s', 'CrNotesServlet', 'object'), ('ns', 'NoteService', 'object'),
    ('fs', 'FileStorage', 'object'), ('nd', 'NoteDAO', 'object'), ('nt', 'NotificationDAO', 'object'), ('t', 'Teacher', 'actor')], [
    ('cr', 's', 'POST /cr/notes/upload (multipart)', 'call'), ('s', 'ns', 'upload(req, cr)', 'call'),
    ('ns', 'ns', 'validate subject, title, content', 'call'), ('ns', 'fs', 'validate(part); save(part)', 'call'), ('fs', 'ns', 'random stored name', 'ret'),
    ('ns', 'nd', 'create(note, status=PENDING)', 'call'), ('nd', 'ns', 'noteId', 'ret'),
    ('ns', 'nt', 'create(subjectTeacher, "...for approval")', 'call'), ('s', 'cr', 'redirect + "submitted for approval"', 'ret'),
    ('t', 's', 'POST /teacher/notes/review (approve)', 'note'), ('t', 'ns', 'review(noteId, teacher, approve)', 'call'),
    ('ns', 'nd', 'isInTeacherScope(teacher, note)', 'call'), ('nd', 'ns', 'true', 'ret'),
    ('ns', 'nd', "review(...) WHERE status='PENDING'", 'call'), ('ns', 'nt', 'create(cr, "...were approved")', 'call'),
    ('ns', 't', 'null (success)', 'ret')], 'CR uploads notes, teacher approves (Module 2)')

D['seq_substitution'] = seq('seq_substitution', [('t', 'Class teacher', 'actor'), ('s', 'TimetableChange\nServlet', 'object'),
    ('ts', 'TimetableService', 'object'), ('td', 'TimetableDAO', 'object'), ('nt', 'NotificationDAO', 'object'), ('st', 'Students\nof class', 'actor')], [
    ('t', 's', 'POST /timetable/change (slot, date, SUBSTITUTION, sub)', 'call'), ('s', 'ts', 'saveChange(user, slot, date, ...)', 'call'),
    ('ts', 'td', 'findSlot(slotId)', 'call'), ('ts', 'ts', 'canChangeSlot? date >= today? weekday?', 'call'),
    ('ts', 'td', 'findChanges(date) + findSlotsByTeacher(sub)', 'call'), ('ts', 'ts', 'teacherDay(sub): any overlap not freed?', 'call'),
    ('ts', 'td', 'saveChange(...) ON DUPLICATE KEY UPDATE', 'call'), ('ts', 'nt', 'notifyClassStudents(class, msg)', 'call'),
    ('ts', 'nt', 'create(regularTeacher) ; create(substitute)', 'call'), ('ts', 's', 'null (success)', 'ret'),
    ('s', 't', 'redirect + "students notified"', 'ret'), ('st', 's', 'GET /timetable?week=...', 'note'),
    ('st', 'ts', 'classWeek(class, date)', 'call'), ('ts', 'st', 'grid: "Substitute: Ms. Mehta"', 'ret')], 'Teacher substitution (Module 3)')

D['seq_grievance'] = seq('seq_grievance', [('s', 'Student', 'actor'), ('gs', 'GrievanceServlet', 'object'), ('sv', 'GrievanceService', 'object'),
    ('gd', 'GrievanceDAO', 'object'), ('db', 'MySQL', 'db'), ('a', 'Administrator', 'actor')], [
    ('s', 'gs', 'POST /grievances/save (anonymous=on)', 'call'), ('gs', 'sv', 'submit(req, student)', 'call'),
    ('sv', 'gd', 'countSubmittedSince(student, 24h)', 'call'), ('sv', 'gd', 'create(g)', 'call'),
    ('gd', 'db', 'INSERT grievances + grievance_updates (tx)', 'call'), ('sv', 'gd', 'notifyRole(ADMIN, "New grievance GRV-0003")', 'call'),
    ('gs', 's', 'redirect + reference number', 'ret'), ('a', 'gs', 'GET /grievances/view?id=3', 'call'),
    ('gs', 'gd', 'findById(3)', 'call'), ('gd', 'db', 'CASE WHEN is_anonymous THEN NULL ELSE name', 'call'),
    ('gs', 'a', 'page shows "Anonymous student"', 'ret'), ('a', 'gs', 'POST /grievances/update (FORWARDED, authority, remark)', 'call'),
    ('gs', 'sv', 'adminUpdate(...)', 'call'), ('sv', 'gd', 'adminUpdate(): SELECT ... FOR UPDATE; UPDATE; INSERT timeline', 'call'),
    ('sv', 's', 'notification "is now Forwarded to ..."', 'ret')], 'Anonymous grievance and administrator action (Module 5)')

D['seq_results'] = seq('seq_results', [('t', 'Teacher', 'actor'), ('rs', 'ResultServlet', 'object'), ('sv', 'ResultService', 'object'),
    ('g', 'GradeUtil', 'object'), ('rd', 'ResultDAO', 'object'), ('st', 'Student', 'actor')], [
    ('t', 'rs', 'POST /results/marks/upload (CSV)', 'call'), ('rs', 'sv', 'importCsv(user, assessment, part)', 'call'),
    ('sv', 'rd', 'findMarksSheet(assessment)', 'call'), ('sv', 'sv', 'parse lines; check roll, range, duplicates', 'call'),
    ('sv', 'g', 'gradeFor(percent(marks, max))', 'call'), ('g', 'sv', '"A2"', 'ret'),
    ('sv', 'rd', 'saveMarks(batch upsert, one transaction)', 'call'), ('rs', 't', 'redirect "Marks saved for 3 students"', 'ret'),
    ('t', 'rs', 'POST /results/publish', 'call'), ('rs', 'sv', 'setPublished(id, true)', 'call'), ('sv', 'rd', 'setPublished(id, true)', 'call'),
    ('sv', 'st', 'notifyClassStudents("Results published")', 'ret'), ('st', 'rs', 'GET /results', 'call'),
    ('rs', 'rd', 'findPublishedForStudent(ownId)', 'call'), ('rs', 'st', 'own marks, %, grade, class avg (read-only)', 'ret')], 'CSV marks upload and publishing (Module 6)')

D['seq_remark_sms'] = seq('seq_remark_sms', [('t', 'Teacher', 'actor'), ('rs', 'RemarkService', 'object'), ('rd', 'RemarkDAO', 'object'),
    ('sd', 'SmsDispatcher\n(thread)', 'object'), ('pd', 'ParentNotif.DAO', 'object'), ('gw', 'SmsGateway', 'object')], [
    ('t', 'rs', 'create(class, students[], type, text, notify)', 'call'), ('rs', 'rs', 'check class, students, text', 'call'),
    ('rs', 'rs', 'normalizePhone(); composeMessage()', 'call'), ('rs', 'rd', 'saveAll(remarks, outbox rows) - one transaction', 'call'),
    ('rs', 'sd', 'triggerNow()', 'call'), ('rs', 't', 'saved; "SMS being sent"', 'ret'),
    ('sd', 'pd', 'claimDue(20): PENDING -> SENDING', 'call'), ('pd', 'sd', 'messages', 'ret'), ('sd', 'gw', 'send(+91..., text)', 'call'),
    ('gw', 'sd', 'SendResult(success, simulated, response)', 'ret'), ('sd', 'pd', 'markSent() or markFailedAttempt()', 'call'),
    ('sd', 'sd', 'every 30 s: retry due messages', 'call')], 'Remark with parent SMS notification (Module 7)')

json.dump({k: v[0] for k, v in D.items()}, open('seq_list.json', 'w'))
