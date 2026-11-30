// Chapter 4: Coding
const fs = require('fs'), path = require('path');
const { p, h1, h2, h3, h4, bullets, table, code, fileTitle } = require('./lib');
const ROOT = path.join(__dirname, '..', '..', '..');
const read = f => fs.readFileSync(path.join(ROOT, f), 'utf8');

/** Extract a Java method / block: from the line matching `start` until braces balance. */
function excerpt(file, start, maxLines = 80) {
  const lines = read(file).split('\n');
  let i = lines.findIndex(l => l.includes(start));
  if (i < 0) throw new Error(`excerpt not found: ${start} in ${file}`);
  // include preceding javadoc / comment lines
  let s = i;
  while (s > 0 && /^\s*(\*|\/\*\*|\/\/|@)/.test(lines[s - 1])) s--;
  let depth = 0, out = [], opened = false;
  for (let j = s; j < lines.length && out.length < maxLines; j++) {
    out.push(lines[j]);
    if (j >= i) {
      for (const ch of lines[j]) { if (ch === '{') { depth++; opened = true; } else if (ch === '}') depth--; }
      if (opened && depth === 0) break;
    }
  }
  // remove common indentation
  const ind = Math.min(...out.filter(l => l.trim()).map(l => l.match(/^ */)[0].length));
  return out.map(l => l.slice(ind)).join('\n');
}
function linesBetween(file, from, to) {
  const lines = read(file).split('\n');
  const a = lines.findIndex(l => l.includes(from)); const b = lines.findIndex((l, k) => k > a && l.includes(to));
  return lines.slice(a, b + 1).join('\n');
}

// order of the complete listing
function listFiles() {
  const J = 'src/main/java/com/scs/';
  const pkgs = ['util', 'model', 'dao', 'service', 'sms', 'filter', 'listener', 'controller'];
  const files = ['pom.xml', 'src/main/resources/db.properties', 'src/main/resources/sms.properties', 'src/main/webapp/WEB-INF/web.xml'];
  for (const pk of pkgs) fs.readdirSync(path.join(ROOT, J + pk)).sort().forEach(f => files.push(J + pk + '/' + f));
  const walk = d => fs.readdirSync(path.join(ROOT, d)).sort().flatMap(f => {
    const fp = d + '/' + f; return fs.statSync(path.join(ROOT, fp)).isDirectory() ? walk(fp) : [fp]; });
  walk('src/main/webapp/WEB-INF/views').forEach(f => files.push(f));
  files.push('src/main/webapp/assets/css/style.css');
  walk('src/test/java').forEach(f => files.push(f));
  files.push('db/tools/generate_timetable.py');
  return process.env.SHORT ? files.filter(f => !f.endsWith('icons.jspf')) : files;
}

