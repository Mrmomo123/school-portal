"""UML: class diagrams, use-case diagrams, activity diagrams, state diagrams."""
import os
from common import *

# ---------- stick-figure actor image for use-case diagrams
ACTOR = os.path.join(FIG, '_actor.png')
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
_f, _a = plt.subplots(figsize=(0.6, 1.0))
_a.add_patch(plt.Circle((0.5, 0.85), 0.12, fill=False, lw=2))
_a.plot([0.5, 0.5], [0.73, 0.38], 'k', lw=2); _a.plot([0.18, 0.82], [0.6, 0.6], 'k', lw=2)
_a.plot([0.5, 0.25], [0.38, 0.05], 'k', lw=2); _a.plot([0.5, 0.75], [0.38, 0.05], 'k', lw=2)
_a.set_xlim(0, 1); _a.set_ylim(0, 1); _a.axis('off'); _a.set_aspect('equal')
_f.savefig(ACTOR, dpi=150, transparent=True); plt.close(_f)

def uclass(name, attrs, methods, stereo='', color='#1f4e79', fill='#eef4fb'):
    a = ''.join(f'<tr><td align="left">{esc(x)}</td></tr>' for x in attrs) or '<tr><td> </td></tr>'
    m = ''.join(f'<tr><td align="left">{esc(x)}</td></tr>' for x in methods) or '<tr><td> </td></tr>'
    st = f'<tr><td><font point-size="8">&laquo;{esc(stereo)}&raquo;</font></td></tr>' if stereo else ''
    return (f'{name} [shape=plain, label=<<table border="1" cellborder="0" cellspacing="0" cellpadding="1" color="{color}" bgcolor="white">'
            f'{st}<tr><td bgcolor="{fill}"><b>{esc(name)}</b></td></tr>'
            f'<tr><td><table border="0" cellborder="0" cellspacing="0" cellpadding="1" sides="t" color="{color}">{a}</table></td></tr>'
            f'<tr><td><table border="0" cellborder="0" cellspacing="0" cellpadding="1">{m}</table></td></tr></table>>];')

