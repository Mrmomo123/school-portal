"""Data Flow Diagrams: context (level 0), level 1, level 2 per module (Yourdon/DeMarco notation)."""
from common import *

ENT = 'shape=box, style=filled, fillcolor="#f0f0f0", color="#333333", penwidth=1.2'
PROC = 'shape=circle, style=filled, fillcolor="#eef4fb", color="#1f4e79", fixedsize=true, width=1.35, fontsize=9'
STORE = 'shape=record, style=filled, fillcolor="#fffbe6", color="#8a6d00", fontsize=9'

def ent(i, l): return f'{i} [{ENT}, label="{l}"];'
def proc(i, l, w=1.35): return f'{i} [{PROC}, width={w}, label="{l}"];'
def store(i, code, l): return f'{i} [{STORE}, label="{code}|{l}"];'
def dfd(name, rankdir, body):
    render(name, f'digraph G {{ rankdir={rankdir}; {HEADER} nodesep=0.35; ranksep=0.6; {body} }}')

# ---------------- Level 0 (context diagram)
dfd('dfd0', 'LR', f'''
 {ent('stu', 'Student')} {ent('cr', 'Class\\nRepresentative')} {ent('tea', 'Teacher')} {ent('adm', 'Administrator')} {ent('par', 'Parent\\n(via SMS gateway)')}
 sys [shape=circle, style=filled, fillcolor="#1f4e79", fontcolor=white, fixedsize=true, width=2.4, fontsize=10,
      label="0\\nStudent-Centric School\\nCommunication &\\nAcademic Support\\nSystem"];
 stu -> sys [label="login, doubts, replies,\\ngrievances, note requests"];
 sys -> stu [label="notes, timetable, notices,\\nresults, remarks, notifications"];
 cr -> sys [label="class notes for approval"]; sys -> cr [label="approval / rejection status"];
 tea -> sys [label="notes, approvals, notices, timetable changes,\\nmarks, remarks, doubt answers"];
 sys -> tea [label="pending approvals, doubts,\\nschedule, notifications"];
 adm -> sys [label="users, assignments, timetable,\\nschool notices, grievance actions"];
 sys -> adm [label="grievance reports, SMS log,\\nmonitoring data"];
 sys -> par [label="remark SMS"];
 {{rank=same; stu; cr}} {{rank=same; tea; adm}}''')

# ---------------- Level 1
dfd('dfd1', 'LR', f'''
 {ent('stu', 'Student / CR')} {ent('tea', 'Teacher')} {ent('adm', 'Administrator')} {ent('par', 'Parent (SMS)')}
 {proc('p1', '1.0\\nAuthenticate &\\nmanage users')} {proc('p2', '2.0\\nManage\\nacademic notes')} {proc('p3', '3.0\\nManage timetable\\n& notices')}
 {proc('p4', '4.0\\nManage doubt\\ndiscussion')} {proc('p5', '5.0\\nRedress\\ngrievances')} {proc('p6', '6.0\\nManage\\nresults')} {proc('p7', '7.0\\nRecord remarks &\\nnotify parents')}
 {store('d1', 'D1', 'users / students / teachers')} {store('d2', 'D2', 'notes')} {store('d3', 'D3', 'timetable / changes / notices')}
 {store('d4', 'D4', 'doubts / replies')} {store('d5', 'D5', 'grievances / updates')} {store('d6', 'D6', 'assessments / results')}
 {store('d7', 'D7', 'remarks / parent_notifications')} {store('d8', 'D8', 'notifications')}
 stu -> p1 [label="credentials"]; tea -> p1; adm -> p1 [label="user details"]; p1 -> d1 [dir=both];
 stu -> p2 [label="CR upload / request"]; tea -> p2 [label="upload, approve"]; p2 -> d2 [dir=both]; p2 -> stu [label="approved notes"];
 tea -> p3 [label="changes, notices"]; adm -> p3 [label="timetable, notices"]; p3 -> d3 [dir=both]; p3 -> stu [label="timetable, notices"];
 stu -> p4 [label="doubt, reply"]; tea -> p4 [label="answer"]; p4 -> d4 [dir=both];
 stu -> p5 [label="grievance"]; adm -> p5 [label="status, routing"]; p5 -> d5 [dir=both]; p5 -> stu [label="status updates"];
 tea -> p6 [label="marks, publish"]; p6 -> d6 [dir=both]; p6 -> stu [label="own results (read-only)"];
 tea -> p7 [label="remark"]; p7 -> d7 [dir=both]; p7 -> par [label="SMS"]; p7 -> stu [label="diary"];
 {{p2 p3 p4 p5 p6 p7}} -> d8 [style=dashed, color="#888888"];
 p1 -> d1 [style=invis]; ''')

