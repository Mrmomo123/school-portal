// Chapter 6: Testing
const { p, h1, h2, h3, h4, bullets, table } = require('./lib');
const units = require('./unit_results.json');
const sys = require('./system_results.json');
const perf = require('./perf.json');

const sysTotal = sys.reduce((n, m) => n + m.tests.length, 0);
const sysPass = sys.reduce((n, m) => n + m.tests.filter(t => t[1] === 'Pass').length, 0);
const modCode = t => (t.match(/MODULE (\w+)/) || [])[1] || 'X';

function unitId(name) { const m = name.match(/^(UT-[A-Z]{2}-\d\d)/); return m ? m[1] : ''; }

module.exports = () => [
  ...h1('Testing'),
  p('I tested the project all the way through, not just at the end. Each increment was tested on its own, and then all the earlier tests were run again (regression testing). All tests are automatic, so they can be run again any time, for example just before the viva demo.'),

  h2('6.1 Testing Techniques Used'),
  ...table('Testing techniques and how they were applied', ['Technique', 'How it was applied in this project'], [
    ['Black-box: equivalence partitioning', 'Inputs divided into valid and invalid classes, e.g. file types (allowed / not allowed), marks (valid number / not a number / out of range), roles (owner / classmate / other class / teacher / admin).'],
    ['Black-box: boundary value analysis', 'Values at the edges: grade boundaries 90.9 / 91 and 32.9 / 33; marks 0, maximum and maximum + 1; file size 10 MB + 1 byte; 5th and 6th grievance in 24 hours; periods that touch (08:45) versus overlap.'],
    ['Black-box: decision tables', 'Who may change a timetable period (admin / class teacher / own teacher / others); who may delete a doubt (author with or without others\' replies / teacher of class / admin).'],
    ['Black-box: state transition testing', 'Each transition of the state diagrams (Section 2.6.9) tested, including forbidden ones: withdrawing a forwarded grievance, acting on a withdrawn grievance, reviewing an already reviewed note.'],
    ['White-box: statement and branch testing', 'Unit tests exercise every branch of GradeUtil, Validator, PasswordUtil.verify, FileStorage.validate, AuthFilter.isAllowed and RemarkService.normalizePhone.'],
    ['White-box: path testing', 'All paths of the login control flow (Figure 2.14): blank fields, unknown user, wrong password, inactive account, lock-out, success for each role.'],
    ['Integration testing', 'Servlet - service - DAO - database tested together through HTTP against a real Tomcat server and database.'],
    ['System testing', 'Complete user scenarios per module, as a browser performs them (login, CSRF token, form posts, file uploads, downloads).'],
    ['Regression testing', 'All earlier system test suites re-run after each increment and after every bug fix, with the database reset to the seed data.'],
    ['Security testing', 'Access to other roles\' pages and other users\' data, CSRF-less POSTs, script injection in text fields, path traversal in file names, open redirect, privilege of database accounts.'],
    ['Compatibility / usability testing', 'Pages rendered in headless Chromium at 1280 px and 390 px (phone) widths and checked for horizontal overflow; screenshots reviewed.'],
  ], [26, 74], { size: 19 }),

  h2('6.2 Testing Strategy'),
  p('I used a **bottom-up** approach in each increment: first unit tests for the utility and model classes, then services and DAOs with the database through the servlets, and finally the whole module through the web interface. Because the work was incremental, **regression testing** after every increment made sure new modules did not break old ones. For example, Module 3 added links to the dashboards made in Module 1, so I ran the Module 1 tests again to check them.'),
  ...table('Test environment', ['Item', 'Version / detail'], [
    ['Java', 'OpenJDK 21'],
    ['Web server', 'Apache Tomcat 10.1.34'],
    ['Database', 'MariaDB 10.11 (MySQL compatible), application connected as scs_app'],
    ['Unit testing', 'JUnit 5.10.2 (Jupiter, parameterised tests), run by Maven Surefire 3.2.5'],
    ['System testing', 'Bash scripts with curl (cookies, CSRF tokens, multipart uploads) and SQL checks; database reset to seed.sql before each suite'],
    ['UI checks', 'Playwright with headless Chromium (screenshots, overflow check)'],
    ['SMS gateway', 'Simulated mode; real HTTP mode tested against a local mock SMS provider'],
  ], [24, 76], { size: 19 }),

  h2('6.3 Test Plan'),
  ...table('Test plan', ['Level', 'Objective', 'Responsible / tool', 'Entry criteria', 'Exit criteria'], [
    ['Unit', 'Each class works correctly in isolation', 'Developer / JUnit 5', 'Class compiled', 'All unit tests pass'],
    ['Integration', 'Layers work together with the real database', 'Developer / curl + SQL', 'Module code complete, database seeded', 'All module scenarios pass'],
    ['System', 'Every functional requirement (FR) is met', 'Developer / system test scripts', 'Integration tests pass', 'All system tests pass; no open defects'],
    ['Regression', 'Earlier modules still work', 'Developer / all scripts', 'Any increment or fix completed', 'All earlier suites pass'],
    ['Security', 'NFR-1 and NFR-2 are met', 'Developer / scripts + manual DB checks', 'System tests pass', 'No unauthorised access possible in tests'],
    ['Acceptance', 'System is ready for use and evaluation', 'Project guide / demonstration', 'All above passed', 'Guide\'s approval'],
  ], [12, 26, 20, 20, 22], { size: 18 }),
  p('**Test data**: all tests used the seed data (Section 4.1.2): 1 administrator, 3 teachers (each a class teacher), 5 students in 3 classes (2 are CRs), a full timetable, and sample notes, notices, doubts, grievances, results and remarks. Tests add their own extra data (uploads, remarks, CSV files) and check the database directly with SQL where needed.'),

  h2('6.4 Unit Test Report'),
  p(`I ran the unit tests with \`mvn test\`. Result: **${units.length} tests run, ${units.filter(u => u.status === 'Pass').length} passed, ${units.filter(u => u.status !== 'Pass').length} failed, 0 skipped**. The grade-boundary test (UT-GR-01) runs once for each of its 16 boundary values.`),
  ...table('Unit test report', ['Test ID', 'Test class', 'Test case', 'Result'],
    (() => { const seen = {}; return units.map(u => { const id = unitId(u.name); seen[id] = (seen[id] || 0) + 1;
      const dup = units.filter(x => unitId(x.name) === id).length > 1;
      return [dup ? id + 'abcdefghijklmnop'[seen[id] - 1] : id, u.cls, u.name.replace(/^UT-[A-Z]{2}-\d\d\s*/, ''), u.status]; }); })(),
    [13, 21, 56, 10], { size: 17 }),

  h2('6.5 System Test Report'),
  p(`The system tests were run on the deployed application with a real database. Result: **${sysTotal} checks run, ${sysPass} passed, ${sysTotal - sysPass} failed**. The summary is followed by a detailed report for each module.`),
  ...table('System test summary', ['Module / suite', 'Checks', 'Passed', 'Failed'],
    [...sys.map(m => [m.title.replace(/^MODULE /, 'Module '), String(m.tests.length), String(m.tests.filter(t => t[1] === 'Pass').length), String(m.tests.filter(t => t[1] !== 'Pass').length)]),
     ['**Total**', `**${sysTotal}**`, `**${sysPass}**`, `**${sysTotal - sysPass}**`]], [58, 14, 14, 14], { size: 19 }),
  ...sys.flatMap((m, mi) => {
    const prefix = 'ST-' + modCode(m.title) + (m.title.includes('real HTTP') ? 'H' : '') + '-';
    return table(`System test report - ${m.title.replace(/^MODULE /, 'Module ')}`, ['Test ID', 'Test scenario and expected behaviour', 'Result'],
      m.tests.map((t, i) => [prefix + String(i + 1).padStart(2, '0'), t[0].charAt(0).toUpperCase() + t[0].slice(1), t[1]]), [14, 74, 12], { size: 17 });
  }),

  h2('6.6 Performance Observation'),
  p('I measured the response times of the main pages on my test machine with the sample data (server and browser on the same machine, 30 requests per page, first 5 ignored as warm-up). All are far below the 2-second requirement (NFR-3). Pages that show more information, like dashboards, run more queries and take a little longer.'),
  ...table('Measured page response times', ['Page', 'URL', 'Average (ms)', '95th percentile (ms)', 'Maximum (ms)'],
    perf.map(r => [r[0], r[1], String(r[2]), String(r[3]), String(r[4])]), [26, 30, 14, 16, 14], { size: 18 }),

  h2('6.7 Debugging and Code Improvement'),
  p('The tests found the bugs below, and I fixed them during development. After each fix I ran the failing test and the full regression suite again. I have listed them because they show how testing improved the code.'),
  ...table('Defects found and fixed', ['No.', 'Module', 'Symptom (how it was found)', 'Cause', 'Fix'], [
    ['D1', '2', 'Admin "Academic Notes" page gave an error when no status filter was chosen (system test).', 'Set.of(...).contains(null) throws NullPointerException in Java.', 'Null check before contains(); same pattern searched and fixed in other classes.'],
    ['D2', '1', 'Dates appeared as "2026-11-27 22:53:55.0" and 5.5 hours off (screenshot review).', 'JSTL fmt falls back to toString() when the browser sends no locale; a wrong serverTimezone in the JDBC URL.', 'Locale en_IN and time zone Asia/Kolkata set in web.xml; serverTimezone removed.'],
    ['D3', '1', 'Edit / Deactivate buttons broke the table layout (screenshot review).', 'display:flex applied directly to a table cell.', 'Buttons wrapped in a div inside the cell.'],
    ['D4', '3', 'Timetable page returned error 500 (system test).', '"empty" is a reserved word in EL, so ${grid.empty} cannot be parsed.', 'Changed to ${empty grid.rows}.'],
    ['D5', '3', 'Notice page was wider than the screen (overflow check).', 'A flex item with long unbreakable text has a default min-width of auto.', 'min-width: 0 on the content area.'],
    ['D6', '3', 'A teacher whose own period was cancelled could not be chosen as a substitute (design review / test).', 'Availability check treated every own period as busy.', 'Periods cancelled or handed to someone else that day are treated as free.'],
    ['D7', '5', 'A grievance update request without status or priority would fail with an error (code review).', 'Same Set.of(...).contains(null) problem as D1.', 'Null checks; regression test added.'],
    ['D8', '7', 'SMS delivery log page failed when opened without a filter (system test).', 'Same as D1.', 'Null check.'],
    ['D9', '6', 'An invalid mark in a CSV line produced two error messages for one line (code review).', 'Missing-marks check ran after the format check.', 'Check order changed.'],
    ['D10', '7', 'The SMS settings class could not be replaced by a test configuration (unit testing).', 'SmsConfig was declared final.', 'Made extensible; the gateway is now unit-tested against a local fake provider.'],
    ['D11', 'All', 'Bundled EL API jar could conflict with the server\'s own copy (build review).', 'Transitive dependency of the JSTL API.', 'Excluded in pom.xml.'],
    ['D12', '5', 'When a student withdrew a grievance that was already Under Review, the timeline still showed the old status as Submitted (found while re-checking the report against the code).', 'The previous status was written as a fixed value in GrievanceDAO.withdraw().', 'The current status is now read with SELECT ... FOR UPDATE inside the same transaction and recorded; Module 5 system tests re-run (all pass).'],
  ], [6, 8, 32, 27, 27], { size: 16 }),
  h3('6.7.1 Code improvements made after testing'),
  ...bullets([
    'The logged-in user is loaded again on every request, so when the administrator deactivates someone or makes them a CR, it works immediately (found while testing deactivation).',
    'Conditional updates (`WHERE status = \'PENDING\'`) were added for note reviews and SMS sending to stop double processing.',
    'All saves that touch more than one table were put inside transactions with rollback.',
    'Files are deleted if their database row cannot be saved, and when the row is deleted.',
    'The application was moved from the root account to the limited account scs_app, and I ran the full regression suite again to show that nothing needs more rights.',
  ]),
];
