"""Process model, architecture, deployment, modules, navigation and control-flow diagrams."""
from common import *

# ---- Incremental (iterative) process model used for the project
inc = f'''digraph G {{ rankdir=LR; {HEADER} node [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79"];
  req [label="Requirements\\nanalysis (SRS)"]; des [label="Overall system design\\n(architecture, DB, UI)"];
  subgraph cluster_inc {{ label="Increments (one module at a time)"; style=dashed; color="#888888";
    i1 [label="Increment 1\\nAuthentication &\\nRole Management"]; i2 [label="Increment 2\\nAcademic Notes"];
    i3 [label="Increment 3\\nTimetable & Notices"]; i4 [label="Increment 4\\nDoubt Discussion"];
    i5 [label="Increment 5\\nGrievance Redressal"]; i6 [label="Increment 6\\nResult Viewing"];
    i7 [label="Increment 7\\nRemarks & Parent SMS"]; }}
  cyc [shape=record, style="filled", fillcolor="#fff6ea", color="#ef6c00", label="{{Each increment|design detail|code|unit + system test|regression test of earlier modules}}"];
  fin [label="Integration, security\\n& system testing"]; doc [label="Documentation\\n& deployment"];
  req -> des -> i1 -> i2 -> i3 -> i4 -> i5 -> i6 -> i7 -> fin -> doc;
  i4 -> cyc [style=dotted, arrowhead=none]; }}'''
render('incremental_model', inc)

# ---- Layered architecture (MVC)
arch = f'''digraph G {{ rankdir=TB; {HEADER} node [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79", width=3.2];
  browser [label="Web browser (HTML, CSS)\\nStudent | CR | Teacher | Administrator", fillcolor="#f0f0f0"];
  subgraph cluster_tomcat {{ label="Apache Tomcat 10.1  (Java web container)"; style="rounded"; color="#555555";
    filters [label="Filters: EncodingFilter -> AuthFilter (login + roles) -> CsrfFilter"];
    view [label="View: JSP pages + JSTL  (WEB-INF/views)"];
    ctrl [label="Controller: Servlets  (com.scs.controller)"];
    svc [label="Service layer: business rules  (com.scs.service)"];
    dao [label="DAO layer: JDBC + PreparedStatement  (com.scs.dao)"];
    model [label="Model: JavaBeans  (com.scs.model)", fillcolor="#f7f7f7"];
    sms [label="SmsDispatcher (background thread)\\n+ SmsGateway (log | http)", fillcolor="#fff6ea", color="#ef6c00"];
    files [label="FileStorage\\n(uploads outside web root)", fillcolor="#f7f7f7"];
  }}
  db [shape=cylinder, label="MySQL 8  (school_portal)\\n21 tables, user scs_app", fillcolor="#e8f5e9", color="#2e7d32"];
  gw [label="SMS gateway (HTTP API)\\n-> parent's mobile phone", fillcolor="#f0f0f0"];
  browser -> filters [label=" HTTP request"]; filters -> ctrl; ctrl -> svc; svc -> dao; dao -> db [label=" JDBC"];
  ctrl -> view [label=" forward"]; view -> browser [label=" HTML response", style=dashed, constraint=false];
  svc -> files; svc -> sms [label=" trigger", style=dashed]; sms -> dao [label=" outbox", constraint=false]; sms -> gw [label=" HTTPS"];
  model -> ctrl [style=dotted, arrowhead=none, constraint=false]; model -> dao [style=dotted, arrowhead=none, constraint=false]; }}'''
render('architecture', arch)

# ---- Deployment diagram
dep = f'''digraph G {{ rankdir=LR; {HEADER} node [shape=box3d, style=filled, fillcolor="#eef4fb", color="#1f4e79"];
  pc [label="Client PC / mobile\\n<<device>>\\nWeb browser"];
  srv [label="School server <<device>>\\nWindows / Linux, JDK 17+\\nApache Tomcat 10.1\\nschool-portal.war\\nupload folder"];
  dbs [label="Database server <<device>>\\nMySQL 8 / MariaDB\\nschool_portal"];
  smsg [label="SMS provider <<external>>\\nHTTP API", fillcolor="#fff6ea", color="#ef6c00"];
  phone [label="Parent's phone\\n<<device>>", fillcolor="#f0f0f0"];
  pc -> srv [label="HTTP(S) :8080", dir=both]; srv -> dbs [label="JDBC :3306", dir=both]; srv -> smsg [label="HTTPS"]; smsg -> phone [label="SMS"]; }}'''
