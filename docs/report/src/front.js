// Front matter: cover, placeholder pages for the original signed documents, acknowledgement, abstract.
const { D, p, blank, pb, runs } = require('./lib');
const fs = require('fs'), path = require('path');
const { Paragraph, TextRun, AlignmentType, ImageRun, BorderStyle } = D;

const TITLE = 'A WEB BASED STUDENT-CENTRIC SCHOOL COMMUNICATION AND ACADEMIC SUPPORT SYSTEM';
const c = (text, size = 24, bold = false, after = 120, extra = {}) =>
  new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after }, children: [new TextRun({ text, size, bold, ...extra })] });

function cover() {
  const rule = new Paragraph({ border: { bottom: { style: BorderStyle.SINGLE, size: 8, color: '000000', space: 1 } }, spacing: { after: 240 }, children: [] });
  return [
    new Paragraph({ spacing: { after: 0 }, children: [new TextRun({ text: 'Enrolment Number: 2300736906', size: 22 }),
      new TextRun({ text: '\tName: VIKAS KUMAR RANA', size: 22 })], tabStops: [{ type: 'right', position: 9026 }] }),
    new Paragraph({ spacing: { after: 0 }, children: [new TextRun({ text: 'Project Report for BCSP-064', size: 22 })] }),
    rule,
    ...blank(1),
    c('INDIRA GANDHI NATIONAL OPEN UNIVERSITY', 32, true, 360),
    c('BACHELOR OF COMPUTER APPLICATIONS (BCA)', 24, false, 120),
    c('BCSP-064 PROJECT REPORT', 26, true, 360),
    new Paragraph({ border: { top: { style: BorderStyle.SINGLE, size: 6, color: '000000', space: 8 },
                              bottom: { style: BorderStyle.SINGLE, size: 6, color: '000000', space: 8 } },
                    alignment: AlignmentType.CENTER, spacing: { before: 240, after: 480 },
                    children: [new TextRun({ text: TITLE, size: 32, bold: true })] }),
    ...blank(1),
    new Paragraph({ spacing: { after: 160 }, children: [new TextRun({ text: 'Submitted By:', size: 26, bold: true })] }),
    new Paragraph({ indent: { left: 720 }, spacing: { after: 80 }, tabStops: [{ type: 'left', position: 3600 }],
      children: [new TextRun({ text: 'Enrolment No.', size: 24 }), new TextRun({ text: '\t2300736906', size: 24, bold: true })] }),
    new Paragraph({ indent: { left: 720 }, spacing: { after: 360 }, tabStops: [{ type: 'left', position: 3600 }],
      children: [new TextRun({ text: 'Name', size: 24 }), new TextRun({ text: '\tVIKAS KUMAR RANA', size: 24, bold: true })] }),
    new Paragraph({ spacing: { after: 480 }, tabStops: [{ type: 'left', position: 3600 }],
      children: [new TextRun({ text: 'Under Guidance Of :', size: 26, bold: true }), new TextRun({ text: '\tADITYA SINGHANIA', size: 26, bold: true })] }),
    new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 240 }, children: [new ImageRun({ type: 'png',
      data: fs.readFileSync(path.join(__dirname, '..', 'figures', 'ignou_logo.png')), transformation: { width: 175, height: 90 },
      altText: { title: 'IGNOU logo', description: 'IGNOU - The People\'s University', name: 'ignou_logo' } })] }),
    c('SCHOOL OF COMPUTER AND INFORMATION SCIENCES (SOCIS)', 20, true, 40),
    c('INDIRA GANDHI NATIONAL OPEN UNIVERSITY', 20, false, 40),
    c('MAIDAN GARHI, NEW DELHI - 110068', 20, false, 40),
    c('2026', 22, true, 0),
  ];
}

/** A page reserved for an original signed document that the student inserts. */
function placeholder(roman, title, lines) {
  return [
    pb(),
    c(roman, 24, true, 120),
    c(title, 28, true, 600),
    ...lines.map(l => new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 120 },
      children: [new TextRun({ text: l, size: 22, italics: true, color: '808080' })] })),
  ];
}