# ---------- Domain class diagram (model package)
dom = f'''digraph C {{ rankdir=BT; {HEADER} nodesep=0.3; ranksep=0.55; node [fontsize=8.5];
 {uclass('User', ['- userId : int', '- name : String', '- email : String', '- passwordHash : String', '- phone : String', '- active : boolean'],
         ['+ getRole() : Role  {abstract}', '+ getRoleLabel() : String'], 'abstract')}
 {uclass('Student', ['- rollNumber : String', '- classId : int', '- cr : boolean', '- parentName : String', '- parentPhone : String'], ['+ getRole() : Role'])}
 {uclass('ClassRepresentative', [], ['+ ClassRepresentative()  (cr = true)'])}
 {uclass('Teacher', ['- deptId : Integer', '- deptName : String'], ['+ getRole() : Role'])}
 {uclass('Administrator', [], ['+ getRole() : Role'])}
 {uclass('Role', ['STUDENT', 'TEACHER', 'ADMIN'], ['+ home() : String'], 'enumeration')}
 {uclass('SchoolClass', ['- classId : int', '- className : String', '- section : String', '- teacherId : Integer'], ['+ getDisplayName() : String'])}
 {uclass('Subject', ['- subjectId : int', '- name : String', '- deptId : Integer'], [])}
 {uclass('Note', ['- noteId, classId, subjectId : int', '- title, content : String', '- storedName : String', '- status : String'], ['+ isHasFile() : boolean'])}
 {uclass('Notice', ['- noticeId : int', '- title, content : String', '- category, scope : String', '- expiryDate : Date'], ['+ getAudienceLabel() : String'])}
 {uclass('Doubt', ['- doubtId : int', '- title, description : String', '- status : String', '- meTooCount : int'], ['+ isResolved() : boolean'])}
 {uclass('Grievance', ['- grievanceId : int', '- title, description : String', '- anonymous : boolean', '- status, priority : String'], ['+ getReference() : String', '+ isClosed() : boolean'])}
 {uclass('Assessment', ['- assessmentId : int', '- title, examType : String', '- maxMarks : BigDecimal', '- published : boolean'], ['+ isComplete() : boolean'])}
 {uclass('Result', ['- resultId : int', '- marks : BigDecimal', '- absent : boolean', '- grade : String'], ['+ getPercentage() : Double', '+ isPassed() : boolean'])}
 {uclass('Remark', ['- remarkId : int', '- remarkType : String', '- content : String', '- notifyParent : boolean'], ['+ isDeletable() : boolean'])}
 {uclass('TimetableSlot', ['- slotId : int', '- dayOfWeek : int', '- startTime, endTime : LocalTime', '- changeType : String'], ['+ onDate(d, change)', '+ overlaps(s, e) : boolean'])}
 edge [arrowhead=empty, color="#1f4e79"];
 Student -> User; Teacher -> User; Administrator -> User; ClassRepresentative -> Student;
 edge [arrowhead=none, color="#555555", fontsize=8];
 SchoolClass -> Student [arrowtail=odiamond, dir=back, taillabel="1", headlabel="*"];
 Teacher -> SchoolClass [taillabel="0..1 class teacher", headlabel="*"];
 Result -> Student [taillabel="*", headlabel="1"]; Result -> Assessment [taillabel="*", headlabel="1"];
 Note -> SchoolClass [taillabel="*", headlabel="1"]; Note -> Subject [taillabel="*", headlabel="1"];
 Doubt -> Student [taillabel="*", headlabel="1"]; Grievance -> Student [taillabel="*", headlabel="1"];
 Remark -> Student [taillabel="*", headlabel="1"]; Remark -> Teacher [taillabel="*", headlabel="1"];
 Notice -> SchoolClass [taillabel="*", headlabel="0..1", style=dashed]; TimetableSlot -> SchoolClass [taillabel="*", headlabel="1"];
 Assessment -> Subject [taillabel="*", headlabel="1"]; User -> Role [style=dashed, arrowhead=vee, label="uses"]; }}'''
render('class_domain', dom)

# ---------- Layered class diagram for one module (Module 2) + common infrastructure
lay = f'''digraph C {{ rankdir=TB; {HEADER} nodesep=0.35; ranksep=0.45; node [fontsize=8.5];
 {uclass('HttpServlet', [], ['# doGet(req, res)', '# doPost(req, res)'], 'Jakarta Servlet API', '#555555', '#f0f0f0')}
 {uclass('BaseServlet', [], ['# currentUser(req) : User', '# render(req, res, view)', '# redirect(req, res, path)', '# flash(req, type, msg)', '# intParam(req, name) : Integer'], 'abstract')}
 {uclass('TeacherNotesServlet', ['- noteDAO : NoteDAO', '- noteService : NoteService'], ['# doGet() : list / pending', '# doPost() : upload / review / delete'], 'controller')}
 {uclass('CrNotesServlet', [], ['# doGet()', '# doPost() : upload / withdraw'], 'controller')}
 {uclass('NoteFileServlet', [], ['# doGet() : view / download'], 'controller')}
 {uclass('NoteService', ['- noteDAO', '- assignmentDAO', '- notificationDAO'],
         ['+ upload(req, uploader) : UploadResult', '+ review(id, teacher, approve, comment) : String', '+ canView(user, note) : boolean', '+ delete(note)'], 'service')}
 {uclass('NoteDAO', [], ['+ create(n) : int', '+ findById(id) : Note', '+ findApprovedByClass(c, s) : List', '+ findPendingForTeacher(t) : List', '+ review(id, status, by, comment) : boolean', '+ delete(id)'], 'DAO')}
 {uclass('AssignmentDAO', [], ['+ teaches(t, c, s) : boolean', '+ hasClass(t, c) : boolean', '+ findSubjectsForClass(c) : List'], 'DAO')}
 {uclass('NotificationDAO', [], ['+ create(user, msg, link)', '+ notifyClassStudents(...)', '+ countUnread(user) : int'], 'DAO')}
 {uclass('FileStorage', ['+ MAX_SIZE : long', '+ ALLOWED : Set'], ['+ validate(part) : String', '+ save(part) : String', '+ resolve(name) : Path'], 'utility')}
 {uclass('DBConnection', [], ['+ getConnection() : Connection'], 'utility')}
 {uclass('Note', [], [], 'entity')}
 edge [arrowhead=empty, color="#1f4e79"]; BaseServlet -> HttpServlet; TeacherNotesServlet -> BaseServlet; CrNotesServlet -> BaseServlet; NoteFileServlet -> BaseServlet;
 edge [arrowhead=vee, style=dashed, color="#555555"];
 TeacherNotesServlet -> NoteService; CrNotesServlet -> NoteService; NoteFileServlet -> NoteService; TeacherNotesServlet -> NoteDAO;
 NoteService -> NoteDAO; NoteService -> AssignmentDAO; NoteService -> NotificationDAO; NoteService -> FileStorage;
 NoteDAO -> DBConnection; AssignmentDAO -> DBConnection; NotificationDAO -> DBConnection; NoteDAO -> Note [label="creates"]; }}'''
