// Chapter 3: System Design
const { p, h1, h2, h3, h4, bullets, table, fig, code, nextFig } = require('./lib');
const S = require('./schema.json');

// ---- column descriptions for the data dictionary
const DESC = {
  'departments.dept_id': 'Department identifier', 'departments.dept_name': 'Department name (unique)',
  'users.user_id': 'User identifier (also student_id / teacher_id)', 'users.name': 'Full name', 'users.email': 'Login username, stored in lower case, unique',
  'users.password_hash': 'PBKDF2 hash: iterations:salt:hash (never plain text)', 'users.phone': 'Contact number', 'users.role': 'STUDENT, TEACHER or ADMIN',
  'users.active': 'FALSE = account deactivated (cannot log in)', 'users.created_at': 'Account creation time', 'users.last_login': 'Time of last successful login',
  'teachers.teacher_id': 'Same as users.user_id (1:1 specialisation)', 'teachers.dept_id': 'Department of the teacher',
  'classes.class_id': 'Class identifier', 'classes.class_name': 'Class, e.g. "10"', 'classes.section': 'Section, e.g. "A"', 'classes.teacher_id': 'Class teacher (optional)',
  'students.student_id': 'Same as users.user_id (1:1 specialisation)', 'students.roll_number': 'Roll number, unique within the class', 'students.class_id': 'Class of the student',
  'students.is_cr': 'TRUE = Class Representative', 'students.parent_name': 'Parent / guardian name', 'students.parent_phone': 'Parent mobile number for SMS',
  'subjects.subject_id': 'Subject identifier', 'subjects.name': 'Subject name', 'subjects.dept_id': 'Department offering the subject',
  'teacher_assignments.assignment_id': 'Assignment identifier', 'teacher_assignments.teacher_id': 'Subject teacher', 'teacher_assignments.class_id': 'Class taught',
  'teacher_assignments.subject_id': 'Subject taught (one teacher per class-subject)',
  'notes.note_id': 'Note identifier', 'notes.class_id': 'Class the note is for', 'notes.subject_id': 'Subject of the note', 'notes.title': 'Title of the note',
  'notes.content': 'Typed notes / description', 'notes.file_name': 'Original file name shown to users', 'notes.stored_name': 'Random file name on disk (UUID)',
  'notes.file_size': 'File size in bytes', 'notes.content_type': 'MIME type sent by the browser', 'notes.uploaded_by': 'Teacher or CR who uploaded',
  'notes.upload_date': 'Upload time', 'notes.status': 'PENDING, APPROVED or REJECTED', 'notes.reviewed_by': 'Teacher who approved / rejected',
  'notes.reviewed_at': 'Time of review', 'notes.review_comment': 'Reason / comment given by the reviewer',
  'notifications.notification_id': 'Notification identifier', 'notifications.user_id': 'Recipient', 'notifications.message': 'Text shown to the user',
  'notifications.link': 'Page to open (relative URL)', 'notifications.is_read': 'TRUE after "mark all as read"', 'notifications.created_at': 'Creation time',
  'timetable.timetable_id': 'Period identifier', 'timetable.class_id': 'Class', 'timetable.day_of_week': '1 = Monday ... 6 = Saturday', 'timetable.start_time': 'Period start',
  'timetable.end_time': 'Period end (after start)', 'timetable.subject_id': 'Subject taught', 'timetable.teacher_id': 'Teacher (from teaching assignment)', 'timetable.room': 'Room',
  'timetable_changes.change_id': 'Change identifier', 'timetable_changes.timetable_id': 'Period that is changed', 'timetable_changes.change_date': 'Date on which the change applies',
  'timetable_changes.change_type': 'SUBSTITUTION, CANCELLED or ROOM_CHANGE', 'timetable_changes.substitute_teacher_id': 'Substitute (for SUBSTITUTION)',
  'timetable_changes.new_room': 'New room (for ROOM_CHANGE)', 'timetable_changes.note': 'Note for students', 'timetable_changes.created_by': 'User who recorded the change',
  'timetable_changes.created_at': 'Time recorded',
  'notices.notice_id': 'Notice identifier', 'notices.title': 'Title', 'notices.content': 'Notice text', 'notices.category': 'GENERAL, ACADEMIC, EXAM, EVENT, COMPETITION, CLUB, SPORTS, HOLIDAY',
  'notices.scope': 'SCHOOL (all) or CLASS', 'notices.class_id': 'Target class for CLASS notices', 'notices.subject_id': 'Subject for subject-related notices',
  'notices.pinned': 'Shown at the top', 'notices.expiry_date': 'Hidden from students after this date', 'notices.file_name': 'Attachment original name',
  'notices.stored_name': 'Attachment random name on disk', 'notices.file_size': 'Attachment size', 'notices.posted_by': 'Author', 'notices.posted_date': 'Time posted',
  'notices.updated_at': 'Time of last edit',
  'doubts.doubt_id': 'Doubt identifier', 'doubts.class_id': 'Class (tag)', 'doubts.subject_id': 'Subject (tag)', 'doubts.student_id': 'Student who asked',
  'doubts.title': 'Short question', 'doubts.description': 'Details of the doubt', 'doubts.status': 'OPEN or RESOLVED', 'doubts.file_name': 'Attachment original name',
  'doubts.stored_name': 'Attachment random name', 'doubts.file_size': 'Attachment size', 'doubts.created_at': 'Time asked', 'doubts.resolved_at': 'Time resolved',
  'doubt_replies.reply_id': 'Reply identifier', 'doubt_replies.doubt_id': 'Doubt replied to', 'doubt_replies.user_id': 'Student or teacher who replied',
  'doubt_replies.content': 'Reply text', 'doubt_replies.is_accepted': 'TRUE for the accepted answer', 'doubt_replies.created_at': 'Time of reply',
  'doubt_upvotes.doubt_id': 'Doubt', 'doubt_upvotes.user_id': 'Classmate who has the same doubt',
  'grievances.grievance_id': 'Identifier (shown as GRV-nnnn)', 'grievances.student_id': 'Submitting student (never displayed if anonymous)', 'grievances.title': 'Title',
  'grievances.description': 'Description of the problem', 'grievances.category': 'ACADEMIC, INFRASTRUCTURE, TRANSPORT, CANTEEN, SAFETY, OTHER',
  'grievances.is_anonymous': 'TRUE = identity hidden from everyone', 'grievances.status': 'SUBMITTED, UNDER_REVIEW, FORWARDED, RESOLVED, REJECTED, WITHDRAWN',
  'grievances.priority': 'LOW, MEDIUM or HIGH (set by administrator)', 'grievances.routed_to': 'Authority it was forwarded to', 'grievances.file_name': 'Photo original name',
  'grievances.stored_name': 'Photo random name', 'grievances.file_size': 'Photo size', 'grievances.submission_date': 'Time submitted', 'grievances.updated_at': 'Time of last update',
  'grievances.closed_at': 'Time resolved / rejected / withdrawn',
  'grievance_updates.update_id': 'Timeline entry identifier', 'grievance_updates.grievance_id': 'Grievance', 'grievance_updates.user_id': 'Author of the entry',
  'grievance_updates.old_status': 'Status before (NULL for comments)', 'grievance_updates.new_status': 'Status after (NULL for comments)',
  'grievance_updates.remark': 'Remark / comment visible to the student', 'grievance_updates.created_at': 'Time of entry',
  'assessments.assessment_id': 'Assessment identifier', 'assessments.class_id': 'Class', 'assessments.subject_id': 'Subject', 'assessments.title': 'e.g. "Unit Test 1"',
  'assessments.exam_type': 'CLASS_TEST, UNIT_TEST, MID_TERM or FINAL', 'assessments.exam_date': 'Date of the test', 'assessments.max_marks': 'Maximum marks (> 0)',
  'assessments.published': 'TRUE = visible to students', 'assessments.published_at': 'Time published', 'assessments.created_by': 'Teacher / admin who created it',
  'assessments.created_at': 'Creation time',
  'results.result_id': 'Result identifier', 'results.assessment_id': 'Assessment', 'results.student_id': 'Student', 'results.marks': 'Marks (NULL if absent)',
  'results.is_absent': 'TRUE if absent', 'results.grade': 'Grade A1 ... E computed from %', 'results.remarks': 'Teacher\'s remark on the result',
  'results.teacher_id': 'Who entered / last changed the marks', 'results.updated_at': 'Time of last change',
  'remarks.remark_id': 'Remark identifier', 'remarks.student_id': 'Student', 'remarks.teacher_id': 'Teacher who wrote it', 'remarks.subject_id': 'Optional subject',
  'remarks.remark_type': 'APPRECIATION, ACADEMIC, HOMEWORK, BEHAVIOUR, ATTENDANCE, GENERAL', 'remarks.content': 'Remark text (max 500)',
  'remarks.notify_parent': 'TRUE = SMS requested', 'remarks.created_at': 'Time written', 'remarks.seen_at': 'When the student first saw it',
  'parent_notifications.notification_id': 'Message identifier', 'parent_notifications.remark_id': 'Remark that caused it (kept NULL if remark deleted)',
  'parent_notifications.student_id': 'Student whose parent is informed', 'parent_notifications.phone': 'Normalised number, e.g. +91XXXXXXXXXX',
  'parent_notifications.message': 'SMS text', 'parent_notifications.channel': 'SMS', 'parent_notifications.status': 'PENDING, SENDING, SENT, FAILED, SKIPPED',
  'parent_notifications.simulated': 'TRUE if sent in simulated mode', 'parent_notifications.attempts': 'Number of send attempts (max 3)',
  'parent_notifications.next_attempt_at': 'Earliest time of next attempt (back-off)', 'parent_notifications.provider_response': 'Response or error from the gateway',
  'parent_notifications.created_at': 'Time queued', 'parent_notifications.sent_at': 'Time delivered to the gateway',
};
const fkset = new Set(S.fks.map(f => f[0] + '.' + f[1]));
const short = t => t.replace(/^enum\((.*)\)$/, (m, v) => 'ENUM(' + v.split(',').length + ' values)').replace(/^tinyint\(1\)$/, 'BOOLEAN').toUpperCase();
function dict(t) {
  const rows = S.columns[t].map(c => {
    let k = c.key === 'PRI' ? 'PK' : (c.key === 'UNI' ? 'UK' : '');
    if (fkset.has(t + '.' + c.name)) k = (k ? k + ', ' : '') + 'FK';
    const extra = [c.default && c.default !== 'NULL' ? 'Default ' + c.default.replace(/current_timestamp\(\)/i, 'CURRENT_TIMESTAMP') : '', c.extra.replace('DEFAULT_GENERATED', '').trim()].filter(Boolean).join('; ');
    return [c.name, short(c.type), c.null === 'YES' ? 'Yes' : 'No', k, extra.replace(/auto_increment/i, 'AUTO_INCREMENT').replace(/on update current_timestamp\(\)/i, 'ON UPDATE CURRENT_TIMESTAMP'), DESC[t + '.' + c.name] || ''];
  });
  return table(`Data dictionary - ${t} (${S.counts[t]} sample rows)`, ['Column', 'Type', 'Null', 'Key', 'Default / extra', 'Description'], rows, [19, 17, 7, 8, 17, 32], { size: 17 });
}

