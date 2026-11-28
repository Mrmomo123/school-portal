// Chapter 1: Introduction / Objectives
const { p, h1, h2, h3, bullets, table, fig } = require('./lib');

module.exports = () => [
  ...h1('Introduction and Objectives'),
  h2('1.1 Background'),
  p('Education in a school depends not only on classroom teaching but also on regular and reliable communication between students, teachers and the school administration. In a typical school this communication happens through several separate, mostly manual channels:'),
  ...bullets([
    'class notes are written on the board and copied by students in their notebooks;',
    'timetable changes and teacher substitutions are announced verbally in the class or in the morning assembly;',
    'notices about competitions, club activities, examinations and holidays are pinned on a notice board for a few days;',
    'doubts are asked in the classroom only, so the same question is answered again and again;',
    'complaints about academics or infrastructure are given verbally or on paper and are rarely tracked;',
    'test marks are read out in class, and teachers\' remarks are written in a paper school diary that parents are expected to sign.',
  ]),
  p('Students who are absent because of illness, who join in the middle of a session, or who are transferred from another school depend on their classmates for this information, which is often incomplete. There is no single place where a student can see what was taught, what has changed and what is expected of them.'),
  p('The project **"A Web Based Student-Centric School Communication and Academic Support System"** addresses this problem. It provides a single, secure web portal that keeps the student at the centre: every notice, note, timetable change, answer, result and remark that concerns a student is available to that student, from any browser, at any time. Teachers and the administrator use the same portal with role-based features to publish and control this information.'),

  h2('1.2 Problem Statement'),
  p('The existing manual system has the following specific problems, identified in the approved synopsis and studied further during system analysis (Chapter 2):'),
  ...table('Problems of the existing system', ['No.', 'Problem', 'Effect on students and school'], [
    ['P1', 'Class notes exist only in individual notebooks.', 'Absent or new students cannot catch up; copies from classmates may be incomplete or wrong.'],
    ['P2', 'Timetable changes and substitutions are announced verbally.', 'Students who are absent or late do not know about a changed period, cancelled class or new room.'],
    ['P3', 'Notices stay on the notice board for a limited time.', 'Students miss competitions, club registrations, examination schedules and holidays.'],
    ['P4', 'Doubts are raised only in the classroom.', 'Doubts of one student are not visible to others; teachers repeat the same explanation.'],
    ['P5', 'No formal, safe channel for complaints.', 'Grievances are informal, untracked and often ignored; students fear identification.'],
    ['P6', 'Results are announced orally or on paper.', 'Students cannot review their performance subject-wise over time.'],
    ['P7', 'Teacher remarks depend on the paper diary reaching the parent.', 'Parents may never see important remarks; there is no record of whether they were informed.'],
    ['P8', 'No role-based control over who publishes what.', 'Information cannot be trusted (e.g. unofficial notes) and there is no accountability.'],
  ], [6, 40, 54]),

  h2('1.3 Objectives of the Project'),
  p('The objectives stated in the approved synopsis, and the way the developed system meets each of them, are summarised below.'),
  ...table('Objectives and how the system meets them', ['No.', 'Objective (from the synopsis)', 'How it is met in the developed system'], [
    ['O1', 'Design and develop a centralised web-based system that improves communication between students, teachers and school authorities.', 'A single Java web application with role-specific dashboards, in-app notifications for every important event, and SMS to parents.'],
    ['O2', 'Give students easy and continuous access to class notes and study materials.', 'Module 2: teachers publish notes (text and/or files); students view and download approved notes of their own class, filtered by subject.'],
    ['O3', 'Enable timely dissemination of timetable changes, announcements, events and activities.', 'Module 3: weekly timetable with one-day substitutions, cancellations and room changes; categorised school-wide and class notices; students are notified immediately.'],
    ['O4', 'Provide a structured platform for academic doubts answered by teachers and peers.', 'Module 4: class-wise doubts tagged by subject, replies, accepted answers, "me too" count and keyword search.'],
    ['O5', 'Offer a secure and transparent mechanism for academic or infrastructure grievances.', 'Module 5: grievances with optional anonymity, routing to an authority, priority, a status timeline visible to the student and a grievance report.'],
    ['O6', 'Allow students to view their academic performance in read-only mode.', 'Module 6: teachers enter or upload marks; grades are computed; students see only their own published results.'],
    ['O7', 'Give teachers a digital way to record remarks and notify parents without a parent login.', 'Module 7: digital diary of remarks; SMS to the parent through a background outbox with retry and a delivery log.'],
    ['O8', 'Ensure role-based access control.', 'Module 1: four roles; every request is checked by an authentication filter, and every action is checked again in the service layer.'],
    ['O9', 'Follow a structured SDLC for reliability, maintainability and scalability.', 'Incremental model, layered MVC design (Controller - Service - DAO), automated unit and system tests, documentation.'],
  ], [6, 40, 54]),

  h2('1.4 Scope of the System'),
  h3('1.4.1 In scope'),
  ...bullets([
    'One school with classes and sections (e.g. 10-A, 10-B, 9-A), departments, subjects and teaching assignments.',
    'Four user roles: Student, Class Representative (a student with extra rights), Teacher and Administrator.',
    'All seven modules described in the synopsis, accessible through a web browser on a computer or a mobile phone.',
    'Parent notification by SMS through any HTTP SMS gateway, with a simulated mode for development and demonstration.',
    'Secure storage of uploaded files (notes, notice attachments, doubt and grievance photos).',
  ]),
  h3('1.4.2 Out of scope (future enhancements)'),
  ...bullets([
    'A separate login for parents (parents are informed by SMS, as required by the synopsis).',
    'Attendance, fee management, library and transport management.',
    'Online classes and video conferencing (only links could be added in future).',
    'A native mobile application (the web interface is responsive and works on mobile browsers).',
  ]),

  h2('1.5 Project Category'),
  p('The project falls under the following categories, as stated in the synopsis:'),
  ...bullets([
    '**Web-Based Application** - all users work through a web browser; the application runs on a Java web server (Apache Tomcat).',
    '**Database-Driven Information System** - all information (users, notes, timetables, notices, doubts, grievances, results, remarks and messages) is stored in a normalised relational database (MySQL) with primary keys, foreign keys and constraints.',
    '**Object-Oriented Software System** - the system is written in Java using classes, inheritance (User -> Student -> ClassRepresentative), polymorphism, encapsulation, abstraction and interfaces (SmsGateway).',
  ]),

  h2('1.6 Tools, Technologies and Justification'),
  p('The software listed in the approved proforma (Eclipse, MySQL, JDBC, JSP, Servlets and Java) was used. The exact versions used for development and testing are given below.'),
  ...table('Technology stack', ['Component', 'Technology used', 'Reason for selection'], [
    ['Programming language', 'Java (JDK 17 or later; tested on JDK 21)', 'Strong object-oriented features, security, exception handling and wide use in academics and industry.'],
    ['Web layer', 'Jakarta Servlets 6.0 and JSP 3.1 with JSTL 3.0', 'Clear separation of controller (Servlet) and view (JSP); JSTL avoids Java code in pages and escapes output.'],
    ['Web server', 'Apache Tomcat 10.1', 'Free, open-source and the reference container for Jakarta Servlet 6.0.'],
    ['Database', 'MySQL 8 (MariaDB 10.11 compatible)', 'Reliable relational database with foreign keys, transactions, CHECK constraints and fine-grained user privileges.'],
    ['Database connectivity', 'JDBC with MySQL Connector/J 8.4', 'Standard Java API; PreparedStatement prevents SQL injection.'],
    ['Front end', 'HTML5, CSS3 (responsive), minimal JavaScript', 'Light pages that work on old computers and mobile phones.'],
    ['Build tool', 'Apache Maven 3.9', 'Manages libraries and builds the WAR file; imports directly into Eclipse.'],
    ['IDE', 'Eclipse IDE for Enterprise Java (or IntelliJ IDEA)', 'Free IDE with Tomcat integration, as listed in the proforma.'],
    ['Testing', 'JUnit 5 (unit), shell + curl scripts (system), Playwright/Chromium (UI checks)', 'Repeatable automated tests run after every increment.'],
    ['Diagrams', 'Graphviz, Python (matplotlib)', 'DFD, ER, UML, PERT and Gantt charts generated from source files.'],
  ], [22, 33, 45]),

  h2('1.7 Organisation of the Report'),
  p('**Chapter 2 (System Analysis)** identifies the need, presents feasibility, project planning (PERT and Gantt charts), the Software Requirement Specification, the software engineering paradigm and the analysis models (DFDs, ER model, UML class, use-case, sequence, activity and state diagrams). **Chapter 3 (System Design)** covers architecture, modularisation, data integrity, database design with the full data dictionary, object-oriented and procedural design, user interface design and test case design. **Chapter 4 (Coding)** gives the SQL for database creation, data generation and access rights, the description of important code segments and the complete source code. **Chapter 5** describes coding standards, efficiency, error handling, parameter passing and validation checks. **Chapter 6** presents the testing strategy, test plan, unit and system test reports and the debugging done. **Chapter 7** explains the security measures. **Chapter 8** shows sample report layouts, followed by future scope, bibliography, appendices and glossary.'),
];
