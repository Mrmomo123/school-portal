# A Web-Based Student-Centric School Communication and Academic Support System

BCSP-064 project. Built with Java, JSP, Servlets, JDBC and MySQL, and runs on Apache Tomcat (as the synopsis specifies).

## Module status

| # | Module (synopsis §11) | Status |
|---|---|---|
| 1 | User Authentication and Role Management | ✅ Done |
| 2 | Academic Notes Management | ✅ Done |
| 3 | Timetable and Notice Management | ✅ Done |
| 4 | Doubt Discussion | ✅ Done |
| 5 | Grievance Redressal | ✅ Done |
| 6 | Result Viewing (Read-Only) | ✅ Done |
| 7 | Remarks and Notification | ✅ Done |

## Requirements

- JDK 17 or newer
- Apache Tomcat **10.1** (uses `jakarta.servlet`; Tomcat 9 will not work)
- MySQL 8.x (or MariaDB 10.6+)
- Eclipse IDE for Enterprise Java (or IntelliJ IDEA). Maven is built into both.

## Setup

1. **Create the database, sample data and database users.** Run the three scripts in order as MySQL root:
   ```
   mysql -u root -p < db/schema.sql
   mysql -u root -p < db/seed.sql
   mysql -u root -p < db/access_rights.sql
   ```
   The application connects as the least-privilege account `scs_app` (password `ScsApp@2026`, created by
   `access_rights.sql`; change it there and in `db.properties` before real use).
2. **Check** `src/main/resources/db.properties` (`db.user` / `db.password`), or set `DB_USER` / `DB_PASSWORD` as environment variables.
   Parent SMS runs in **simulated** mode by default. See *Parent SMS configuration* below to send real SMS.
   Uploaded files go to `<your home folder>/school-portal-uploads` unless you set `upload.dir` there.
3. **Open the project in Eclipse.** Use *File → Import → Maven → Existing Maven Projects*, then choose this folder.
   Right-click the project and pick *Run As → Run on Server → Apache Tomcat v10.1*.
   Or build from the command line with `mvn package` and copy `target/school-portal.war` into Tomcat's `webapps/` folder.
4. Open <http://localhost:8080/school-portal/>.

## Demo logins (from `seed.sql`)

| Role | Username | Password |
|---|---|---|
| Administrator | admin@school.edu | Admin@123 |
| Teacher (Maths; class teacher of 10-A) | sharma@school.edu | Teacher@123 |
| Teacher (Physics/Chemistry; class teacher of 10-B) | verma@school.edu | Teacher@123 |
| Teacher (English, History; class teacher of 9-A) | mehta@school.edu | Teacher@123 |
| Student + **Class Representative**, 10-A | aarav@school.edu | Student@123 |
| Student, 10-A | diya@school.edu | Student@123 |
| Student, 10-A | rohan@school.edu | Student@123 |
| Student, 10-B | kabir@school.edu | Student@123 |

## Project structure (MVC)

```
db/schema.sql, db/seed.sql         database (tables grouped per module)
src/main/java/com/scs/
  model/       User (abstract) -> Student -> ClassRepresentative, Teacher, Administrator,
               SchoolClass, Subject, Department, Note, TeachingAssignment, Notification,
               TimetableSlot, TimetableGrid, Notice, Doubt, DoubtReply,
               Grievance, GrievanceUpdate, Assessment, Result, Remark, ParentNotification
  dao/         JDBC data access (PreparedStatement everywhere -> no SQL injection)
  service/     business rules (NoteService, TimetableService, NoticeService, DoubtService, GrievanceService,
               ResultService, RemarkService)
  sms/         SmsGateway (interface), LogSmsGateway (simulated), HttpSmsGateway, SmsDispatcher (background sender)
  listener/    AppLifecycleListener (starts / stops the SMS dispatcher)
  controller/  Servlets (one per feature area)
  filter/      AuthFilter (login + role-based access), CsrfFilter (form protection)
  util/        DBConnection, PasswordUtil (PBKDF2 hashing), Validator, FileStorage, AppClock, GradeUtil
src/main/webapp/WEB-INF/views/     JSP pages (not directly reachable from the browser)
```

## What each module does

**Module 1: Authentication & Role Management**
- Users log in with email and password. Passwords are stored as salted PBKDF2 hashes, never as plain text.
- After login, each role lands on its own dashboard: Student, Teacher or Administrator.
- Access is restricted by URL area: `/admin/*`, `/teacher/*`, `/student/*` and `/cr/*` (Class Representatives only).
- The administrator can:
  - create and edit students, teachers and admins
  - mark a student as Class Representative
  - activate or deactivate accounts (this takes effect immediately, even for a user who is logged in)
  - reset passwords
- Every user can change their own password.
- Security measures:
  - the session ID is replaced at login, so a pre-login session can't be hijacked (session fixation)
  - a CSRF token is required on every form
  - login is blocked after 5 failed attempts in a session
  - all output is escaped with `<c:out>`, which prevents XSS
  - authenticated pages are not cached by the browser