render('class_layers', lay)

# ---------- SMS (strategy pattern) class diagram
sms = f'''digraph C {{ rankdir=TB; {HEADER} nodesep=0.4; ranksep=0.5; node [fontsize=8.5];
 {uclass('SmsGateway', [], ['+ send(phone, message) : SendResult', '+ fromConfig(cfg) : SmsGateway  {static}'], 'interface')}
 {uclass('LogSmsGateway', [], ['+ send(...)  -> simulated'])}
 {uclass('HttpSmsGateway', ['- url, method, params', '- authHeader, authValue'], ['+ send(...)  -> HTTP API'])}
 {uclass('SmsConfig', [], ['+ get(key, default) : String', '+ provider() : String'])}
 {uclass('SmsDispatcher', ['- executor : ScheduledExecutorService', '- gateway : SmsGateway'], ['+ start()  {static}', '+ stop()  {static}', '+ triggerNow()  {static}', '~ processDue()  {static}'])}
 {uclass('ParentNotificationDAO', ['+ MAX_ATTEMPTS = 3'], ['+ claimDue(n) : List', '+ markSent(...)', '+ markFailedAttempt(...)', '+ retry(id)'], 'DAO')}
 {uclass('RemarkService', [], ['+ create(teacher, class, students, ...)', '+ normalizePhone(raw) : String  {static}'], 'service')}
 {uclass('AppLifecycleListener', [], ['+ contextInitialized(e)', '+ contextDestroyed(e)'], 'WebListener')}
 edge [arrowhead=empty, style=dashed, color="#1f4e79"]; LogSmsGateway -> SmsGateway; HttpSmsGateway -> SmsGateway;
 edge [arrowhead=vee, style=dashed, color="#555555"]; SmsDispatcher -> SmsGateway; SmsDispatcher -> ParentNotificationDAO; SmsGateway -> SmsConfig [label="reads"];
 HttpSmsGateway -> SmsConfig; RemarkService -> SmsDispatcher [label="triggerNow()"]; AppLifecycleListener -> SmsDispatcher [label="start / stop"]; }}'''
render('class_sms', sms)

