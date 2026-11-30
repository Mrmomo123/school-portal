// Chapter 9: Future scope and conclusion
const { p, h1, h2, bullets, table } = require('./lib');

module.exports = () => [
  ...h1('Future Scope and Further Enhancement'),
  p('The system meets all the requirements of the approved synopsis. Because it is built in layers and modules, the following features can be added later without changing the existing modules.'),
  ...table('Possible enhancements', ['Enhancement', 'Description', 'Effort / impact on design'], [
    ['Mobile application / PWA', 'Installable app for students and teachers with push notifications (the web pages are already responsive).', 'New front end using the same services; add JSON endpoints.'],
    ['E-mail and WhatsApp notifications', 'Additional parent notification channels (synopsis future scope).', 'New implementations of the SmsGateway interface; no change to remarks.'],
    ['Parent portal (read-only)', 'Parents log in to see diary, results and attendance.', 'New PARENT role and filter rule; reuse student views.'],
    ['Attendance module', 'Daily attendance with SMS to parents of absent students.', 'New tables and module; reuse outbox and timetable.'],
    ['Academic analytics', 'Charts of a student\'s performance over time and class comparison (synopsis future scope).', 'Read-only queries on results; charting library in views.'],
    ['Report card generation', 'Printable term report card as PDF.', 'PDF library over existing result data.'],
    ['Virtual classroom links', 'Links to online classes in timetable periods (synopsis future scope).', 'One optional column in timetable / timetable_changes.'],
    ['Multilingual interface', 'Hindi and regional languages.', 'JSTL fmt resource bundles.'],
    ['Two-factor login for staff', 'One-time code by SMS or authenticator app for teachers and administrators.', 'Extra step in LoginServlet; reuse SMS gateway.'],
    ['Connection pooling and caching', 'For larger schools: JNDI DataSource pool, caching of master data.', 'Change only DBConnection / MasterDAO.'],
    ['Multi-school (cloud) version', 'One installation serving several schools.', 'school_id column in master tables and filters.'],
  ], [24, 44, 32], { size: 18 }),

  h2('9.1 Conclusion'),
  p('The project **"A Web Based Student-Centric School Communication and Academic Support System"** has been designed, built and tested as planned in the approved synopsis. All seven modules work together in one secure web application made with Java, JSP, Servlets, JDBC and MySQL:'),
  ...bullets([
    'students can catch up on missed notes, see the timetable with today\'s changes, read notices meant for them, ask and answer doubts, complain safely, see their results and read teachers\' remarks from anywhere;',
    'teachers can upload and approve notes, tell a class about changes, answer a doubt once for everyone, enter and publish marks, and write remarks that reach parents by SMS;',
    'the administrator manages users, roles and teaching assignments, handles grievances openly and keeps an eye on the system.',
  ]),
  p('The incremental model let me finish and test each module before starting the next; 56 unit tests and 332 system checks pass. Security and privacy were part of the design from the start: hashing, role-based access, CSRF protection, output escaping, prepared statements, safe file handling, anonymity and a limited database account. This project gave me hands-on experience of the full software development life cycle, from requirement analysis to testing and documentation, and of using software engineering ideas on a real problem.'),
];