**Module 2: Academic Notes Management** (follows DFD Level-2)
- **Teacher upload:** a teacher uploads notes, as typed text and/or a file, for a class and subject they teach. The notes are published to the class immediately.
- **CR upload:** a Class Representative uploads notes for their own class. The notes stay **PENDING**, and the subject teacher (or class teacher) is notified.
- **Review:** the teacher **approves**, or **rejects** with a required reason. The CR is notified either way and can see the status and comment.
- **Student access:** students view and download only the **approved** notes of their own class, and can filter them by subject.
- **File handling:** files are stored outside the web app under random names. Downloads go through an access-checked servlet. Allowed types are pdf, doc(x), ppt(x), xls(x), txt, jpg and png, up to 10 MB.
- **Administrator:** monitors all notes, filters them by class and status, and deletes inappropriate ones. The admin also manages *Teaching Assignments*, which record who teaches which subject in which class.

**Module 3: Timetable and Notice Management**
- **Weekly timetable:**
  - Each class has a regular timetable, Monday to Saturday, stored class-wise and subject-wise.
  - The administrator, or the class's class teacher, adds and removes periods.
  - The teacher of a period comes from the subject's teaching assignment.
  - The system blocks overlapping periods in the same class, and a teacher being booked in two classes at once.
- **Sudden changes for one day:**
  - Three kinds: *teacher substitution*, *period cancelled*, *room change*, each with an optional note for students.
  - The admin, the class teacher, or the period's own teacher can record a change.
  - A substitute must actually be free at that time. A teacher whose own period is cancelled that day counts as free.
  - Changes are only allowed for today or a future date, on the period's weekday.
- **Who gets notified of a change:**
  - the class's students
  - the regular teacher
  - the substitute teacher
- **Timetable views:**
  - A week grid with previous/next week buttons and today's column highlighted. Changed periods are colour-coded.
  - An "Upcoming changes" list for the next 7 days.
  - Teachers get **My Schedule**, which includes the periods they are covering.
  - Dashboards show today's timetable with that day's changes applied.
- **Notices:**
  - Categories: general, academic, exam, event, competition, club, sports, holiday.
  - The administrator posts school-wide or class notices.
  - A teacher posts class-level (optionally subject-related) notices, only for classes they teach.
  - Notices can have an attachment, can be pinned to the top, and can have an expiry date. Students stop seeing a notice after it expires.
  - Students see school-wide notices plus their own class's. The author or the admin can edit and delete.
  - When a notice is posted, the affected students are notified (for school-wide notices, all students and teachers).

**Module 4: Doubt Discussion**
- **Asking:** a student asks a doubt, tagged with their class and a subject taught in it. They can attach something, for example a photo of the problem.
- **Who can see and reply:** only students and teachers of that class (synopsis §11.4). The administrator can view and delete for moderation, but doesn't take part in discussions.
- **Replies:** classmates and teachers reply, and every reply is kept for future reference. Teacher replies are labelled.
  - The student who asked, or a teacher of the class, can mark one reply as the **accepted answer**. Accepting an answer also marks the doubt *Resolved*. Reopening the doubt clears the accepted answer.
- **"I have this doubt too":** classmates can mark that they share a doubt, so teachers can see which doubts are common.
- **Search and filters:** search by keyword (so students can check for an existing answer before asking), and filter by subject or status. Students can show only their own doubts. Teachers can show doubts that no teacher has answered yet, and their dashboard shows that count.
- **Notifications:**
  - the subject teacher, when a doubt is asked
  - the student who asked, when someone replies
  - everyone following the doubt (people who replied or said "me too"), when someone replies
  - the reply's author, when their reply is accepted
- **Deleting:**
  - A student can delete their own doubt only until someone else replies.
  - Anyone can delete their own reply.
  - Teachers of the class and the administrator can delete any doubt or reply.

**Module 5: Grievance Redressal**
- **Submitting:** a student submits a grievance with a title, description and category (academic, infrastructure, transport, canteen, safety, other). They can attach a photo and choose **"submit anonymously"**. They get a reference number such as GRV-0003.
- **Anonymity:** the student's link is stored privately, only so they can track the grievance and be notified. Their name and class are replaced in the SQL queries themselves, so they never appear anywhere: not on the admin's list, the grievance page, timeline, notifications or reports. The admin sees "Anonymous student".
- **Admin handling:** grievances go to the administrator, who:
  - sets the status (Under Review → Forwarded → Resolved / Rejected) and the priority
  - **routes** it to an authority: Principal, Maintenance Department, Examination Cell, and so on
  - must add a remark when forwarding, resolving or rejecting
- **Timeline:** every change and comment is recorded, and the student can see all of it. The student is notified on each update, and can add follow-up comments while the grievance is open.
- **Withdrawing:** a student can withdraw a grievance while it is still Submitted or Under Review.
- **Admin view:** open, high-priority grievances are listed first. The admin can filter by status, category and priority and search by keyword. A **report** shows counts by category × status and the average days to resolve.
- **Limits:** teachers cannot submit or see grievances (synopsis §6.3). A student can submit at most 5 grievances in 24 hours, to prevent spam.

