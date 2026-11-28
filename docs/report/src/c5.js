// Chapter 5: Standardization of the coding
const { p, h1, h2, h3, bullets, table, code } = require('./lib');

module.exports = () => [
  ...h1('Standardization of the Coding'),
  p('A common set of coding standards was followed in all seven increments, so that the code of every module looks and behaves the same way. This makes the project easier to read, test, maintain and extend.'),
  h2('5.1 Coding Standards and Naming Conventions'),
  ...table('Naming conventions', ['Element', 'Convention', 'Examples'], [
    ['Packages', 'Lower case, by layer', 'com.scs.controller, com.scs.dao, com.scs.service'],
    ['Classes', 'PascalCase nouns; suffix shows the layer', 'TimetableService, NoteDAO, CrNotesServlet, AuthFilter'],
    ['Methods', 'camelCase verbs', 'findPendingForTeacher(), saveChange(), normalizePhone()'],
    ['Boolean methods', 'is / has / can prefix', 'isResolved(), hasClass(), canManageClass()'],
    ['Constants', 'UPPER_CASE, static final', 'MAX_ATTEMPTS, MAX_SIZE, PASS_PERCENT'],
    ['Variables', 'camelCase, meaningful', 'classId, subjectId, uploader, weekStart'],
    ['Database tables / columns', 'snake_case, plural table names', 'teacher_assignments, change_date, is_anonymous'],
    ['Constraints and indexes', 'Prefix shows the type', 'fk_note_class, uk_result, idx_pn_status, chk_tt_time'],
    ['JSP files', 'Lower case with hyphens, one folder per module', 'results/marks.jsp, student/cr-notes.jsp'],
    ['URLs', 'Lower case, module first, action last', '/results/marks/save, /teacher/notes/review'],
  ], [24, 34, 42], { size: 19 }),
  h3('5.1.1 Formatting and structure'),
  ...bullets([
    'One public class per file; four-space indentation; opening braces on the same line; lines kept short enough to read without scrolling.',
    'Each class starts with a Javadoc comment saying what it is for and which module it belongs to (for example `/** MODULE 2 - data access for academic notes. */`).',
    'Every servlet lists the URLs and HTTP methods it handles in its class comment, so the request map can be read from the code.',
    'Fields are private; dependencies (DAOs, services) are private final fields created once per servlet.',
    'SQL keywords are written in upper case, columns are always listed explicitly in INSERT statements, and SQL text is kept as constants inside DAOs only.',
    'JSP pages contain no Java code (no scriptlets); only JSTL tags and EL expressions are used.',
  ]),
  h3('5.1.2 Commenting standard'),
  p('Comments explain *why* something is done, not what each statement does. The example below shows the standard header of a service class and a comment on a non-obvious rule:'),
  ...code(`/**
 * MODULE 3 - Timetable rules.
 *  - Weekly timetable is stored class-wise and subject-wise; the teacher of a period is the
 *    subject teacher assigned to that class (Teaching Assignments).
 *  - No two periods of a class, and no two periods of a teacher, may overlap.
 *  - One-day changes: SUBSTITUTION (substitute must be free), CANCELLED, ROOM_CHANGE.
 */
public class TimetableService {
    ...
    // a period that is cancelled, or handed to someone else that day, does not keep them busy
    boolean freed = busy.isCancelled() || (busy.isSubstituted() && !busy.isCovering());`),

  h2('5.2 Code Efficiency'),
  ...table('Efficiency measures', ['Measure', 'Where and why'], [
    ['Indexes on frequent queries', 'Sixteen secondary indexes plus primary and unique keys (Section 3.4.2), e.g. idx_notif_user for the unread count shown on every page.'],
    ['No "N+1" queries in lists', 'List pages fetch counts in the same SELECT using sub-queries (e.g. reply count, me-too count and "teacher answered" for each doubt), instead of one extra query per row.'],
    ['Week grid in two queries', 'A whole week of a class timetable is built from one query for the weekly periods and one for that week\'s changes; the merge is done in memory.'],
    ['Bulk inserts with INSERT ... SELECT', 'Notifying a whole class or the whole school is a single SQL statement, not a loop of inserts.'],
    ['JDBC batches in one transaction', 'Saving a marks sheet or remarks for several students uses addBatch()/executeBatch() inside one transaction.'],
    ['Background processing', 'SMS sending happens on a separate thread, so saving a remark returns immediately even if the SMS provider is slow.'],
    ['Streaming file downloads', 'Files are copied directly from disk to the response stream (Files.copy) without being loaded fully into memory.'],
    ['Post/Redirect/Get', 'Avoids repeated form submissions and duplicate database writes when a page is refreshed.'],
    ['Light pages', 'One small CSS file, no JavaScript frameworks; pages render quickly on slow phones.'],
    ['Deliberately slow password hashing', 'PBKDF2 with 65,536 iterations costs about 30-40 ms per login on the test machine: negligible for users, but very expensive for an attacker guessing passwords.'],
  ], [26, 74], { size: 19 }),
  p('Measured response times of the main pages are given in Section 6.6. A further improvement for larger schools would be a JDBC connection pool (a Tomcat JNDI DataSource) instead of opening a connection per operation; the DBConnection class is the only place that would need to change.'),

  h2('5.3 Error Handling'),
  ...table('Error handling strategy', ['Type of error', 'How it is handled', 'What the user sees'], [
    ['Invalid input (validation)', 'Checked in the service layer before any database change; method returns an error message', 'The same form again with a red message and the values typed so far'],
    ['Not logged in / session expired', 'AuthFilter redirects to /login (session timeout 30 minutes)', 'Login page'],
    ['Not allowed (wrong role or not own data)', 'res.sendError(403, reason)', '"Access denied" page with the reason'],
    ['Record not found / bad id', 'res.sendError(404, ...); ids parsed with Validator.toInt (no exception)', '"Page not found" page'],
    ['Database error (SQLException)', 'Logged with full stack trace on the server; transaction rolled back; rethrown as ServletException with a safe message', 'Generic "Something went wrong" page (no technical details are revealed)'],
    ['Any other exception', '<error-page> mapping for java.lang.Throwable in web.xml', 'Generic error page'],
    ['File problems', 'Type and size checked first; if the database insert fails after saving, the file is deleted', 'Message such as "File type not allowed"'],
    ['Concurrent change', 'Conditional UPDATE returns 0 rows', '"This note has already been reviewed."'],
    ['SMS gateway failure', 'Result recorded; retried after 1 and 5 minutes; FAILED after 3 attempts; dispatcher catches all exceptions', 'Status shown to student / teacher / admin; admin can retry'],
    ['Server restart during sending', 'Messages left in SENDING are reset to PENDING when the application starts', 'Nothing - the SMS is sent after the restart'],
  ], [22, 46, 32], { size: 18 }),
  p('The common database error handler in BaseServlet logs the real cause and hides it from the user:'),
  ...code(`protected ServletException dbError(Exception e) {
    log("Database error", e);                        // full stack trace in the server log
    return new ServletException("A database error occurred. Please try again later.", e);
}`),

  h2('5.4 Parameter Calling and Passing'),
  ...table('How parameters are passed between layers', ['From -> To', 'Mechanism', 'Example'], [
    ['Browser -> Servlet', 'HTTP request parameters (form fields, query string, multipart parts)', 'req.getParameter("subjectId"), req.getPart("file")'],
    ['Servlet -> Service', 'Method arguments: primitives / wrappers by value, objects by reference', 'service.saveChange(user, slotId, date, type, substituteId, newRoom, note)'],
    ['Service -> DAO', 'Model objects or typed values', 'noteDAO.create(note), dao.findChanges(from, to, classId)'],
    ['DAO -> Database', 'PreparedStatement positional parameters (?) - never string concatenation of values', 'ps.setInt(1, classId); ps.setObject(2, date)'],
    ['Generic DAO helper', 'Java varargs Object... params bound in order', 'query(SELECT + "WHERE n.note_id = ?", id)'],
    ['Service -> Servlet (result)', 'Return value: null = success, String = error message; or a small result object', 'String err = service.review(...); UploadResult r = service.upload(...)'],
    ['Servlet -> JSP', 'Request attributes read with EL', 'req.setAttribute("notes", list)  ->  ${notes}'],
    ['Across requests', 'Session attributes: logged-in user, CSRF token, one-time flash message', 'session.getAttribute("user")'],
    ['Configuration -> code', 'Properties files, overridable by environment variables', 'SMS_PROVIDER=http, DB_PASSWORD=...'],
  ], [20, 42, 38], { size: 18 }),
  p('Servlets never pass raw request objects to DAOs, and DAOs never receive SQL fragments built from user input. The only dynamic SQL is the choice of fixed filter clauses (for example adding `AND n.status = ?` when a status filter is chosen); the values themselves are always bound as parameters.'),

  h2('5.5 Validation Checks'),
  p('Validation is done twice: in the browser (HTML5 required, maxlength, type="email", type="date", type="time", accept for files) for quick feedback, and **always again on the server**, because browser checks can be bypassed. The server-side checks are listed below.'),
  ...table('Server-side validation checks', ['Data / action', 'Validation rule', 'Error message shown'], [
    ['Login', 'Both fields required; max 5 failures per session', 'Please enter both username and password / Too many failed attempts'],
    ['User e-mail', 'Valid e-mail pattern; unique (excluding the user being edited)', 'Another user already uses this email address.'],
    ['Password (new / reset)', 'At least 8 characters with a letter and a digit; confirmation must match; current password must be correct', 'Password must be at least 8 characters ...'],
    ['Phone numbers', '7-15 digits, spaces, + and - only', 'Phone number is not valid.'],
    ['Student', 'Roll number and class required; roll unique within the class', 'Roll number is required. / Please select a class.'],
    ['Uploads (all modules)', 'Extension in the allowed list; size 10 MB or less', 'File type not allowed. / File is too large (maximum 10 MB).'],
    ['Notes', 'Title required (max 200); file or text required; teacher must teach the class-subject; CR subject must be taught in own class', 'Please attach a file or type the note content.'],
    ['Note rejection', 'Reason required', 'Please give a reason when rejecting notes.'],
    ['Timetable period', 'Day 1-6; valid times; start before end; subject has a teacher; no class or teacher overlap', 'Clash: the class already has ... / End time must be after start time.'],
    ['One-day change', 'Today or later; date on the period\'s weekday; substitute active, different and free; room for room change; note max 300', 'This period is on Mondays; please choose a Monday.'],
    ['Notice', 'Title, text and category required; class required for class notices; teacher only for own classes; subject taught in class; expiry not in the past', 'You can only post notices for classes you teach.'],
    ['Doubt / reply', 'Subject taught in the class; title max 200; text max 5000; reply not empty', 'Please choose a subject taught in your class.'],
    ['Grievance', 'Title, description, category required; max 5 per 24 h; admin status / priority / authority from fixed lists; remark required to forward, resolve or reject', 'Please add a remark for the student ...'],
    ['Assessment', 'Title (max 100) and type required; valid date not more than a year ahead; max marks 1-1000; max marks fixed once marks exist', 'Maximum marks must be a number between 1 and 1000.'],
    ['Marks / CSV', '0 to max; at most one decimal; roll in class; no duplicate roll; remark max 200', 'Roll 3: marks must be between 0 and 25'],
    ['Remark', 'Teacher teaches the class; at least one student, all in the class; type from list; text required, max 500; subject taught by the teacher', 'One of the selected students is not in this class.'],
    ['All POST forms', 'CSRF token must match the session token', 'Invalid or expired form. Please reload the page ...'],
    ['Redirect after timetable change', '"back" URL must start with /timetable (no external URL)', '- (falls back to /timetable)'],
  ], [20, 46, 34], { size: 17 }),
];
