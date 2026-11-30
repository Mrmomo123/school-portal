// Chapter 1: Introduction / Objectives
const { p, h1, h2, h3, bullets, table, fig } = require('./lib');

module.exports = () => [
  ...h1('Introduction and Objectives'),
  h2('1.1 Background'),
  p('Good education in a school needs more than classroom teaching. Students, teachers and the school office also need to share information regularly. In most schools this is done in many separate, mostly manual ways:'),
  ...bullets([
    'notes are written on the board and students copy them into notebooks;',
    'timetable changes and substitute teachers are announced in class or in the morning assembly;',
    'notices about competitions, clubs, exams and holidays are pinned on the notice board for a few days;',
    'doubts are asked only in class, so the same question gets answered again and again;',
    'complaints about studies or facilities are made verbally or on paper and are hardly ever followed up;',
    'test marks are read out in class, and teachers\' remarks are written in a paper diary that parents are supposed to sign.',
  ]),
  p('A student who was ill, who joined in the middle of the session or who came from another school has to depend on classmates for this information, and it is often incomplete. There is no one place where a student can see what was taught, what has changed and what they have to do.'),
  p('My project **"A Web Based Student-Centric School Communication and Academic Support System"** solves this problem. It is one secure web portal built around the student: every notice, note, timetable change, answer, result and remark meant for a student can be seen by that student from any browser at any time. Teachers and the administrator use the same portal, with features for their role, to publish and manage this information.'),

  h2('1.2 Problem Statement'),
  p('The problems of the present manual system, listed in the synopsis and studied further during system analysis (Chapter 2), are:'),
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
  p('The objectives from the approved synopsis, and how the system meets each one, are given below.'),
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
    'One school with classes and sections (like 10-A, 10-B, 9-A), departments, subjects and teaching assignments.',
    'Four kinds of users: Student, Class Representative (a student with some extra rights), Teacher and Administrator.',
    'All seven modules of the synopsis, used through a web browser on a computer or a mobile phone.',
    'SMS to parents through any HTTP SMS gateway, with a "simulated" mode for testing and demo.',
    'Safe storage of uploaded files (notes, notice attachments, photos with doubts and grievances).',
  ]),
  h3('1.4.2 Out of scope (future enhancements)'),
  ...bullets([
    'A separate login for parents (parents get SMS instead, as the synopsis says).',
    'Attendance, fee management, library and transport management.',
    'Online classes and video calls (links to them could be added later).',
    'A mobile app (but the website works on mobile browsers).',
  ]),

  h2('1.5 Project Category'),
  p('As written in the synopsis, the project falls in these categories:'),
  ...bullets([
    '**Web-Based Application** - everyone uses it through a web browser; it runs on a Java web server (Apache Tomcat).',
    '**Database-Driven Information System** - all data (users, notes, timetables, notices, doubts, grievances, results, remarks and messages) is kept in a normalised MySQL database with primary keys, foreign keys and constraints.',
    '**Object-Oriented Software System** - it is written in Java using classes, inheritance (User -> Student -> ClassRepresentative), polymorphism, encapsulation, abstraction and interfaces (SmsGateway).',
  ]),

  h2('1.6 Tools, Technologies and Justification'),
  p('I used the software listed in the approved proforma (Eclipse, MySQL, JDBC, JSP, Servlets and Java). The exact versions I used are given below.'),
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
  p('**Chapter 2 (System Analysis)** explains why the system is needed, the feasibility study, project planning (PERT and Gantt charts), the SRS, the process model and the analysis diagrams (DFD, ER, UML use-case, class, sequence, activity and state). **Chapter 3 (System Design)** covers the architecture, modules, data integrity, database design with the data dictionary, object-oriented and procedural design, screen design and test case design. **Chapter 4 (Coding)** gives the SQL scripts, explains the important parts of the code and lists the full source code. **Chapter 5** covers coding standards, efficiency, error handling, parameter passing and validation. **Chapter 6** is about testing. **Chapter 7** explains security. **Chapter 8** shows sample reports. After that come future scope, bibliography, appendices and glossary.'),
];