# ---------- Use-case diagrams
def usecase(name, actors_left, actors_right, cases, links, title, extra=''):
    acts = ''.join(f'{a} [shape=none, image="{ACTOR}", labelloc=b, height=1.0, width=0.6, imagescale=true, label="{l}"];' for a, l in actors_left + actors_right)
    ucs = ''.join(f'{u} [shape=ellipse, style=filled, fillcolor="#eef4fb", color="#1f4e79", fontsize=9, label="{l.replace(chr(34), chr(92)+chr(34))}"];' for u, l in cases)
    ed = ''.join(f'{a} -> {b} [arrowhead=none];' for a, b in links)
    L = ' '.join(a for a, _ in actors_left); R = ' '.join(a for a, _ in actors_right)
    render(name, f'''digraph U {{ rankdir=LR; {HEADER} nodesep=0.12; ranksep=0.9; newrank=true;
      {acts} subgraph cluster_sys {{ label="{title}"; style=rounded; color="#555555"; fontsize=11; {ucs} }}
      {{rank=same; {L}}} {('{rank=same; ' + R + '}') if R else ''} {ed} {extra} }}''')

usecase('usecase_student', [('stu', 'Student'), ('cr', 'Class\\nRepresentative')], [('tea', 'Teacher')], [
    ('u1', 'Log in / log out'), ('u2', 'View & download\\napproved notes'), ('u3', 'View timetable\\nwith changes'), ('u4', 'View notices'),
    ('u5', 'Ask doubt / reply /\\nsay "me too"'), ('u6', 'Submit grievance\\n(optionally anonymous)'), ('u7', 'Track / withdraw\\ngrievance'),
    ('u8', 'View own results\\n(read-only)'), ('u9', 'Read diary remarks'), ('u10', 'View notifications'), ('u11', 'Change password'),
    ('u12', 'Upload class notes\\n(pending approval)'), ('u13', 'Approve / reject\\nCR notes')],
    [('stu', x) for x in ['u1', 'u2', 'u3', 'u4', 'u5', 'u6', 'u7', 'u8', 'u9', 'u10', 'u11']] + [('cr', 'u12'), ('u12', 'u13'), ('u13', 'tea')],
    'Student-Centric School Communication System - Student / CR',
    'cr -> stu [arrowhead=empty, color="#1f4e79", constraint=false, label="is a"]; u12 -> u13 [style=dashed, arrowhead=vee, label="<<include>>", fontsize=8];')

usecase('usecase_teacher', [('tea', 'Teacher')], [('par', 'Parent\\n(SMS)')], [
    ('t1', 'Upload notes\\n(published)'), ('t2', 'Approve / reject\\nCR notes'), ('t3', 'Post class /\\nsubject notice'), ('t4', 'View my schedule'),
    ('t5', 'Record substitution /\\ncancellation / room change'), ('t6', 'Edit weekly timetable\\n(class teacher)'), ('t7', 'Answer student doubts /\\naccept answer'),
    ('t8', 'Create assessment &\\nenter marks / CSV'), ('t9', 'Publish results'), ('t10', 'Write remark'), ('t11', 'Notify parent\\nby SMS')],
    [('tea', f't{i}') for i in range(1, 11)] + [('t11', 'par')],
    'Student-Centric School Communication System - Teacher',
    't10 -> t11 [style=dashed, arrowhead=vee, label="<<extend>>", fontsize=8];')

usecase('usecase_admin', [('adm', 'Administrator')], [('gw', 'SMS gateway\\n(external system)')], [
    ('a1', 'Manage user accounts\\n& roles (CR flag)'), ('a2', 'Activate / deactivate /\\nreset password'), ('a3', 'Manage teaching\\nassignments'),
    ('a4', 'Edit any class\\ntimetable'), ('a5', 'Publish school-wide\\nnotices'), ('a6', 'Review, route & resolve\\ngrievances'), ('a7', 'View grievance report'),
    ('a8', 'Monitor / delete notes,\\ndoubts, remarks'), ('a9', 'Enter results for\\nany class'), ('a10', 'View SMS delivery log\\n& retry failed'), ('a11', 'Send pending SMS\\n(background)')],
    [('adm', f'a{i}') for i in range(1, 11)] + [('a11', 'gw')],
    'Student-Centric School Communication System - Administrator',
    'a10 -> a11 [style=dashed, arrowhead=vee, label="<<include>>", fontsize=8];')