function placeholders() {
  return [
    ...placeholder('(i)', 'APPROVED PROFORMA AND PROJECT PROPOSAL',
      ['[ This page is reserved. ]', 'Insert here the ORIGINAL copy of the approved Project Proposal Proforma',
       '(Project\'s Title and Guide\'s Details) and the approved Project Synopsis.',
       'Remove this note before printing.']),
    ...placeholder('(ii)', 'BIO-DATA OF THE PROJECT GUIDE',
      ['[ This page is reserved. ]', 'Insert here the bio-data of the guide, Mr. Aditya Singhania,',
       'with the guide\'s signature and date.', 'Remove this note before printing.']),
    ...placeholder('(iii)', 'CERTIFICATE OF ORIGINALITY',
      ['[ This page is reserved. ]', 'Insert here the signed Certificate of Originality (format as given in the project guidelines).',
       'The guide\'s signature must match the signature on the Project Proposal Proforma.', 'Remove this note before printing.']),
  ];
}

function acknowledgement() {
  return [
    pb(), c('ACKNOWLEDGEMENT', 28, true, 360),
    p('I express my sincere gratitude to my project guide, **Mr. Aditya Singhania**, for the valuable guidance, encouragement and constructive suggestions throughout the development of this project, *"A Web Based Student-Centric School Communication and Academic Support System"*. The guide\'s experience in Java web application development helped me to plan the system properly and to follow sound software engineering practices at every stage.'),
    p('I am thankful to the **School of Computer and Information Sciences (SOCIS), Indira Gandhi National Open University**, for giving me the opportunity to carry out this project as part of the BCSP-064 course of the Bachelor of Computer Applications programme. The study material of the programme, especially on software engineering, database management and Java programming, formed the foundation of this work.'),
    p('I also thank the students and teachers with whom I discussed the day-to-day communication problems of a school. Their experiences helped me to understand the real requirements of the system.'),
    p('Finally, I thank my family and friends for their constant support and patience during the course of this project.'),
    ...blank(2),
    new Paragraph({ alignment: AlignmentType.RIGHT, spacing: { after: 0 }, children: [new TextRun({ text: 'VIKAS KUMAR RANA', bold: true })] }),
    new Paragraph({ alignment: AlignmentType.RIGHT, spacing: { after: 0 }, children: [new TextRun('Enrolment No. 2300736906')] }),
  ];
}

function abstract() {
  return [
    pb(), c('ABSTRACT', 28, true, 360),
    p('In many schools, class notes, timetable changes, notices, doubts, complaints, test results and teachers\' remarks are still communicated verbally, through notice boards or through a paper diary. Students who are absent, newly admitted or transferred miss this information, and there is no single, reliable place where it is recorded.'),
    p('This project develops **a web based, student-centric school communication and academic support system** that brings all of this information to one secure portal. It is built in **Java** using **JSP, Servlets and JDBC**, follows the **MVC architecture**, stores data in a **MySQL** relational database and runs on **Apache Tomcat**. The system is divided into seven modules, as proposed in the approved synopsis:'),
    ...require('./lib').bullets([
      '**User Authentication and Role Management** - secure login with hashed passwords and four roles: Student, Class Representative (CR), Teacher and Administrator.',
      '**Academic Notes Management** - teachers publish notes; CR uploads wait for teacher approval before students can see them.',
      '**Timetable and Notice Management** - weekly timetables with one-day substitutions, cancellations and room changes, plus school-wide and class notices.',
      '**Doubt Discussion** - class-wise doubts with replies from teachers and classmates, accepted answers and a "me too" count.',
      '**Grievance Redressal** - grievances with optional anonymity, routing to authorities, a visible status timeline and reports.',
      '**Result Viewing (Read-Only)** - teachers enter or upload marks; students see only their own published results with automatic grades.',
      '**Remarks and Notification** - a digital school diary; parents are informed by SMS through a background notification service, without needing a login.',
    ]),
    p('The system was developed with the **incremental model**, one module per increment, each followed by unit, system and regression testing. Security was designed in from the start: PBKDF2 password hashing, role-based access control on every request, CSRF protection, output escaping, prepared statements, safe file uploads and a least-privilege database account. The finished system has 21 tables, 78 Java classes and 42 JSP pages and fragments. It passed **56 automated unit tests** and **332 automated system test checks** covering all seven modules.'),
  ];
}

module.exports = { cover, placeholders, acknowledgement, abstract, TITLE };