module.exports = () => {
  const files = listFiles();
  const loc = files.reduce((n, f) => n + read(f).split('\n').length, 0);
  return [
  ...h1('Coding'),
  p('This chapter gives the SQL for creating the database, adding data and setting access rights. Then it explains the most important parts of the code and lists the full source code.'),

  h2('4.1 SQL Commands'),
  h3('4.1.1 Database creation along with constraints'),
  p('The script `db/schema.sql` creates the database `school_portal` and its 21 tables, with primary keys, foreign keys (with ON DELETE rules), unique keys, CHECK constraints, ENUM values, defaults and indexes. Tables are grouped by the module in which they were added, following the incremental development. The script uses `CREATE ... IF NOT EXISTS`, so it is safe to run again.'),
  ...code(read('db/schema.sql')),

  h3('4.1.2 Data collection, cleaning, generation and insertion'),
  h4('Data collection'),
  p('Master data (departments, subjects, classes and sections, teachers, students with roll numbers and parent phone numbers, and teaching assignments) comes from the school office. The administrator enters it using the **Manage Users** and **Teaching Assignments** screens. Day-to-day data (notes, notices, timetable changes, doubts, grievances, marks, remarks) is entered by students and teachers through each module\'s forms. Marks can also be typed in a spreadsheet and imported as a CSV file.'),
  h4('Data cleaning and normalisation rules'),
  p('Every value is cleaned before saving. The rules below are done by the code shown in brackets.'),
  ...table('Data cleaning rules', ['Data', 'Cleaning rule', 'Implemented in'], [
    ['All text inputs', 'Leading / trailing spaces removed; empty strings treated as "not given"', 'Validator.trim(), Validator.isBlank()'],
    ['E-mail (login)', 'Converted to lower case so "TestKid@School.edu" and "testkid@school.edu" are the same user', 'AdminUserServlet.save(), LoginServlet'],
    ['Parent phone', 'Spaces, dashes and leading 0 removed; 10-digit Indian mobiles prefixed with +91; invalid numbers rejected', 'RemarkService.normalizePhone()'],
    ['Uploaded file names', 'Client folder path removed; quotes and line breaks replaced; stored under a random UUID name', 'FileStorage.originalName(), save()'],
    ['CSV marks file', 'Excel byte-order mark and optional header line skipped; quotes removed; roll numbers matched case-insensitively; "AB" / "ABSENT" mean absent; duplicates rejected', 'ResultService.importCsv()'],
    ['Marks', 'Only numbers with at most one decimal place, within 0 and the maximum', 'ResultService.parseMarks(), applyEntry()'],
    ['Search keywords', 'Limited to 100 characters; LIKE wildcards % and _ escaped so they are searched literally', 'DoubtDAO.search(), GrievanceDAO.findAll()'],
    ['Dates and times', 'Parsed with java.time; invalid dates fall back to today or are rejected with a message', 'TimetableService.parseDate(), ResultService'],
    ['SMS text', 'Composed from a fixed template and shortened to fit 480 characters', 'RemarkService.composeMessage()'],
  ], [18, 52, 30], { size: 18 }),
  h4('Data generation'),
  p('I needed realistic sample data for testing and the demo. The hardest part was a **weekly timetable without clashes** (4 periods x 6 days for three classes), so I wrote the Python program below to make it. It gives subjects so that each of the three teachers teaches exactly one class in every period, and checks that no teacher has two classes at once before printing the INSERT statement. Passwords for the sample users were made with `PasswordUtil.main()`, so the seed file has only PBKDF2 hashes.'),
  ...code(read('db/tools/generate_timetable.py')),
  h4('Data insertion'),
  p('The script `db/seed.sql` adds sample data for every module: 4 departments and 8 subjects, 1 administrator, 3 teachers, 3 classes, 5 students (2 are CRs), 11 teaching assignments, notes, 72 timetable periods, notices, doubts, grievances, tests with results, and remarks with their SMS log. While running, the application saves data only through PreparedStatements; bulk saving (a marks sheet, remarks for many students) uses JDBC batches inside a transaction.'),
  ...code(read('db/seed.sql')),

  h3('4.1.3 Access rights for different users'),
  p('Access rights work at two levels. **Database level:** the script below creates three MySQL accounts with only the rights they need. The web application uses `scs_app`, which can read and change data but cannot create, change or drop tables or give rights to others. The read-only reporting account `scs_report` cannot read password hashes (column-level privilege), the grievances table, remarks or messages; it sees grievances only through a view that hides who sent anonymous complaints. **Application level:** each role has its own functions, checked by AuthFilter and by permission checks in the services (full table in Section 7.4).'),
  ...code(read('db/access_rights.sql')),
  ...table('Database accounts and privileges', ['Account', 'Used by', 'Privileges', 'Cannot'], [
    ['scs_app', 'The web application (db.properties)', 'SELECT, INSERT, UPDATE, DELETE on school_portal.*', 'CREATE / ALTER / DROP tables, GRANT, access other databases'],
    ['scs_report', 'Reports, data analysis', 'SELECT on master and academic tables; users without password_hash; v_grievance_report', 'Read password hashes, anonymous identities, remarks, SMS, notifications; change anything'],
    ['scs_dba', 'Database administrator', 'ALL PRIVILEGES on school_portal.* WITH GRANT OPTION', 'Access other databases'],
    ['root', 'Installation only', 'Everything', 'Not used by the application'],
  ], [14, 22, 36, 28], { size: 18 }),
  p('I checked these limits: as `scs_app`, `DROP TABLE notices` fails with error 1142 (DROP command denied); as `scs_report`, `SELECT password_hash FROM users` fails with error 1143 (column access denied) and `SELECT * FROM grievances` fails with error 1142, while `v_grievance_report` shows NULL instead of the student of an anonymous grievance. I also ran all the system tests with the application connected as `scs_app`, and they passed.'),

  h2('4.2 Description of Important Coding Segments'),
  p('The full source code (Section 4.3) has comments. The most important parts are explained below.'),
  h3('4.2.1 Database connection'),
  p('All database connections come from one method. The settings are in `db.properties` and can be replaced by environment variables, so passwords do not have to be in the code. Every caller uses try-with-resources, so connections, statements and result sets are always closed, even if an error happens.'),
  ...code(excerpt('src/main/java/com/scs/util/DBConnection.java', 'public static Connection getConnection()')),
  h3('4.2.2 Password hashing'),
  p('Passwords are hashed with PBKDF2-HMAC-SHA256, 65,536 times, with a random 16-byte salt for each password, using only the JDK. The saved value includes the number of iterations, so it can be increased later without breaking old passwords. Checking uses a constant-time comparison (`MessageDigest.isEqual`) so that timing cannot give anything away.'),
  ...code(excerpt('src/main/java/com/scs/util/PasswordUtil.java', 'public static String hash(String password)')),
  ...code(excerpt('src/main/java/com/scs/util/PasswordUtil.java', 'public static boolean verify(String password, String stored)')),
  h3('4.2.3 Authentication and role-based access filter'),
  p('Every request (except the login page and static files) goes through AuthFilter. It sends users who are not logged in to the login page, loads the user again from the database so that deactivation and role changes work immediately, adds security headers, and checks the URL against the user\'s role.'),
  ...code(excerpt('src/main/java/com/scs/filter/AuthFilter.java', 'static boolean isAllowed(String path, User user)')),
  h3('4.2.4 Login with protection against session fixation'),
  p('After a successful login, the old session is thrown away and a new one is made, so a session id that an attacker knew before login becomes useless. Wrong attempts are counted in the session, and login is blocked after five wrong tries.'),
  ...code(linesBetween('src/main/java/com/scs/controller/LoginServlet.java', 'User user = userDAO.findByEmail', 'redirect(req, res, user.getRole().home());')),
  h3('4.2.5 CSRF protection'),
  p('A random 256-bit token is kept in each session and added to every form as a hidden field. Every POST request must send back the same token (compared in constant time); a fake request from another website cannot know it.'),
  ...code(linesBetween('src/main/java/com/scs/filter/CsrfFilter.java', 'String token = (String) session.getAttribute("csrfToken");', 'chain.doFilter(request, response);')),
  h3('4.2.6 Creating a user in one transaction (polymorphism)'),
  p('A new user needs a row in `users` and a row in `students` or `teachers`. Both inserts run in one transaction; if one fails, both are undone. The method works for any subclass of User.'),
  ...code(excerpt('src/main/java/com/scs/dao/UserDAO.java', 'public int create(User u)')),
  h3('4.2.7 Approving notes without lost updates'),
  p('The review query changes a note only if it is still PENDING. If two teachers review the same note at the same moment, only the first one succeeds, and the second teacher is told it was already reviewed.'),
  ...code(excerpt('src/main/java/com/scs/dao/NoteDAO.java', 'public boolean review(int noteId, String newStatus')),
  h3('4.2.8 Checking that a substitute is free'),
  ...code(linesBetween('src/main/java/com/scs/service/TimetableService.java', 'if (TimetableSlot.SUBSTITUTION.equals(type)) {', 'newRoom = null;')),
  h3('4.2.9 Validating one mark and computing the grade'),
  ...code(excerpt('src/main/java/com/scs/service/ResultService.java', 'private void applyEntry(Assessment a, Result r')),
  ...code(excerpt('src/main/java/com/scs/util/GradeUtil.java', 'public static String gradeFor(double percent)')),
  h3('4.2.10 Background SMS dispatcher'),
  p('The SMS sender runs on its own background thread. It picks the messages that are due, sends each one through the chosen gateway and saves the result. Errors are caught so one bad message can never stop it.'),
  ...code(excerpt('src/main/java/com/scs/sms/SmsDispatcher.java', 'static void processDue()')),
  ...code(excerpt('src/main/java/com/scs/dao/ParentNotificationDAO.java', 'public void markFailedAttempt(int id, int attempts')),
  h3('4.2.11 Safe output in JSP pages'),
  p('All text typed by users is shown using `<c:out>`, which turns <, >, &, \' and " into HTML entities, so something like `<script>` is shown as text and not run. Every form has the CSRF token.'),
  ...code(linesBetween('src/main/webapp/WEB-INF/views/doubts/view.jsp', '<h2>${replies.size()}', '<div style="white-space:pre-wrap; line-height:1.6"><c:out value="${r.content}" /></div>')),

  h2('4.3 Complete Project Coding'),
  p(`The full source code is listed below: ${files.length} files with ${loc.toLocaleString('en-IN')} lines (Java, JSP, CSS, XML, properties and the data-generation script), plus the SQL scripts already given in Section 4.1. The files are grouped as configuration, utility classes, model, DAO, service, SMS, filter, listener, controller, views, style sheet and unit tests.${process.env.SHORT ? ' The file icons.jspf is not printed because it only holds the drawings of the free Lucide icons (it is part of the project source code).' : ''}`),
  ...table('Project directory structure', ['Folder', 'Contents'], [
    ['pom.xml', 'Maven build file: dependencies (Jakarta Servlet/JSP API, JSTL, MySQL Connector/J, JUnit 5)'],
    ['db/', 'schema.sql, seed.sql, access_rights.sql, tools/generate_timetable.py'],
    ['src/main/resources/', 'db.properties (database connection), sms.properties (parent SMS channel)'],
    ['src/main/java/com/scs/', 'util, model, dao, service, sms, filter, listener, controller packages'],
    ['src/main/webapp/WEB-INF/', 'web.xml and views/ (JSP pages, not directly accessible)'],
    ['src/main/webapp/assets/css/', 'style.css (responsive layout)'],
    ['src/test/java/com/scs/', 'JUnit 5 unit tests'],
  ], [30, 70], { size: 19 }),
  ...files.flatMap(f => [fileTitle(f), ...code(read(f))]),
  ];
};