# ---------- Activity diagrams (swimlanes as clusters)
ACTS = 'node [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79", fontsize=9];'
START = 's [shape=circle, label="", style=filled, fillcolor=black, width=0.22];'
END = 'e [shape=doublecircle, label="", style=filled, fillcolor=black, width=0.16];'
DEC = 'shape=diamond, style=filled, fillcolor="#fff6ea", color="#ef6c00", fontsize=8.5'
render('activity_notes', f'''digraph A {{ rankdir=TB; {HEADER} {ACTS} newrank=true; ranksep=0.35;
 subgraph cluster_cr {{ label="Class Representative"; style=filled; fillcolor="#fafafa"; color="#999999"; {START}
   a1 [label="Open Upload Notes"]; a2 [label="Choose subject, enter title,\\ntext and/or file"]; a3 [label="Submit"]; a9 [label="Read notification;\\nsee status & comment"]; }}
 subgraph cluster_sys {{ label="System"; style=filled; fillcolor="#fafafa"; color="#999999";
   v [{DEC}, label="Valid? (subject of class,\\nfile type, size, content)"]; err [label="Show error,\\nkeep form values", fillcolor="#fdecec", color="#c62828"];
   b1 [label="Store file with random name;\\nsave note status = PENDING"]; b2 [label="Notify subject teacher /\\nclass teacher"];
   c1 [label="Set APPROVED + reviewer"]; c2 [label="Set REJECTED + reason"]; c3 [label="Notify CR"]; c4 [label="Visible to all students\\nof the class"]; {END} }}
 subgraph cluster_t {{ label="Teacher"; style=filled; fillcolor="#fafafa"; color="#999999";
   t1 [label="Open Pending Approvals"]; t2 [label="Read notes / download file"]; d [{DEC}, label="Approve?"]; t3 [label="Enter reason"]; }}
 s -> a1 -> a2 -> a3 -> v; v -> err [label="no"]; err -> a2; v -> b1 [label="yes"]; b1 -> b2 -> t1 -> t2 -> d;
 d -> c1 [label="yes"]; d -> t3 [label="no"]; t3 -> c2; c1 -> c3; c2 -> c3; c3 -> a9; c1 -> c4 -> e; a9 -> e; }}''')

render('activity_grievance', f'''digraph A {{ rankdir=TB; {HEADER} {ACTS} newrank=true; ranksep=0.35;
 subgraph cluster_s {{ label="Student"; style=filled; fillcolor="#fafafa"; color="#999999"; {START}
   a1 [label="Fill title, description,\\ncategory, photo"]; an [{DEC}, label="Anonymous?"]; a2 [label="Tick 'submit anonymously'"]; a3 [label="Submit"];
   a4 [label="Receive reference GRV-nnnn"]; a5 [label="Track timeline,\\nadd follow-up comments"]; w [{DEC}, label="Withdraw?\\n(only while\\nSubmitted / Under Review)"]; }}
 subgraph cluster_sys {{ label="System"; style=filled; fillcolor="#fafafa"; color="#999999";
   l [{DEC}, label="Under 5 in\\nlast 24 h?"]; b1 [label="Save SUBMITTED + timeline entry"]; b2 [label="Notify administrator(s)\\n(no student name)"];
   b3 [label="Record update in timeline;\\nnotify student"]; b4 [label="Status = WITHDRAWN"]; {END} }}
 subgraph cluster_a {{ label="Administrator"; style=filled; fillcolor="#fafafa"; color="#999999";
   c1 [label="Open grievance\\n(name hidden if anonymous)"]; c2 [label="Set status UNDER_REVIEW,\\npriority"]; f [{DEC}, label="Needs another\\nauthority?"];
   c3 [label="Forward to authority\\n+ remark"]; c4 [label="Resolve / reject\\n+ remark (required)"]; }}
 s -> a1 -> an; an -> a2 [label="yes"]; an -> a3 [label="no"]; a2 -> a3 -> l; l -> b1 [label="yes"]; l -> a1 [label="no: limit message"];
 b1 -> b2 -> a4 -> a5 -> w; w -> b4 [label="yes"]; b4 -> e; w -> c1 [label="no"]; b2 -> c1 [style=dashed];
 c1 -> c2 -> b3; c2 -> f; f -> c3 [label="yes"]; f -> c4 [label="no"]; c3 -> b3; c3 -> c4 [label="after action"]; c4 -> b3; c4 -> e; }}''')

