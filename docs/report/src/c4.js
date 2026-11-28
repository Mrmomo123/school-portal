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
  return files;
}

module.exports = () => {
  const files = listFiles();
  const loc = files.reduce((n, f) => n + read(f).split('\n').length, 0);
  return [
  ...h1('Coding'),
  p('This chapter gives the SQL used to create the database, generate and insert data and grant access rights. It then explains the most important code segments, and finally lists the complete source code of the project.'),

  h2('4.1 SQL Commands'),
  h3('4.1.1 Database creation along with constraints'),
  p('The script `db/schema.sql` creates the database `school_portal` and its 21 tables with all primary keys, foreign keys (with ON DELETE rules), unique keys, CHECK constraints, ENUM domains, defaults and indexes. The tables are grouped by the module that introduced them, which reflects the incremental development. The script is idempotent (`CREATE ... IF NOT EXISTS`), so it can be run again safely.'),
  ...code(read('db/schema.sql')),

  h3('4.1.2 Data collection, cleaning, generation and insertion'),
  h4('Data collection'),
  p('Master data (departments, subjects, classes and sections, teachers, students with roll numbers and parent phone numbers, and teaching assignments) is collected from the school office and entered by the administrator through the **Manage Users** and **Teaching Assignments** screens. Operational data (notes, notices, timetable changes, doubts, grievances, marks, remarks) is entered by students and teachers through the forms of each module. Marks can also be collected in a spreadsheet and imported as a CSV file.'),
  h4('Data cleaning and normalisation rules'),
  p('Every value is cleaned before it is stored. The rules below are implemented in the code shown in brackets.'),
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
  p('Realistic sample data was required for testing and demonstration. The most complex part, a **clash-free weekly timetable** of 4 periods x 6 days for three classes, was generated by the Python program below. It assigns subjects so that each of the three teachers teaches exactly one class in every period, and it verifies that no teacher is double-booked before printing the INSERT statement. Passwords for the sample users were generated with `PasswordUtil.main()`, so the seed file contains only PBKDF2 hashes.'),
  ...code(read('db/tools/generate_timetable.py')),
  h4('Data insertion'),
  p('The script `db/seed.sql` inserts the sample data for every module: 4 departments and 8 subjects, 1 administrator, 3 teachers, 3 classes, 5 students (2 of them CRs), 11 teaching assignments, notes, 72 timetable periods, notices, doubts, grievances, assessments with results, and remarks with their SMS log. At run time, the application inserts data only through PreparedStatements; bulk operations (a marks sheet, remarks for several students) use JDBC batches inside a transaction.'),
  ...code(read('db/seed.sql')),

  h3('4.1.3 Access rights for different users'),
  p('Access rights are enforced at two levels. **Database level:** the script below creates three MySQL accounts following the principle of least privilege. The web application connects as `scs_app`, which can read and change data but cannot create, alter or drop tables or grant privileges. The read-only reporting account `scs_report` cannot read password hashes (column-level privilege), the grievances table, remarks or messages; it sees grievances only through a view that hides the identity of anonymous complainants. **Application level:** every role has its own set of functions, enforced by AuthFilter and by permission checks in the services (the full access matrix is given in Section 7.4).'),
  ...code(read('db/access_rights.sql')),
  ...table('Database accounts and privileges', ['Account', 'Used by', 'Privileges', 'Cannot'], [
    ['scs_app', 'The web application (db.properties)', 'SELECT, INSERT, UPDATE, DELETE on school_portal.*', 'CREATE / ALTER / DROP tables, GRANT, access other databases'],
    ['scs_report', 'Reports, data analysis', 'SELECT on master and academic tables; users without password_hash; v_grievance_report', 'Read password hashes, anonymous identities, remarks, SMS, notifications; change anything'],
    ['scs_dba', 'Database administrator', 'ALL PRIVILEGES on school_portal.* WITH GRANT OPTION', 'Access other databases'],
    ['root', 'Installation only', 'Everything', 'Not used by the application'],
  ], [14, 22, 36, 28], { size: 18 }),
  p('These restrictions were verified: as `scs_app`, `DROP TABLE notices` fails with error 1142 (DROP command denied); as `scs_report`, `SELECT password_hash FROM users` fails with error 1143 (column access denied) and `SELECT * FROM grievances` fails with error 1142, while `v_grievance_report` returns NULL in place of the student of an anonymous grievance. The complete system test suite was run with the application connected as `scs_app` and passed.'),

  h2('4.2 Description of Important Coding Segments'),
  p('The complete source code (Section 4.3) is commented. The most important segments are explained below.'),
  h3('4.2.1 Database connection'),
  p('All database access goes through one factory method. Connection settings come from `db.properties` and can be overridden by environment variables, so passwords need not be stored in the source code. Every caller uses try-with-resources, so connections, statements and result sets are always closed, even when an exception occurs.'),
  ...code(excerpt('src/main/java/com/scs/util/DBConnection.java', 'public static Connection getConnection()')),
  h3('4.2.2 Password hashing'),
  p('Passwords are hashed with PBKDF2-HMAC-SHA256, 65,536 iterations and a random 16-byte salt per password, using only the JDK. The stored value contains the iteration count, so the cost can be increased later without breaking old passwords. Verification uses a constant-time comparison (`MessageDigest.isEqual`) to avoid timing attacks.'),
  ...code(excerpt('src/main/java/com/scs/util/PasswordUtil.java', 'public static String hash(String password)')),
  ...code(excerpt('src/main/java/com/scs/util/PasswordUtil.java', 'public static boolean verify(String password, String stored)')),
  h3('4.2.3 Authentication and role-based access filter'),
  p('Every request (except the login page and static files) passes through AuthFilter. It sends anonymous users to the login page, reloads the user from the database so that deactivation and role changes take effect at once, adds security headers, and checks the URL area against the role.'),
  ...code(excerpt('src/main/java/com/scs/filter/AuthFilter.java', 'static boolean isAllowed(String path, User user)')),
  h3('4.2.4 Login with protection against session fixation'),
  p('After a successful login the old session is invalidated and a new one is created, so a session id known to an attacker before login becomes useless. Failed attempts are counted per session, and login is blocked after five failures.'),
  ...code(linesBetween('src/main/java/com/scs/controller/LoginServlet.java', 'User user = userDAO.findByEmail', 'redirect(req, res, user.getRole().home());')),
  h3('4.2.5 CSRF protection'),
  p('A random 256-bit token is stored in each session and added to every form as a hidden field. Every POST request must return the same token, compared in constant time; forged requests from other websites cannot know it.'),
  ...code(linesBetween('src/main/java/com/scs/filter/CsrfFilter.java', 'String token = (String) session.getAttribute("csrfToken");', 'chain.doFilter(request, response);')),
  h3('4.2.6 Creating a user in one transaction (polymorphism)'),
  p('A new user needs a row in `users` and a row in `students` or `teachers`. Both inserts run in one transaction; if either fails, both are rolled back. The method works for any subclass of User.'),
  ...code(excerpt('src/main/java/com/scs/dao/UserDAO.java', 'public int create(User u)')),
  h3('4.2.7 Approving notes without lost updates'),
  p('The review statement only changes notes that are still PENDING. If two teachers review the same note at the same time, only the first update succeeds; the second teacher is told it has already been reviewed.'),
  ...code(excerpt('src/main/java/com/scs/dao/NoteDAO.java', 'public boolean review(int noteId, String newStatus')),
  h3('4.2.8 Checking that a substitute is free'),
  ...code(linesBetween('src/main/java/com/scs/service/TimetableService.java', 'if (TimetableSlot.SUBSTITUTION.equals(type)) {', 'newRoom = null;')),
  h3('4.2.9 Validating one mark and computing the grade'),
  ...code(excerpt('src/main/java/com/scs/service/ResultService.java', 'private void applyEntry(Assessment a, Result r')),
  ...code(excerpt('src/main/java/com/scs/util/GradeUtil.java', 'public static String gradeFor(double percent)')),
  h3('4.2.10 Background SMS dispatcher'),
  p('The dispatcher runs on its own daemon thread. It claims due messages, sends each through the configured gateway and records the result. Exceptions are caught so that one bad message can never stop the scheduler.'),
  ...code(excerpt('src/main/java/com/scs/sms/SmsDispatcher.java', 'static void processDue()')),
  ...code(excerpt('src/main/java/com/scs/dao/ParentNotificationDAO.java', 'public void markFailedAttempt(int id, int attempts')),
  h3('4.2.11 Safe output in JSP pages'),
  p('All user-entered text is written with `<c:out>`, which converts <, >, &, \' and " into HTML entities, so text such as `<script>` is displayed rather than executed. Every form carries the CSRF token.'),
  ...code(linesBetween('src/main/webapp/WEB-INF/views/doubts/view.jsp', '<h2>${replies.size()}', '<div style="white-space:pre-wrap; line-height:1.6"><c:out value="${r.content}" /></div>')),

  h2('4.3 Complete Project Coding'),
  p(`The complete source code of the project is listed below: ${files.length} files with ${loc.toLocaleString('en-IN')} lines (Java, JSP, CSS, XML, properties and the data-generation script), in addition to the SQL scripts already listed in Section 4.1. Files are grouped as configuration, utility classes, model, DAO, service, SMS, filter, listener, controller, views, style sheet and unit tests.`),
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