render('deployment', dep)

# ---- Module hierarchy (modularisation)
mods = f'''digraph G {{ rankdir=TB; {HEADER} node [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79", fontsize=9];
  root [label="Student-Centric School Communication\\nand Academic Support System", fillcolor="#1f4e79", fontcolor="white", fontsize=11];
  m1 [label="1. Authentication &\\nRole Management"]; m2 [label="2. Academic Notes\\nManagement"]; m3 [label="3. Timetable &\\nNotice Management"];
  m4 [label="4. Doubt\\nDiscussion"]; m5 [label="5. Grievance\\nRedressal"]; m6 [label="6. Result Viewing\\n(Read-Only)"]; m7 [label="7. Remarks &\\nNotification"];
  common [label="Common services: DBConnection, PasswordUtil, Validator, FileStorage,\\nNotifications, AuthFilter, CsrfFilter, error pages", fillcolor="#f7f7f7"];
  root -> {{m1 m2 m3 m4 m5 m6 m7}};
  node [fillcolor="white", fontsize=8];
  m1 -> {{a1 [label="Login / logout"]; a2 [label="Role dashboards"]; a3 [label="User management"]; a4 [label="Change password"]; a5 [label="Teaching assignments"]}};
  m2 -> {{b1 [label="Teacher upload"]; b2 [label="CR upload (pending)"]; b3 [label="Approve / reject"]; b4 [label="View / download"]}};
  m3 -> {{c1 [label="Weekly timetable"]; c2 [label="Substitution /\\ncancel / room"]; c3 [label="School / class notices"]; c4 [label="My schedule"]}};
  m4 -> {{d1 [label="Ask doubt"]; d2 [label="Reply"]; d3 [label="Accept answer"]; d4 [label="Me too / search"]}};
  m5 -> {{e1 [label="Submit (anonymous)"]; e2 [label="Review / forward"]; e3 [label="Timeline / withdraw"]; e4 [label="Grievance report"]}};
  m6 -> {{f1 [label="Assessments"]; f2 [label="Marks entry / CSV"]; f3 [label="Publish"]; f4 [label="Student results"]}};
  m7 -> {{g1 [label="Write remark"]; g2 [label="Student diary"]; g3 [label="SMS outbox"]; g4 [label="Delivery log / retry"]}};
  m4 -> common [style=invis]; }}'''
render('module_hierarchy', mods)

# ---- Control flow of every request
cf = f'''digraph G {{ rankdir=TB; {HEADER} node [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79"];
  s [shape=circle, label="", style=filled, fillcolor=black, width=0.25];
  r [label="HTTP request arrives"]; enc [label="EncodingFilter: set UTF-8"];
  pub [shape=diamond, label="Public URL?\\n(/login, /assets)", fillcolor="#fff6ea"];
  ses [shape=diamond, label="Session has\\nlogged-in user?", fillcolor="#fff6ea"];
  rel [label="Reload user from DB;\\ncount unread notifications"];
  act [shape=diamond, label="User still\\nactive?", fillcolor="#fff6ea"];
  role [shape=diamond, label="URL area allowed\\nfor role?", fillcolor="#fff6ea"];
  post [shape=diamond, label="POST request?", fillcolor="#fff6ea"];
  tok [shape=diamond, label="CSRF token\\nmatches session?", fillcolor="#fff6ea"];
  srv [label="Servlet: read & validate parameters,\\ncall service (permission checks), DAO"];
  ok [shape=diamond, label="Success?", fillcolor="#fff6ea"];
  prg [label="Flash message +\\nredirect (Post/Redirect/Get)"]; jsp [label="Forward to JSP view\\n(escaped output)"];
  login [label="Redirect to /login", fillcolor="#fdecec", color="#c62828"]; f403 [label="403 Access denied page", fillcolor="#fdecec", color="#c62828"];
  e [shape=doublecircle, label="", style=filled, fillcolor=black, width=0.2];
  s -> r -> enc -> pub; pub -> post [label="yes"]; pub -> ses [label="no"]; ses -> login [label="no"]; ses -> rel [label="yes"];
  rel -> act; act -> login [label="no (session ended)"]; act -> role [label="yes"]; role -> f403 [label="no"]; role -> post [label="yes"];
  post -> tok [label="yes"]; post -> srv [label="no (GET)"]; tok -> f403 [label="no"]; tok -> srv [label="yes"];
  srv -> ok; ok -> prg [label="yes (POST)"]; ok -> jsp [label="GET / validation error"]; prg -> e; jsp -> e; login -> e; f403 -> e; }}'''