render('activity_results', f'''digraph A {{ rankdir=TB; {HEADER} {ACTS} ranksep=0.32;
 {START} a1 [label="Teacher creates assessment\\n(class-subject taught, type, date, max marks)"];
 a2 [{DEC}, label="Entry method?"]; a3 [label="Type marks / absent /\\nremark in grid"]; a4 [label="Upload CSV\\n(roll,marks,remark)"];
 v [{DEC}, label="All rows valid?\\n(0..max, 1 decimal,\\nroll in class, no duplicates)"]; err [label="List errors by roll / line;\\nnothing saved", fillcolor="#fdecec", color="#c62828"];
 g [label="Compute % and grade\\n(A1 ... E); save in one transaction"]; p [{DEC}, label="Already\\npublished?"];
 n1 [label="Notify students whose\\nmarks changed"]; pub [label="Teacher clicks Publish"]; n2 [label="published = TRUE;\\nnotify whole class"];
 sv [label="Student views own results\\n(subject-wise, %, grade, class avg)"]; {END}
 s -> a1 -> a2; a2 -> a3 [label="grid"]; a2 -> a4 [label="CSV"]; a3 -> v; a4 -> v; v -> err [label="no"]; err -> a2;
 v -> g [label="yes"]; g -> p; p -> n1 [label="yes"]; p -> pub [label="no (draft)"]; pub -> n2 -> sv; n1 -> sv -> e; }}''')

render('activity_remark_sms', f'''digraph A {{ rankdir=TB; {HEADER} {ACTS} ranksep=0.32;
 {START} a1 [label="Teacher selects class and students"]; a2 [label="Type, subject, remark,\\n'notify parent' ticked"];
 v [{DEC}, label="Teacher teaches class,\\nstudents in class,\\ntext <= 500?"]; err [label="Error message", fillcolor="#fdecec", color="#c62828"];
 b [label="For each student: save remark;\\ncompose parent message"]; ph [{DEC}, label="Valid parent\\nphone?"];
 q1 [label="Outbox row PENDING"]; q2 [label="Outbox row SKIPPED\\n(teacher informed)"]; t [label="Commit transaction;\\ntrigger dispatcher"];
 d1 [label="Dispatcher (background):\\nclaim due rows (PENDING -> SENDING)"]; d2 [label="gateway.send(phone, text)"];
 ok [{DEC}, label="Success?"]; s1 [label="SENT (+ simulated flag)"]; at [{DEC}, label="attempts < 3?"];
 r1 [label="PENDING, retry after\\n1 min / 5 min"]; f1 [label="FAILED (admin can retry)"]; {END}
 s -> a1 -> a2 -> v; v -> err [label="no"]; err -> a2; v -> b [label="yes"]; b -> ph; ph -> q1 [label="yes"]; ph -> q2 [label="no"];
 q1 -> t; q2 -> t; t -> d1 -> d2 -> ok; ok -> s1 [label="yes"]; ok -> at [label="no"]; at -> r1 [label="yes"]; at -> f1 [label="no"];
 r1 -> d1 [style=dashed]; s1 -> e; f1 -> e; }}''')