# ---------------- Level 2 per module
L2 = {
 'dfd2_m1_auth': ('TB', f'''
 {ent('u', 'User')} {ent('adm', 'Administrator')}
 {proc('a1', '1.1\\nValidate\\ncredentials')} {proc('a2', '1.2\\nCreate session\\n& identify role')} {proc('a3', '1.3\\nCheck access\\n(each request)')}
 {proc('a4', '1.4\\nManage user\\naccounts')} {proc('a5', '1.5\\nChange\\npassword')}
 {store('d1', 'D1', 'users')} {store('d1b', 'D1', 'students / teachers')}
 u -> a1 [label="e-mail, password"]; d1 -> a1 [label="password hash"]; a1 -> u [label="error"];
 a1 -> a2 [label="valid user"]; a2 -> d1 [label="last_login"]; a2 -> u [label="role dashboard"];
 u -> a3 [label="request"]; d1 -> a3 [label="active, role"]; a3 -> u [label="page / 403"];
 adm -> a4 [label="user details, role, CR flag"]; a4 -> d1; a4 -> d1b;
 u -> a5 [label="old + new password"]; a5 -> d1 [label="new hash"]; '''),
 'dfd2_m2_notes': ('TB', f'''
 {ent('cr', 'Class\\nRepresentative')} {ent('tea', 'Teacher')} {ent('stu', 'Student')}
 {proc('b1', '2.1\\nSubmit notes\\nrequest')} {proc('b2', '2.2\\nUpload notes\\n(pending)')} {proc('b3', '2.3\\nApprove or\\nreject notes')} {proc('b4', '2.4\\nView /\\ndownload')}
 {store('d2', 'D2', 'notes')} {store('df', 'F', 'upload folder')} {store('d8', 'D8', 'notifications')} {store('da', 'D1', 'teacher_assignments')}
 stu -> b1 [label="class, subject"]; b1 -> b4;
 cr -> b2 [label="title, text, file"]; b2 -> df [label="file"]; b2 -> d2 [label="status = PENDING"]; da -> b2 [label="approver"]; b2 -> d8 [label="alert teacher"];
 tea -> b2 [label="teacher upload\\n(APPROVED)"];
 tea -> b3 [label="decision, comment"]; d2 -> b3 [label="pending notes"]; b3 -> d2 [label="APPROVED / REJECTED"]; b3 -> d8 [label="notify CR"];
 d2 -> b4 [label="approved notes of class"]; df -> b4; b4 -> stu [label="notes, file"]; '''),
 'dfd2_m3_timetable': ('TB', f'''
 {ent('adm', 'Administrator /\\nClass teacher')} {ent('tea', 'Teacher')} {ent('stu', 'Student')}
 {proc('c1', '3.1\\nMaintain weekly\\ntimetable')} {proc('c2', '3.2\\nRecord one-day\\nchange')} {proc('c3', '3.3\\nBuild week\\nview')}
 {proc('c4', '3.4\\nPublish\\nnotice')} {proc('c5', '3.5\\nSelect relevant\\nnotices')}
 {store('d3a', 'D3', 'timetable')} {store('d3b', 'D3', 'timetable_changes')} {store('d3c', 'D3', 'notices')} {store('d8', 'D8', 'notifications')}
 adm -> c1 [label="day, time, subject, room"]; c1 -> d3a [label="clash-free slot"];
 tea -> c2 [label="substitute / cancel / room"]; d3a -> c2; c2 -> d3b; c2 -> d8 [label="class + teachers"];
 d3a -> c3; d3b -> c3; c3 -> stu [label="week grid with changes"]; c3 -> tea [label="my schedule"];
 adm -> c4 [label="school-wide"]; tea -> c4 [label="class / subject"]; c4 -> d3c; c4 -> d8;
 d3c -> c5; c5 -> stu [label="school + own class,\\nnot expired"]; '''),
 'dfd2_m4_doubts': ('TB', f'''
 {ent('stu', 'Student')} {ent('tea', 'Teacher of class')}
 {proc('e1', '4.1\\nPost doubt')} {proc('e2', '4.2\\nSearch / list\\ndoubts')} {proc('e3', '4.3\\nReply')} {proc('e4', '4.4\\nAccept answer\\n/ resolve')} {proc('e5', '4.5\\nMe too')}
 {store('d4a', 'D4', 'doubts')} {store('d4b', 'D4', 'doubt_replies')} {store('d4c', 'D4', 'doubt_upvotes')} {store('d8', 'D8', 'notifications')}
 stu -> e1 [label="subject, question, file"]; e1 -> d4a [label="tagged class + subject"]; e1 -> d8 [label="subject teacher"];
 stu -> e2 [label="keyword, filters"]; tea -> e2; d4a -> e2; e2 -> stu [label="class doubts only"];
 stu -> e3 [label="reply"]; tea -> e3 [label="answer"]; e3 -> d4b; e3 -> d8 [label="author + followers"];
 stu -> e4 [label="author"]; tea -> e4; e4 -> d4b [label="is_accepted"]; e4 -> d4a [label="RESOLVED"];
 stu -> e5; e5 -> d4c; '''),
 'dfd2_m5_grievance': ('TB', f'''
 {ent('stu', 'Student')} {ent('adm', 'Administrator')} {ent('auth', 'Authority\\n(Principal, Maintenance...)')}
 {proc('g1', '5.1\\nSubmit\\ngrievance')} {proc('g2', '5.2\\nMask identity\\nif anonymous')} {proc('g3', '5.3\\nReview, route\\n& update')} {proc('g4', '5.4\\nTrack status\\n/ withdraw')} {proc('g5', '5.5\\nGenerate\\nreport')}
 {store('d5a', 'D5', 'grievances')} {store('d5b', 'D5', 'grievance_updates')} {store('d8', 'D8', 'notifications')}
 stu -> g1 [label="title, description,\\ncategory, anonymous flag"]; g1 -> d5a [label="SUBMITTED"]; g1 -> d5b; g1 -> d8 [label="alert admin\\n(no name)"];
 d5a -> g2; g2 -> g3 [label="grievance\\n(identity hidden)"]; adm -> g3 [label="status, priority,\\nauthority, remark"];
 g3 -> d5a; g3 -> d5b [label="timeline"]; g3 -> auth [label="forwarded"]; g3 -> d8 [label="notify student"];
 stu -> g4; d5a -> g4; d5b -> g4; g4 -> stu [label="status + timeline"];
 d5a -> g5; g5 -> adm [label="category x status,\\navg. days"]; '''),
 'dfd2_m6_results': ('TB', f'''
 {ent('tea', 'Teacher /\\nAdministrator')} {ent('stu', 'Student')}
 {proc('f1', '6.1\\nCreate\\nassessment')} {proc('f2', '6.2\\nEnter marks /\\nimport CSV')} {proc('f3', '6.3\\nCalculate\\ngrade')} {proc('f4', '6.4\\nPublish')} {proc('f5', '6.5\\nShow own\\nresults')}
 {store('d6a', 'D6', 'assessments')} {store('d6b', 'D6', 'results')} {store('d8', 'D8', 'notifications')}
 tea -> f1 [label="class, subject, type,\\ndate, max marks"]; f1 -> d6a;
 tea -> f2 [label="marks grid / CSV"]; f2 -> f3 [label="valid marks"]; f3 -> d6b [label="marks + grade"];
 tea -> f4; f4 -> d6a [label="published = TRUE"]; f4 -> d8 [label="class notified"];
 d6a -> f5; d6b -> f5; f5 -> stu [label="own marks, %, grade,\\nclass avg (read-only)"]; '''),
 'dfd2_m7_remarks': ('TB', f'''
 {ent('tea', 'Teacher')} {ent('stu', 'Student')} {ent('gw', 'SMS gateway')} {ent('par', 'Parent')} {ent('adm', 'Administrator')}
 {proc('r1', '7.1\\nRecord\\nremark')} {proc('r2', '7.2\\nCompose parent\\nmessage')} {proc('r3', '7.3\\nDispatch SMS\\n(background)')} {proc('r4', '7.4\\nShow diary')} {proc('r5', '7.5\\nDelivery log\\n& retry')}
 {store('d7a', 'D7', 'remarks')} {store('d7b', 'D7', 'parent_notifications (outbox)')} {store('d1', 'D1', 'students (parent phone)')}
 tea -> r1 [label="students, type, subject,\\ntext, notify flag"]; r1 -> d7a; r1 -> r2; d1 -> r2 [label="parent phone"]; r2 -> d7b [label="PENDING / SKIPPED"];
 d7b -> r3 [label="due messages"]; r3 -> gw [label="number + text"]; gw -> r3 [label="response"]; r3 -> d7b [label="SENT / retry / FAILED"]; gw -> par [label="SMS"];
 d7a -> r4; r4 -> stu [label="remarks, SMS status"]; r4 -> d7a [label="seen_at"];
 d7b -> r5; adm -> r5 [label="retry"]; r5 -> adm [label="log"]; r5 -> d7b; '''),
}
for name, (rd, body) in L2.items():
    dfd(name, rd, body)
print('dfd ok')