**Module 6: Result Viewing (Read-Only)**
- **Assessments:** a teacher creates an *assessment* (class test, unit test, mid-term or final) for a class and subject they teach, with a date and maximum marks. The administrator can do this for any class and subject.
- **Entering marks:** marks are entered for the whole class on one grid. Each student can be marked absent and given a remark. Marks can also be **uploaded from a CSV file** (`roll_number,marks,remark`, with `AB` meaning absent).
  - Checks: marks must be between 0 and the maximum, with at most one decimal place, and every roll number must belong to the class.
  - If anything fails, nothing is saved, and the errors are listed by roll number or CSV line.
- **Grades:** calculated automatically from the percentage, on a CBSE-style 9-point scale (A1 ≥ 91% … D ≥ 33%, E below). The pass mark is 33%.
- **Publishing:** marks stay in **draft** until the teacher publishes them, and the class is notified at that point. A published assessment can be hidden again. If a mark is corrected after publishing, that student is notified.
- **Student view (read-only):** a student sees only their **own** results from published assessments, arranged **subject-wise**.
  - Each mark shows the percentage, grade, the teacher's remark, and the class average and highest score.
  - Per-subject and overall percentages are calculated.
  - Students cannot open the marks pages or change anything, and no other student's marks are ever shown.
- **Teacher view:** each assessment shows marks entered out of the class size, the average, highest score, pass count and absentees. The teacher dashboard shows result sheets still in draft.

**Module 7: Remarks and Notification** (digital school diary)
- **Writing remarks:** a teacher writes a remark (appreciation, academic, homework, behaviour, attendance or general), optionally tied to a subject they teach. It can go to one student or to several at once.
  - Teachers can only write remarks for classes they teach, and only for students in that class.
  - A teacher can delete their own remark within 24 hours. The administrator can delete any remark.
- **Student diary:** students see their remarks as a diary. New remarks are highlighted, also flagged on the dashboard, and marked as *seen* once opened. The student can also see whether their parent was informed.
- **Teacher and admin views:** teachers see the remarks they wrote, plus all remarks for the class they are class teacher of. The administrator sees all remarks and can filter by class and type.
- **Parent SMS:** when *Notify parent* is ticked, an SMS for the parent is created in an **outbox** table, in the same database transaction as the remark. Parents need no login (synopsis objective 7).
  - The phone number is normalised to `+91XXXXXXXXXX`. If the student has no valid parent number, the SMS is *skipped* and the teacher is told.
- **Background sending:** a background **SMS dispatcher** sends the outbox every 30 seconds, and immediately after a remark is saved, so web pages never wait for the SMS provider.
  - Failures are retried after 1 minute and then after 5 minutes; after 3 attempts the message is marked FAILED.
  - The administrator's **Parent SMS Log** shows every message with its status and the provider's response, and has *Retry* buttons.

### Parent SMS configuration (`src/main/resources/sms.properties`)

| Setting | Meaning |
|---|---|
| `sms.provider=log` *(default)* | **Simulated.** No real SMS is sent. Messages are written to the server log and to the delivery log, marked "simulated". Use this for development and the project demo. |
| `sms.provider=http` | Sends real SMS through an HTTP gateway (MSG91, Fast2SMS, Twilio, Textlocal…). |
| `sms.http.url`, `sms.http.method` | The provider's API URL. With `GET`, the parameters are added to the URL; with `POST`, they are sent as form data. |
| `sms.http.params` | Parameter template, e.g. `to={phone}&message={message}&sender=SCHOOL`. `{phone}` = +91XXXXXXXXXX, `{phone10}` = 10 digits, `{message}` = the text; all are URL-encoded automatically. |
| `sms.http.auth.header` / `sms.http.auth.value` | API-key header, e.g. `Authorization` / `Bearer <key>`. |
| `sms.http.success.contains` | Optional text the response must contain to count as delivered (otherwise any 2xx response counts). |

Every setting can be overridden with an environment variable: `SMS_PROVIDER`, `SMS_HTTP_URL`, `SMS_HTTP_AUTH_VALUE`, and so on. Keep real API keys in environment variables, not in the source code.

## Testing

- **Unit tests:** `mvn test` runs 56 JUnit 5 tests (`src/test/java`).
- **System tests:** `tests/system/` contains the end-to-end scripts for every module (332 checks); see `tests/system/README.md`.

## Project report

`docs/report/` contains the BCSP-064 project report:
- `Project_Report.docx` (editable) and `Project_Report.pdf`
- `figures/`: all diagrams and screenshots
- `src/`: the scripts that generate them. Run `docs/report/src/make_report.sh` to rebuild the report. It needs Node.js with the `docx` package, Python 3 with matplotlib and Pillow, Graphviz and LibreOffice.