module.exports = () => [
  ...h1('System Design'),
  p('System design converts the requirements and analysis models of Chapter 2 into the structure that was actually built: the architecture, the modules and classes, the database, the algorithms and the user interface. It also defines the test cases used to check the design.'),

  h2('3.1 System Architecture'),
  p('The system uses a **three-tier, layered MVC (Model-View-Controller) architecture** inside one Java web application. The architecture is shown in ' + nextFig() + '.'),
  ...bullets([
    '**Presentation tier** - JSP pages (views) with JSTL, rendered in the user\'s browser. Views are stored under `WEB-INF/views`, so a browser can never open a JSP directly; it must go through a controller.',
    '**Application tier** - inside Apache Tomcat: three **filters** (character encoding, authentication/authorisation and CSRF) run before every request; **controllers** (servlets) read and validate parameters; **services** apply business rules and permissions; **DAOs** perform all SQL; **model** classes carry data between layers.',
    '**Data tier** - a MySQL database accessed only through JDBC with prepared statements, using a dedicated low-privilege account (`scs_app`).',
    '**Background services** - a scheduled SMS dispatcher thread, started and stopped with the application by a listener, sends queued parent messages through an SMS gateway.',
  ]),
  ...fig('architecture.png', 'Layered MVC architecture of the system', undefined, 6.5),
  ...fig('deployment.png', 'Deployment diagram', undefined, 2.6),
  ...table('Java packages and their responsibilities', ['Package', 'Contents', 'Responsibility'], [
    ['com.scs.controller', 'BaseServlet + 21 servlets', 'Receive requests, read parameters, call services, forward to views or redirect (PRG).'],
    ['com.scs.service', 'NoteService, TimetableService, NoticeService, DoubtService, GrievanceService, ResultService, RemarkService', 'Business rules, permission checks, validation, notifications.'],
    ['com.scs.dao', '12 DAO classes', 'All SQL (PreparedStatement), transactions, mapping of rows to objects.'],
    ['com.scs.model', '22 model classes and the Role enum', 'Data carried between layers; small derived values for the views.'],
    ['com.scs.filter', 'AuthFilter, CsrfFilter', 'Authentication, role-based URL access, CSRF protection, security headers.'],
    ['com.scs.sms', 'SmsGateway, LogSmsGateway, HttpSmsGateway, SmsConfig, SmsDispatcher', 'Parent notification channel and background sending.'],
    ['com.scs.listener', 'AppLifecycleListener', 'Start / stop the SMS dispatcher with the web application.'],
    ['com.scs.util', 'DBConnection, PasswordUtil, Validator, FileStorage, GradeUtil, AppClock', 'Shared utilities.'],
    ['WEB-INF/views', '42 JSP pages and fragments in 12 folders', 'User interface.'],
    ['db/', 'schema.sql, seed.sql, access_rights.sql, tools/', 'Database creation, sample data, users and privileges.'],
  ], [20, 38, 42], { size: 19 }),

  h2('3.2 Modularisation Details'),
  p('The system is divided into seven functional modules, exactly as in the synopsis, plus a set of common services used by all modules (' + nextFig() + '). Each module has its own servlet(s), service, DAO(s), model classes, JSP folder and database tables, so modules are **loosely coupled** and **highly cohesive**. Modules communicate only through shared tables (for example, teaching assignments) and the common notification service.'),
  ...fig('module_hierarchy.png', 'Module hierarchy chart', undefined, 4.6),
  ...table('Modules and their components', ['Module', 'Controllers (servlets)', 'Service / DAO', 'Tables', 'Views'], [
    ['1 Authentication & Role Management', 'LoginServlet, LogoutServlet, HomeServlet, DashboardServlet, ProfileServlet, AdminUserServlet, AdminAssignmentServlet, NotificationServlet', 'UserDAO, MasterDAO, AssignmentDAO, NotificationDAO; AuthFilter, CsrfFilter', 'users, students, teachers, departments, classes, subjects, teacher_assignments, notifications', 'auth/*, admin/*, */dashboard, common/*'],
    ['2 Academic Notes', 'TeacherNotesServlet, CrNotesServlet, StudentNotesServlet, NoteFileServlet, AdminNotesServlet', 'NoteService; NoteDAO', 'notes', 'teacher/notes*, student/notes, student/cr-notes, notes/view, admin/notes'],
    ['3 Timetable & Notices', 'TimetableServlet, TimetableManageServlet, TimetableChangeServlet, NoticeServlet', 'TimetableService, NoticeService; TimetableDAO, NoticeDAO', 'timetable, timetable_changes, notices', 'timetable/*, notices/*'],
    ['4 Doubt Discussion', 'DoubtServlet', 'DoubtService; DoubtDAO', 'doubts, doubt_replies, doubt_upvotes', 'doubts/*'],
    ['5 Grievance Redressal', 'GrievanceServlet', 'GrievanceService; GrievanceDAO', 'grievances, grievance_updates', 'grievances/*'],
    ['6 Result Viewing', 'ResultServlet', 'ResultService; ResultDAO; GradeUtil', 'assessments, results', 'results/*'],
    ['7 Remarks & Notification', 'RemarkServlet', 'RemarkService; RemarkDAO, ParentNotificationDAO; sms package', 'remarks, parent_notifications', 'remarks/*'],
  ], [16, 28, 22, 19, 15], { size: 17 }),
  h3('3.2.1 Module descriptions (input - processing - output)'),
  ...table('Input, processing and output of each module', ['Module', 'Input', 'Processing', 'Output'], [
    ['1', 'E-mail, password; user details from the administrator', 'Verify PBKDF2 hash, create a new session, identify role; check role and active status on every request', 'Role dashboard; "Access denied" for disallowed pages; updated accounts'],
    ['2', 'Notes from teacher or CR; approval decision', 'Validate file and class-subject; PENDING for CR, APPROVED for teacher; approve / reject with reason', 'Approved notes for download; notification to CR and teacher'],
    ['3', 'Weekly periods; one-day changes; notices', 'Clash detection; substitute availability; apply changes to the week; select relevant, unexpired notices', 'Week grid with changes; teacher schedule; notices; notifications'],
    ['4', 'Doubt, replies, accept / resolve, me-too', 'Tag by class and subject; restrict to class; store replies; one accepted answer', 'Doubt threads; search results; notifications'],
    ['5', 'Grievance with anonymity flag; administrator actions', 'Rate limit; store with status; mask identity in SQL; timeline; routing', 'Reference number; status timeline; grievance report'],
    ['6', 'Assessment details; marks grid or CSV', 'Validate all entries; compute % and grade; transaction; publish', 'Read-only subject-wise results; class statistics'],
    ['7', 'Remark for students; notify flag', 'Store remark; normalise phone; compose SMS; outbox; background send with retry', 'Student diary; parent SMS; delivery log'],
  ], [7, 25, 40, 28], { size: 18 }),

  // ------------------------------------------------------------------ integrity
  h2('3.3 Data Integrity and Constraints'),
  p('Integrity is enforced at two levels: by the **database** (so that no program, not even a faulty one, can store invalid data) and by the **application** (so that users get clear messages before the database would reject anything).'),
  h3('3.3.1 Entity integrity'),
  p(`Every table has a primary key: an AUTO_INCREMENT surrogate key for most tables, the shared user_id for the 1:1 specialisations (students, teachers), and a composite key (doubt_id, user_id) for doubt_upvotes. Primary keys are never NULL and never reused.`),
  h3('3.3.2 Referential integrity'),
  p(`All ${S.fks.length} relationships are declared as FOREIGN KEY constraints with an explicit ON DELETE rule. CASCADE is used where child rows have no meaning without the parent (e.g. replies of a deleted doubt). SET NULL is used where the history should be kept (e.g. the SMS log when a remark is deleted, or a note's reviewer). RESTRICT, the default, is used where deletion must be prevented (e.g. a subject that is still used by notes).`),
  ...table('Foreign key constraints', ['Child table.column', 'Parent table.column', 'On delete'],
    S.fks.map(f => [`${f[0]}.${f[1]}`, `${f[2]}.${f[3]}`, f[5]]).sort((a, b) => a[0].localeCompare(b[0])), [42, 38, 20], { size: 17 }),
  h3('3.3.3 Domain integrity'),
  ...bullets([
    '**NOT NULL** on every mandatory column (names, titles, foreign keys of mandatory relationships, status columns).',
    '**ENUM** types restrict status and category columns to valid values only, for example notes.status (PENDING, APPROVED, REJECTED) and grievances.status (six values).',
    `**CHECK constraints**: ${S.checks.map(c => `${c[0]}.${c[1]} (${c[2]})`).join('; ')}.`,
    '**DEFAULT** values for status columns, flags and timestamps, so new rows always start in a valid state.',
    '**DECIMAL(5,1)** for marks, so that marks such as 17.5 are stored exactly (no floating-point rounding).',
  ]),
  h3('3.3.4 Unique constraints'),
  ...table('Unique constraints (business keys)', ['Table', 'Constraint', 'Columns', 'Business rule'], S.unique.map(u => [u[0], u[1], u[2], ({
    'uk_roll': 'Roll numbers are unique within a class', 'email': 'One account per e-mail (login name)', 'dept_name': 'Department names are unique',
    'uk_class': 'A class-section exists only once', 'uk_assignment': 'One subject teacher per class and subject',
    'uk_change': 'At most one change per period per date', 'uk_result': 'One result per student per assessment' })[u[1]] || '']), [20, 18, 26, 36], { size: 19 }),
  h3('3.3.5 Application-level integrity and concurrency'),
  ...bullets([
    '**Transactions**: creating a user with its student/teacher row; saving remarks with their SMS outbox rows; saving a whole marks sheet; a grievance with its timeline entry; accepting an answer (clear others, set one, resolve the doubt) - each is committed or rolled back as one unit.',
    '**Conditional updates prevent lost updates**: a note is reviewed with `UPDATE ... WHERE status = \'PENDING\'`, so two teachers cannot both decide on it; the SMS dispatcher claims a message with `UPDATE ... WHERE status = \'PENDING\'`, so a message is never sent twice; grievance updates lock the row with `SELECT ... FOR UPDATE`.',
    '**Business rules checked in the service layer** before writing: no overlapping periods for a class or teacher; substitute must be free; marks within 0 and the maximum; only listed authorities; status transitions only as in the state diagrams (Section 2.6.9).',
    '**Files and rows stay consistent**: if saving a database row fails after a file was stored, the file is deleted; when a note, notice, doubt or grievance is deleted, its file is deleted too.',
  ]),

  // ------------------------------------------------------------------ DB design
  h2('3.4 Database Design'),
  h3('3.4.1 Design decisions and normalisation'),
  ...bullets([
    '**First normal form**: every column holds a single value. Multi-valued facts are separate tables, for example the replies of a doubt (doubt_replies) and the "me too" marks (doubt_upvotes).',
    '**Second normal form**: tables with a composite key (doubt_upvotes) have no other columns; all other tables use a single-column key, so partial dependencies cannot occur.',
    '**Third normal form**: there are no transitive dependencies. For example, a student\'s class name is not stored in students but obtained from classes, and a teacher\'s department name comes from departments.',
    '**Specialisation**: common account data is in users; role-specific data is in students and teachers (1:1, sharing the key). This mirrors the User class hierarchy of the synopsis.',
    '**M:N relationships** are resolved by associative tables: teacher_assignments (teacher - class - subject) and doubt_upvotes (user - doubt).',
    '**History is never overwritten**: one-day timetable changes are stored separately from the weekly timetable, grievance status changes are stored in grievance_updates, and the SMS outbox keeps every attempt result.',
    '**Controlled redundancy**: results.grade is stored even though it can be computed, so a published grade never changes if the grading scale is changed later. timetable.teacher_id is copied from teacher_assignments when the period is created, so the history shows who actually taught.',
  ]),
  h3('3.4.2 Indexes'),
  p('Besides the primary and unique keys, secondary indexes support the most frequent queries:'),
  ...table('Secondary indexes', ['Table', 'Index', 'Columns', 'Used by'], S.index.filter(i => !i[1].startsWith('fk_')).map(i => [i[0], i[1], i[2], ({
    'idx_notes_class_status': 'Student notes list (approved notes of a class)', 'idx_notif_user': 'Unread notification count on every page',
    'idx_tt_class': 'Class week view', 'idx_tt_teacher': 'Teacher schedule, clash checks', 'idx_change_date': 'Changes in a week / upcoming changes',
    'idx_notice_scope': 'Relevant notices', 'idx_doubt_class': 'Doubt list by class, subject, status', 'idx_reply_doubt': 'Replies of a doubt',
    'idx_griev_status': 'Open grievances, report', 'idx_griev_student': 'Student\'s own grievances', 'idx_gu_griev': 'Grievance timeline',
    'idx_assess_class': 'Assessments of a class-subject', 'idx_result_student': 'Student results page', 'idx_remark_student': 'Student diary',
    'idx_remark_teacher': 'Teacher remark list', 'idx_pn_status': 'SMS dispatcher: due messages' })[i[1]] || 'Join / filter']), [20, 24, 24, 32], { size: 19 }),
  h3('3.4.3 Data dictionary'),
  p(`The data dictionary below is generated from the database itself (information_schema), so it matches the implementation exactly. There are ${S.tables.length} tables. "PK" = primary key, "FK" = foreign key, "UK" = unique key.`),
  ...S.tables.flatMap(t => dict(t)),

  // ------------------------------------------------------------------ OO / procedural design
  h2('3.5 Object-Oriented and Procedural Design'),
  h3('3.5.1 Object-oriented concepts used'),
  ...table('Object-oriented concepts and where they are used', ['Concept', 'Where it is used in the project'], [
    ['Abstraction', '`User` is an abstract class with the abstract method `getRole()`; `BaseServlet` is an abstract servlet with common helper methods.'],
    ['Inheritance', '`Student`, `Teacher`, `Administrator` extend `User`; `ClassRepresentative` extends `Student`; all servlets extend `BaseServlet`, which extends `HttpServlet`.'],
    ['Polymorphism', '`getRole()` and `getRoleLabel()` are overridden; `UserDAO.map()` returns the correct subclass for a row; the dispatcher calls `send()` on whichever `SmsGateway` implementation is configured.'],
    ['Encapsulation', 'All model fields are private with getters and setters; SQL is hidden inside DAOs; password hashing is hidden inside `PasswordUtil`.'],
    ['Interfaces', '`SmsGateway` with two implementations; servlet `Filter` and `ServletContextListener` interfaces.'],
    ['Enumerations', '`Role` enum with a method (`home()`) giving each role\'s dashboard.'],
    ['Exception handling', 'Checked `SQLException` wrapped in a `ServletException` with a safe message; try-with-resources closes every connection; rollback on failure.'],
  ], [22, 78]),
  h3('3.5.2 Design patterns used'),
  ...table('Design patterns', ['Pattern', 'Use in the project'], [
    ['Model-View-Controller', 'Servlets (controller), JSP (view), model classes (model).'],
    ['Data Access Object (DAO)', 'One DAO per group of tables; services never contain SQL.'],
    ['Intercepting Filter', 'AuthFilter and CsrfFilter process every request before servlets.'],
    ['Post/Redirect/Get', 'Every successful POST redirects, with a one-time flash message stored in the session.'],
    ['Template Method (simplified)', 'BaseServlet provides render(), redirect(), flash() and dbError() used by all servlets.'],
    ['Strategy + Factory method', 'SmsGateway.fromConfig() returns LogSmsGateway or HttpSmsGateway.'],
    ['Transactional Outbox', 'Remarks and their SMS are saved together; a background worker sends the outbox, so SMS is never lost or duplicated.'],
  ], [26, 74]),
  h3('3.5.3 Procedural design of the main algorithms'),
  h4('(a) Timetable clash detection (Module 3)'),
  ...code(`FUNCTION addSlot(user, class, day, start, end, subject, room)
    IF NOT (user is ADMIN OR user is class teacher of class)   RETURN "cannot edit"
    IF start >= end                                            RETURN "end must be after start"
    teacher := teacher_assignments[class, subject]
    IF teacher is NONE                                         RETURN "no teacher assigned"
    -- two periods overlap when  existing.start < new.end  AND  existing.end > new.start
    IF EXISTS period P of class   on day with P.start < end AND P.end > start  RETURN "class clash"
    IF EXISTS period P of teacher on day with P.start < end AND P.end > start  RETURN "teacher clash"
    INSERT period (class, day, start, end, subject, teacher, room)
END`),
  h4('(b) Substitute availability on a date (Module 3)'),
  ...code(`FUNCTION isFree(substitute, date, slot)
    busy := teacherDay(substitute, date)      -- own weekly periods of that weekday with that date's changes
                                              -- + periods the substitute already covers on that date
    FOR EACH period B IN busy
        freed := B.cancelled OR (B.substituted AND NOT B.covering)   -- own period handed to someone else
        IF B.slotId != slot.slotId AND NOT freed AND B.overlaps(slot.start, slot.end)
            RETURN false (report B)
    RETURN true
END`),
  h4('(c) Building the week grid (Module 3)'),
  ...code(`monday := date WITH previous-or-same MONDAY
weekly  := all periods of the class                   (1 query)
changes := changes of the class between monday and monday+5, indexed by (slotId, date)   (1 query)
FOR i IN 0..5:  day := monday + i
    cells[i] := [ P.onDate(day, changes[(P.id, day)])  FOR P IN weekly WHERE P.dayOfWeek = day.dayOfWeek ]
rows := group all cells by "start - end" time, sorted by time  -> grid shown with changed periods highlighted`),
  h4('(d) Marks validation, grading and CSV import (Module 6)'),
  ...code(`FOR EACH line IN csv (skip blank lines, an optional header and an Excel BOM)
    roll, marks, remark := split(line, ",", 3), trimmed, quotes removed
    IF roll not in class             -> error "no active student with roll number ..."
    IF roll seen before in this file -> error "appears twice"
    IF marks = "AB"                  -> absent
    ELSE IF marks not matching \\d{1,4}(\\.\\d)?  -> error "not a valid number"
    ELSE IF marks < 0 OR marks > max -> error "must be between 0 and max"
    ELSE percent := round(marks * 100 / max, 1);  grade := A1 >=91, A2 >=81, B1 >=71, B2 >=61,
                                                         C1 >=51, C2 >=41, D >=33, else E
IF any error THEN show all errors, save NOTHING
ELSE save all rows in ONE transaction (batch upsert); IF published THEN notify students whose marks changed`),
  h4('(e) Background SMS dispatch with retry (Module 7)'),
  ...code(`EVERY 30 seconds, and immediately after a remark is saved:
    LOOP
        batch := up to 20 messages with status = PENDING and next_attempt_at <= now
        FOR EACH m IN batch:  claimed := UPDATE m SET status = SENDING, attempts = attempts + 1
                                         WHERE id = m.id AND status = PENDING   -- never sent twice
        IF nothing claimed: EXIT LOOP
        FOR EACH claimed message m:
            result := gateway.send(m.phone, m.text)        -- LogSmsGateway or HttpSmsGateway
            IF result.success: status := SENT, simulated := result.simulated, sent_at := now
            ELSE IF m.attempts < 3: status := PENDING, next_attempt_at := now + (1 min | 5 min)
            ELSE: status := FAILED          -- administrator can retry from the delivery log
ON APPLICATION START: any message left in SENDING (crash) goes back to PENDING`),
  h4('(f) Anonymity of grievances (Module 5)'),
  ...code(`SELECT g.*,
       CASE WHEN g.is_anonymous THEN NULL ELSE u.name END                         AS student_name,
       CASE WHEN g.is_anonymous THEN NULL ELSE CONCAT(c.class_name,'-',c.section) END AS class_display
FROM grievances g JOIN users u ON ... JOIN students s ON ... JOIN classes c ON ...
-- The identity is removed inside the query, so it never reaches the service, the JSP or a notification.
-- Timeline authors of anonymous grievances are returned as 'Anonymous student' in the same way.`),

  // ------------------------------------------------------------------ UI design
  h2('3.6 User Interface Design'),
  h3('3.6.1 Design principles'),
  ...bullets([
    '**Student-friendly visual identity** - a rounded, readable typeface (Nunito), a violet-to-pink gradient brand, soft cards and gentle motion, so the portal feels like an app students want to open rather than an office form. The font and icons are bundled with the application, so it works on a school LAN without Internet access.',
    '**Colour and icon per module** - every module has its own colour and icon (notes blue, timetable teal, notices amber, doubts violet, grievances red, results green, diary orange), used in the menu and on dashboard tiles, so functions are recognised at a glance. Subjects have their own colours in the timetable.',
    '**Personal welcome** - dashboards greet the user by first name according to the time of day, show quick counters (classes today, new remarks, unread notifications) and a "thought of the day" that changes daily.',
    '**Consistency** - every page has the same top bar (logo, notification bell with unread count, avatar with initials, name, role and logout), a role-specific side menu with icons and a content area.',
    '**Role-based menus** - each user sees only the functions of their role; CR-only items appear only for CRs.',
    '**Feedback** - every action ends with a coloured message (green = success, red = error, blue = information). Validation errors are shown above the form, and the values the user typed are kept.',
    '**Status at a glance** - coloured badges for status (Pending / Approved / Rejected, Open / Resolved, grievance status, Draft / Published, SMS status).',
    '**Responsive layout** - on screens narrower than 760 px the side menu becomes a horizontal menu and forms use one column, so the system works on mobile phones.',
    '**Accessibility** - real form labels, sufficient colour contrast, and text alternatives for images in documents.',
    '**Safety** - destructive actions (delete, withdraw) ask for confirmation; dangerous buttons are red.',
  ]),
  h3('3.6.2 Navigation design'),
  p(nextFig() + ' shows the navigation map. After login, each role lands on its own dashboard, from which all of its functions are one click away in the side menu.'),
  ...fig('navigation.png', 'Navigation map for each role', undefined, 6.5),
  h3('3.6.3 Screen layouts'),
  p('The main screens of the system are shown below. Further screens and report layouts are given in Chapter 8.'),
  ...fig('ui/login.jpg', 'Login screen', 5.2),
  ...fig('ui/login_error.jpg', 'Login screen showing a validation message', 5.2),
  ...fig('ui/student_dashboard.jpg', 'Student dashboard with today\'s classes and latest notices', 5.6),
  ...fig('ui/teacher_dashboard.jpg', 'Teacher dashboard', 5.6),
  ...fig('ui/admin_dashboard.jpg', 'Administrator dashboard', 5.6),
  ...fig('ui/admin_users.jpg', 'Manage users (administrator)', 5.6),
  ...fig('ui/admin_user_form.jpg', 'Edit user form with Class Representative option', 5.6),
  ...fig('ui/admin_assignments.jpg', 'Teaching assignments', 5.6),
  ...fig('ui/cr_notes.jpg', 'Class Representative - upload notes and track approval', 5.6),
  ...fig('ui/teacher_pending.jpg', 'Teacher - notes pending approval', 5.6),
  ...fig('ui/student_notes.jpg', 'Student - class notes with subject filter', 5.6),
  ...fig('ui/student_timetable.jpg', 'Student timetable week with substitution and room change', 5.6),
  ...fig('ui/teacher_schedule.jpg', 'Teacher - my schedule with a cancelled period and a covered period', 5.6),
  ...fig('ui/timetable_change.jpg', 'Recording a one-day change of a period', 5.6),
  ...fig('ui/timetable_manage.jpg', 'Editing the weekly timetable (class teacher)', 5.0, 7.0),
  ...fig('ui/notice_form.jpg', 'Posting a notice (teacher)', 5.6),
  ...fig('ui/doubt_view.jpg', 'Doubt thread with accepted teacher answer', 5.6),
  ...fig('ui/doubt_form.jpg', 'Asking a doubt', 5.6),
  ...fig('ui/grievance_form.jpg', 'Submitting a grievance with the anonymity option', 5.6),
  ...fig('ui/admin_grievance_view.jpg', 'Administrator action on a grievance with timeline', 5.6, 7.0),
  ...fig('ui/results_marks.jpg', 'Marks entry grid with CSV upload and publish', 5.6),
  ...fig('ui/remark_form.jpg', 'Writing a remark for several students', 5.6),
  ...fig('ui/mobile_dashboard.jpg', 'Student dashboard on a mobile phone (390 px wide)', 2.6),

  // ------------------------------------------------------------------ test case design
  h2('3.7 Test Case Design'),
  p('Test cases were designed together with the requirements. Unit test cases check individual classes without a database or web server. System test cases check complete functions through HTTP, exactly as a browser uses them, against a real Tomcat server and MySQL database. The execution results of **all** test cases are reported in Chapter 6; representative test case specifications are given here.'),
  h3('3.7.1 Unit test cases'),
  ...table('Unit test case specifications (representative)', ['ID', 'Class / method', 'Test data (input)', 'Expected result'], [
    ['UT-PW-02', 'PasswordUtil.verify', '"Secret123" against hash("Secret123")', 'true'],
    ['UT-PW-03', 'PasswordUtil.verify', '"secret123" against hash("Secret123")', 'false (case matters)'],
    ['UT-PW-04', 'PasswordUtil.hash', 'hash("Secret123") twice', 'Two different strings (random salt)'],
    ['UT-VA-03', 'Validator.isStrongPassword', '"Passw0rd1", "short1", "onlyletters", "12345678"', 'true, false, false, false'],
    ['UT-VA-04', 'Validator.isPhoneOrEmpty', '"", "9876543210", "98ab76"', 'true, true, false'],
    ['UT-GR-01', 'GradeUtil.gradeFor', '91, 90.9, 33, 32.9 (boundary values)', 'A1, A2, D, E'],
    ['UT-GR-02', 'GradeUtil.percent', '(11, 25), (2, 3), (5, 0)', '44.0, 66.7, 0.0'],
    ['UT-FS-01', 'FileStorage.originalName', '"C:\\Users\\x\\notes.pdf", "../../etc/a.png"', '"notes.pdf", "a.png"'],
    ['UT-FS-03', 'FileStorage.validate', 'notes.PDF, photo.jpeg, virus.exe, page.jsp', 'accepted, accepted, rejected, rejected'],
    ['UT-FS-06', 'FileStorage.resolve', '"../../etc/passwd"', 'IllegalArgumentException'],
    ['UT-RB-04', 'AuthFilter.isAllowed', '"/cr/notes" for CR, student, admin', 'true, false, false'],
    ['UT-MO-05', 'TimetableSlot.overlaps', '08:00-08:45 vs 08:30-09:00 and vs 08:45-09:30', 'true, false (back-to-back allowed)'],
    ['UT-MO-06', 'TimetableSlot.onDate', 'Slot + SUBSTITUTION change by "Ms. Mehta"', 'effective teacher "Ms. Mehta"'],
    ['UT-SV-01', 'RemarkService.normalizePhone', '"098765 43210", "+91-98765-43210"', '"+919876543210" for both'],
    ['UT-SV-02', 'RemarkService.normalizePhone', '"12345", "1234567890"', 'null (SMS skipped)'],
    ['UT-SM-02', 'HttpSmsGateway.send', 'Local fake provider returning 200 "success"', 'success, not simulated, API key and URL-encoded text received'],
    ['UT-SM-03', 'HttpSmsGateway.send', 'Fake provider returning HTTP 503', 'failure with response "HTTP 503 ..."'],
  ], [12, 24, 36, 28], { size: 18 }),
  h3('3.7.2 System test cases'),
  ...table('System test case specifications (representative)', ['ID', 'Req.', 'Pre-condition / input', 'Expected result'], [
    ['TC-01', 'FR-1.1', 'Login admin@school.edu with a wrong password', 'Message "Invalid username or password"; no session'],
    ['TC-02', 'FR-1.4', 'Student opens /admin/users', 'HTTP 403 "Access denied" page'],
    ['TC-03', 'NFR-1', 'POST /login without the CSRF token', 'HTTP 403; request rejected'],
    ['TC-04', 'FR-1.6', 'Admin deactivates a logged-in student; student opens a page', 'Student redirected to login; cannot log in again'],
    ['TC-05', 'FR-2.2', 'CR uploads notes with a .txt file', 'Note stored as PENDING; hidden from class; subject teacher notified'],
    ['TC-06', 'FR-2.5', 'CR uploads bad.exe', '"File type not allowed"; nothing stored'],
    ['TC-07', 'FR-2.3', 'Teacher rejects without a reason', '"Please give a reason when rejecting notes"'],
    ['TC-08', 'FR-2.4', 'Student of 10-B downloads a 10-A note by URL', 'HTTP 403'],
    ['TC-09', 'FR-3.2', 'Add a period overlapping a period of the same teacher in another class', '"Clash: <teacher> already teaches 9-A ..."'],
    ['TC-10', 'FR-3.4', 'Substitute a busy teacher; then cancel that teacher\'s own period and retry', 'First: "is not free"; second: saved'],
    ['TC-11', 'FR-3.6', 'Student opens the week with the substitution', 'Cell shows "Substitute: <name>" and the note'],
    ['TC-12', 'FR-3.8', 'Notice with past expiry date', 'Hidden from students; admin sees "Expired"'],
    ['TC-13', 'FR-4.2', 'Teacher who does not teach 9-A opens a 9-A doubt', 'HTTP 403'],
    ['TC-14', 'FR-4.3', 'Author accepts the teacher\'s reply', 'Doubt RESOLVED; reply shown first as "Accepted answer"; reply author notified'],
    ['TC-15', 'NFR-1', 'Doubt title "<script>alert(1)</script>"', 'Shown as text &lt;script&gt;... (no script runs)'],
    ['TC-16', 'FR-5.2', 'Anonymous grievance viewed by admin', 'No student name or class anywhere; "Anonymous student" shown'],
    ['TC-17', 'FR-5.3', 'Admin sets FORWARDED without an authority', '"Please choose the authority ..."'],
    ['TC-18', 'FR-5.7', 'Student submits a 6th grievance within 24 hours', '"You can submit at most 5 grievances in 24 hours"'],
    ['TC-19', 'FR-6.3', 'Marks 30 for an assessment out of 25', '"Roll 1: marks must be between 0 and 25"; nothing saved'],
    ['TC-20', 'FR-6.3', 'CSV with unknown roll 99, duplicate roll and marks 30', 'All three errors listed; nothing saved'],
    ['TC-21', 'FR-6.5', 'Student opens results before and after publishing', 'Before: "No results have been published yet"; after: own marks'],
    ['TC-22', 'FR-6.6', 'Student POSTs to /results/marks/save', 'HTTP 403; marks unchanged'],
    ['TC-23', 'FR-7.3', 'Remark with "notify parent" for a student without a parent phone', 'SMS status SKIPPED; teacher informed'],
    ['TC-24', 'FR-7.4', 'Real HTTP gateway returns 503 three times', 'PENDING with back-off, then FAILED; admin retry then SENT'],
  ], [9, 10, 43, 38], { size: 18 }),
];
