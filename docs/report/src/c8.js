// Chapter 8: Reports (sample layouts)
const { p, h1, h2, bullets, table, fig } = require('./lib');

const report = (title, purpose, users, fields, file, cap, w = 5.8, mh = 7.6) => [
  h2(title),
  p(`**Purpose:** ${purpose}  **Used by:** ${users}`),
  ...table(`Layout of the ${cap.toLowerCase()}`, ['Field / section', 'Content'], fields, [30, 70], { size: 18 }),
  ...fig(file, cap, w, mh),
];

module.exports = () => [
  ...h1('Reports'),
  p('The system produces its reports on screen, so they are always up to date and can be printed from the browser (Ctrl + P) or saved as PDF. The sample layouts below were produced from the sample data.'),
  ...report('8.1 Student Result Report', 'Shows a student\'s own published results, subject-wise, with overall performance.', 'Student (read-only)', [
    ['Header', 'Student name, class, roll number, "Read-only" badge'],
    ['Summary tiles', 'Overall percentage of all published tests, overall grade, percentage, grade and progress bar per subject'],
    ['Subject tables', 'Assessment title and type, date, marks / maximum (or "Absent"), percentage, grade (green = pass, red = below 33%), class average, highest marks, teacher\'s remark'],
    ['Footer', 'Grading scale A1 ... E'],
  ], 'ui/student_results.jpg', 'Student result report'),
  ...report('8.2 Assessment Summary (Marks Sheet)', 'Lets a teacher check and finalise the marks of one assessment.', 'Teacher, Administrator', [
    ['Header', 'Assessment title, subject, class, type, date, maximum marks, Draft / Published status'],
    ['Statistics tiles', 'Marks entered / class strength, class average, highest marks, number passed, number absent'],
    ['Marks grid', 'Roll, student name, marks, absent, grade, remark (editable)'],
    ['Actions', 'Save, CSV upload, publish / hide, delete'],
  ], 'ui/results_marks.jpg', 'Assessment summary and marks sheet'),
  ...report('8.3 List of Assessments', 'Overview of all assessments of the teacher\'s subjects (or all, for the administrator).', 'Teacher, Administrator', [
    ['Filter', 'Class'],
    ['Columns', 'Assessment and type, class, subject, date, maximum marks, marks entered / strength (with "incomplete" warning), average, Draft / Published'],
  ], 'ui/results_manage.jpg', 'List of assessments report'),
  ...report('8.4 Grievance Report', 'Monitors grievance handling and shows where problems occur most.', 'Administrator', [
    ['Summary tiles', 'Number of open grievances, average days to resolve'],
    ['Filters', 'Keyword, status (including "all open"), category, priority'],
    ['Grievance list', 'Reference (GRV-nnnn), title, category, submitted by ("Anonymous" when applicable), date, priority, status; open and high-priority first'],
    ['Category x status table', 'Count of grievances for every category and status, with row totals'],
  ], 'ui/admin_grievances.jpg', 'Grievance report'),
  ...report('8.5 Grievance Status Report (Student)', 'Lets a student follow the progress of their grievance.', 'Student (own grievance)', [
    ['Header', 'Reference, title, current status, category, submission date, "anonymously - your name is hidden" note when applicable, authority it was forwarded to'],
    ['Timeline', 'Every status change and comment with date, time and author'],
  ], 'ui/grievance_student_view.jpg', 'Grievance status report for the student'),
  ...report('8.6 Class Timetable Report', 'Weekly timetable of a class with the changes of that week.', 'Students, Teachers, Administrator', [
    ['Header', 'Class, week dates, previous / this / next week'],
    ['Grid', 'Rows = period times; columns = Monday to Saturday (today highlighted); each cell shows subject, teacher, room, and any change (substitute, cancelled, room changed, note)'],
    ['Legend and list', 'Colour legend; "Upcoming changes (next 7 days)" table'],
  ], 'ui/admin_timetable.jpg', 'Class timetable report with a cancelled period'),
  ...report('8.7 Parent SMS Delivery Report', 'Shows whether parents were actually informed, and allows failed messages to be retried.', 'Administrator', [
    ['Mode banner', 'Simulated mode or real HTTP gateway'],
    ['Filters and counts', 'All / Pending / Sent / Failed / Skipped; number pending and failed; "Retry all failed"'],
    ['Columns', 'Time created, student and class, phone, message text, status (with "simulated" flag), attempts, provider response, Retry button for failed messages'],
  ], 'ui/admin_sms_log.jpg', 'Parent SMS delivery report'),
  ...report('8.8 Remarks Report', 'All remarks written by a teacher, and remarks of the class for its class teacher.', 'Teacher, Administrator', [
    ['Filters', 'Class (and type for the administrator)'],
    ['Columns', 'Date, student, class and roll, type and subject, remark, written by, parent SMS status, seen by student'],
  ], 'ui/teacher_remarks.jpg', 'Remarks report'),
  ...report('8.9 Student Diary', 'The digital school diary of one student.', 'Student', [
    ['Entries', 'Type and subject badges, "New" badge for unseen remarks, teacher, date and time, remark text, parent SMS status'],
  ], 'ui/student_diary.jpg', 'Student diary report'),
  ...report('8.10 Notes Monitoring Report', 'Lets the administrator monitor all notes uploaded in the school.', 'Administrator', [
    ['Filters', 'Class, status (approved / pending / rejected)'],
    ['Columns', 'Title, class, subject, uploaded by (CR badge for class representatives), date, status, delete action'],
  ], 'ui/admin_notes.jpg', 'Notes monitoring report'),
  ...report('8.11 Notices Report', 'Notices relevant to the user, newest first, pinned notices on top.', 'All users', [
    ['Filters', 'Category'],
    ['Entries', 'Title (pin and attachment icons), category, audience (school-wide / class / subject), author, date, valid till, first line of the text'],
  ], 'ui/notices_list.jpg', 'Notices report'),
  ...report('8.12 Doubt Discussion Report', 'Doubts of the class with their status.', 'Students, Teachers, Administrator', [
    ['Filters', 'Keyword, subject, status, "my doubts" (student) or "not answered by a teacher" (teacher)'],
    ['Entries', 'Title, Open / Resolved, subject, "Teacher answered", author, date, number of replies, number of students with the same doubt'],
  ], 'ui/doubts_list.jpg', 'Doubt discussion report'),
  ...report('8.13 User List Report', 'List of all accounts with role and status.', 'Administrator', [
    ['Filters', 'All, Students, Teachers, Administrators'],
    ['Columns', 'Name, e-mail, role (CR highlighted), class and roll or department, Active / Inactive, last login, actions'],
  ], 'ui/admin_users.jpg', 'User list report'),
];