# ---------- State diagrams
def state(name, states, trans, initial, finals=()):
    nodes = ''.join(f'{k} [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79", label="{v}"];' for k, v in states)
    fin = ''.join(f'{f} -> end_ [arrowhead=vee];' for f in finals)
    ed = ''.join(f'{a} -> {b} [label="{l}", fontsize=8.5];' for a, b, l in trans)
    render(name, f'''digraph S {{ rankdir=LR; {HEADER} nodesep=0.4; ranksep=0.7;
      init_ [shape=circle, label="", style=filled, fillcolor=black, width=0.2]; end_ [shape=doublecircle, label="", style=filled, fillcolor=black, width=0.14];
      {nodes} init_ -> {initial}; {ed} {fin} }}''')

state('state_note', [('P', 'PENDING'), ('A', 'APPROVED'), ('R', 'REJECTED'), ('X', 'Deleted / withdrawn')],
      [('P', 'A', 'teacher approves'), ('P', 'R', 'teacher rejects\\n(reason)'), ('P', 'X', 'CR withdraws'), ('R', 'X', 'CR withdraws'),
       ('A', 'X', 'teacher / admin deletes')], 'P', ['X'])
state('state_grievance', [('S', 'SUBMITTED'), ('U', 'UNDER_REVIEW'), ('F', 'FORWARDED\\n(routed_to set)'), ('R', 'RESOLVED'), ('J', 'REJECTED'), ('W', 'WITHDRAWN')],
      [('S', 'U', 'admin reviews'), ('S', 'F', 'admin forwards'), ('U', 'F', 'forward + remark'), ('F', 'R', 'resolve + remark'), ('U', 'R', 'resolve + remark'),
       ('U', 'J', 'reject + remark'), ('S', 'J', 'reject + remark'), ('S', 'W', 'student withdraws'), ('U', 'W', 'student withdraws'), ('R', 'U', 'admin reopens'), ('J', 'U', 'admin reopens')],
      'S', ['R', 'J', 'W'])
state('state_doubt', [('O', 'OPEN'), ('R', 'RESOLVED\\n(accepted answer\\noptional)'), ('X', 'Deleted')],
      [('O', 'R', 'accept answer /\\nmark resolved'), ('R', 'O', 'reopen\\n(clears accepted)'), ('O', 'X', 'author (no replies) /\\nteacher / admin'), ('R', 'X', 'teacher / admin')], 'O', ['X'])
state('state_sms', [('P', 'PENDING'), ('S', 'SENDING'), ('OK', 'SENT'), ('F', 'FAILED'), ('K', 'SKIPPED')],
      [('P', 'S', 'dispatcher claims\\n(attempts + 1)'), ('S', 'OK', 'gateway success'), ('S', 'P', 'error and\\nattempts < 3\\n(back-off)'), ('S', 'F', 'error and\\nattempts = 3'),
       ('F', 'P', 'admin retry'), ('P', 'K', 'remark deleted')], 'P', ['OK', 'K'])
state('state_assessment', [('D', 'DRAFT\\n(not visible)'), ('P', 'PUBLISHED\\n(read-only for students)'), ('X', 'Deleted')],
      [('D', 'D', 'enter / correct marks'), ('D', 'P', 'publish\\n(needs >= 1 mark)'), ('P', 'D', 'hide from students'), ('P', 'P', 'correct marks\\n(student notified)'),
       ('D', 'X', 'delete'), ('P', 'X', 'delete')], 'D', ['X'])
state('state_account', [('A', 'ACTIVE'), ('I', 'INACTIVE'), ('L', 'Login blocked\\nfor session')],
      [('A', 'I', 'admin deactivates\\n(live session ends)'), ('I', 'A', 'admin activates'), ('A', 'L', '5 failed logins'), ('L', 'A', 'new browser session')], 'A')
print('uml ok')
