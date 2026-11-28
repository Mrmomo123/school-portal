const { chromium } = require('playwright');
const B = 'http://localhost:8080/school-portal', OUT = __dirname + '/../figures/ui/';
const WEEK = '2026-11-30';
(async () => {
  const b = await chromium.launch();
  async function session(email, pw) {
    const ctx = await b.newContext({ viewport: { width: 1280, height: 760 }, deviceScaleFactor: 1.5 });
    const p = await ctx.newPage();
    await p.goto(B + '/login'); await p.fill('#email', email); await p.fill('#password', pw);
    await Promise.all([p.waitForNavigation(), p.click('button[type=submit]')]);
    return p;
  }
  async function shot(p, url, name, full = true) { await p.goto(B + url); await p.waitForTimeout(600); await p.screenshot({ path: OUT + name + '.png', fullPage: full }); }
  // login page (no session)
  { const ctx = await b.newContext({ viewport: { width: 1280, height: 720 }, deviceScaleFactor: 1.5 }); const p = await ctx.newPage();
    await p.goto(B + '/login'); await p.fill('#email', 'admin@school.edu'); await p.fill('#password', 'wrong');
    await Promise.all([p.waitForNavigation(), p.click('button[type=submit]')]);
    await p.waitForTimeout(600); await p.screenshot({ path: OUT + 'login_error.png' });
    await p.goto(B + '/login'); await p.waitForTimeout(600); await p.screenshot({ path: OUT + 'login.png' }); await ctx.close(); }
  const st = await session('rohan@school.edu', 'Student@123');
  await shot(st, '/student/dashboard', 'student_dashboard');
  await shot(st, '/student/notes', 'student_notes');
  await shot(st, '/timetable?week=' + WEEK, 'student_timetable');
  await shot(st, '/notices', 'notices_list');
  await shot(st, '/notices/view?id=1', 'notice_view');
  await shot(st, '/doubts', 'doubts_list');
  await shot(st, '/doubts/view?id=1', 'doubt_view');
  await shot(st, '/doubts/new', 'doubt_form');
  await shot(st, '/grievances/new', 'grievance_form');
  await shot(st, '/grievances/view?id=2', 'grievance_student_view');
  await shot(st, '/results', 'student_results');
  await shot(st, '/remarks', 'student_diary');
  await shot(st, '/notifications', 'notifications');
  await shot(st, '/profile', 'profile');
  await shot(st, '/admin/users', 'error_403', false);
  const cr = await session('aarav@school.edu', 'Student@123');
  await shot(cr, '/cr/notes', 'cr_notes');
  const t = await session('sharma@school.edu', 'Teacher@123');
  await shot(t, '/teacher/dashboard', 'teacher_dashboard');
  await shot(t, '/teacher/notes', 'teacher_notes');
  const tv = await session('verma@school.edu', 'Teacher@123');
  await shot(tv, '/teacher/notes/pending', 'teacher_pending');
  await shot(tv, '/remarks/new?classId=1', 'remark_form');
  await shot(tv, '/remarks', 'teacher_remarks');
  const tm = await session('mehta@school.edu', 'Teacher@123');
  await shot(tm, '/timetable/my?week=' + WEEK, 'teacher_schedule');
  await shot(t, '/timetable/change?slotId=1&date=' + WEEK + '&back=/timetable', 'timetable_change');
  await shot(t, '/timetable/manage?classId=1', 'timetable_manage');
  await shot(t, '/notices/form', 'notice_form');
  await shot(t, '/results/manage', 'results_manage');
  await shot(t, '/results/marks?id=1', 'results_marks');
  await shot(t, '/results/form', 'results_form');
  const a = await session('admin@school.edu', 'Admin@123');
  await shot(a, '/admin/dashboard', 'admin_dashboard');
  await shot(a, '/admin/users', 'admin_users');
  await shot(a, '/admin/users/form?id=10', 'admin_user_form');
  await shot(a, '/admin/assignments', 'admin_assignments');
  await shot(a, '/admin/notes', 'admin_notes');
  await shot(a, '/grievances', 'admin_grievances');
  await shot(a, '/grievances/view?id=1', 'admin_grievance_view');
  await shot(a, '/remarks/sms', 'admin_sms_log');
  await shot(a, '/timetable?classId=3&week=' + WEEK, 'admin_timetable');
  // mobile view
  { const ctx = await b.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2 }); const p = await ctx.newPage();
    await p.goto(B + '/login'); await p.fill('#email', 'rohan@school.edu'); await p.fill('#password', 'Student@123');
    await Promise.all([p.waitForNavigation(), p.click('button[type=submit]')]);
    await p.waitForTimeout(600); await p.screenshot({ path: OUT + 'mobile_dashboard.png' }); await ctx.close(); }
  await b.close();
})();