render('control_flow', cf)

# ---- Login control flow
lg = f'''digraph G {{ rankdir=TB; {HEADER} node [shape=box, style="rounded,filled", fillcolor="#eef4fb", color="#1f4e79"];
  s [shape=circle, label="", style=filled, fillcolor=black, width=0.25];
  a [label="User enters e-mail and password"]; b [shape=diamond, label="5 failed attempts\\nin this session?", fillcolor="#fff6ea"];
  c [shape=diamond, label="Fields blank?", fillcolor="#fff6ea"]; d [label="Find user by e-mail (lower-case)"];
  e [shape=diamond, label="User found and\\nPBKDF2 hash matches?", fillcolor="#fff6ea"]; f [label="attempts = attempts + 1"];
  g [shape=diamond, label="Account active?", fillcolor="#fff6ea"];
  h [label="Invalidate old session, create new one\\n(prevents session fixation); store user"];
  i [label="Update last_login"]; j [shape=diamond, label="Role?", fillcolor="#fff6ea"];
  k1 [label="Student dashboard"]; k2 [label="Teacher dashboard"]; k3 [label="Administrator dashboard"];
  err [label="Show error on login page", fillcolor="#fdecec", color="#c62828"];
  s -> a -> b; b -> err [label="yes"]; b -> c [label="no"]; c -> err [label="yes"]; c -> d [label="no"]; d -> e;
  e -> f [label="no"]; f -> err; e -> g [label="yes"]; g -> err [label="no"]; g -> h [label="yes"]; h -> i -> j;
  j -> k1 [label="STUDENT / CR"]; j -> k2 [label="TEACHER"]; j -> k3 [label="ADMIN"]; err -> a [style=dashed, label=" retry"]; }}'''
render('login_flow', lg)

# ---- Navigation map per role
nav = f'''digraph G {{ rankdir=LR; {HEADER} node [shape=box, style="rounded,filled", fillcolor="white", color="#1f4e79", fontsize=8.5]; ranksep=0.5; nodesep=0.12;
  login [label="Login", fillcolor="#1f4e79", fontcolor="white"];
  sd [label="Student Dashboard", fillcolor="#eef4fb"]; td [label="Teacher Dashboard", fillcolor="#eef4fb"]; ad [label="Admin Dashboard", fillcolor="#eef4fb"];
  login -> {{sd td ad}};
  sd -> {{s1 [label="Class Notes -> View / Download"]; s2 [label="Doubt Discussion -> Ask / Reply"]; s3 [label="My Results"]; s4 [label="My Diary (remarks)"];
         s5 [label="Timetable (week)"]; s6 [label="Notices -> View"]; s7 [label="Grievances -> Submit / Track"]; s8 [label="CR: My Note Uploads", color="#ef6c00"]}};
  td -> {{t1 [label="Notes -> Upload"]; t2 [label="Pending Approvals"]; t3 [label="Student Doubts"]; t4 [label="Results -> Marks / CSV / Publish"];
         t5 [label="Remarks -> Write"]; t6 [label="My Schedule"]; t7 [label="Class Timetables -> Change period"]; t8 [label="Edit Timetable (class teacher)"]; t9 [label="Notices -> Post"]}};
  ad -> {{a1 [label="Manage Users"]; a2 [label="Teaching Assignments"]; a3 [label="Academic Notes (monitor)"]; a4 [label="Doubts (moderate)"];
         a5 [label="Results (any class)"]; a6 [label="Remarks / Parent SMS Log"]; a7 [label="Timetable / Edit"]; a8 [label="Notices (school-wide)"]; a9 [label="Grievances -> Act / Report"]}};
  common [label="All roles: Notifications, My Profile (change password), Logout", fillcolor="#f7f7f7"]; ad -> common [style=dotted]; }}'''
render('navigation', nav)
print('misc done')
