-- =====================================================================
--  Demo data (run AFTER schema.sql)
--  Login passwords:  admin -> Admin@123   teachers -> Teacher@123   students -> Student@123
-- =====================================================================
USE school_portal;

INSERT INTO departments (dept_id, dept_name) VALUES
 (1,'Science'), (2,'Mathematics'), (3,'Languages'), (4,'Social Studies');

INSERT INTO subjects (subject_id, name, dept_id) VALUES
 (1,'Mathematics',2), (2,'Physics',1), (3,'Chemistry',1), (4,'Biology',1),
 (5,'English',3), (6,'Hindi',3), (7,'History',4), (8,'Geography',4);

-- ---- users ---------------------------------------------------------
SET @admin   = '65536:sh5MB+y1QSiVAOAuFfJj5A==:new66NOoE3fEtGk+xxmcughcAsVwSjqglYh/tilmQUs=';
SET @teacher = '65536:+NXO9+UA9hWkS3UPY1iHJg==:ae0I68e8fKd0xgCa1enZ87yssslCy0sdGBzDpioiUYQ=';
SET @student = '65536:caenK12LWdOJPuXI0iHlsg==:sxwlm6wNr2D1XPqj7xXmty+OK+jSW0TmhLug+NiHa4U=';

INSERT INTO users (user_id, name, email, password_hash, phone, role) VALUES
 (1, 'School Administrator', 'admin@school.edu',  @admin,   '9000000001', 'ADMIN'),
 (2, 'Mrs. Sunita Sharma',   'sharma@school.edu', @teacher, '9000000002', 'TEACHER'),
 (3, 'Mr. Rajesh Verma',     'verma@school.edu',  @teacher, '9000000003', 'TEACHER'),
 (4, 'Ms. Anjali Mehta',     'mehta@school.edu',  @teacher, '9000000004', 'TEACHER'),
 (10,'Aarav Patel',          'aarav@school.edu',  @student, NULL, 'STUDENT'),
 (11,'Diya Shah',            'diya@school.edu',   @student, NULL, 'STUDENT'),
 (12,'Kabir Singh',          'kabir@school.edu',  @student, NULL, 'STUDENT'),
 (13,'Meera Joshi',          'meera@school.edu',  @student, NULL, 'STUDENT'),
 (14,'Rohan Desai',          'rohan@school.edu',  @student, NULL, 'STUDENT');

INSERT INTO teachers (teacher_id, dept_id) VALUES (2,2), (3,1), (4,3);

INSERT INTO classes (class_id, class_name, section, teacher_id) VALUES
 (1,'10','A',2), (2,'10','B',3), (3,'9','A',4);

-- Aarav (10-A) and Meera (9-A) are Class Representatives
INSERT INTO students (student_id, roll_number, class_id, is_cr, parent_name, parent_phone) VALUES
 (10,'1',1,TRUE, 'Mr. Nitin Patel', '9100000010'),
 (11,'2',1,FALSE,'Mrs. Kavita Shah','9100000011'),
 (12,'1',2,FALSE,'Mr. Harpreet Singh','9100000012'),
 (13,'1',3,TRUE, 'Mrs. Neha Joshi','9100000013'),
 (14,'3',1,FALSE,'Mr. Suresh Desai','9100000014');

-- ---- who teaches what (Module 2) -----------------------------------
INSERT INTO teacher_assignments (teacher_id, class_id, subject_id) VALUES
 (2,1,1), (2,2,1), (2,3,1),        -- Sharma: Mathematics in 10-A, 10-B, 9-A
 (3,1,2), (3,1,3), (3,2,2), (3,2,3), -- Verma: Physics & Chemistry in 10-A, 10-B
 (4,1,5), (4,2,5), (4,3,5), (4,3,7); -- Mehta: English everywhere, History 9-A

-- ---- sample notes ---------------------------------------------------
INSERT INTO notes (class_id, subject_id, title, content, uploaded_by, status, reviewed_by, reviewed_at) VALUES
 (1,1,'Quadratic Equations - Summary',
  'Standard form: ax^2 + bx + c = 0\nDiscriminant D = b^2 - 4ac\nRoots = (-b +/- sqrt(D)) / 2a\n\nPractice: Exercise 4.3, Q1-Q5.',
  2,'APPROVED',2,NOW()),
 (1,2,'Light - Reflection (class notes 12 Nov)',
  'Laws of reflection, mirror formula 1/f = 1/v + 1/u, sign convention. Copied from board by CR.',
  10,'PENDING',NULL,NULL);

-- ---- weekly timetable (Module 3) -------------------------------------
INSERT INTO timetable (class_id, day_of_week, start_time, end_time, subject_id, teacher_id, room) VALUES
(1,1,'08:00','08:45',1,2,'Room 101'),
(2,1,'08:00','08:45',3,3,'Room 102'),
(3,1,'08:00','08:45',5,4,'Room 201'),
(1,1,'08:45','09:30',3,3,'Room 101'),
(2,1,'08:45','09:30',5,4,'Room 102'),
(3,1,'08:45','09:30',1,2,'Room 201'),
(1,1,'09:45','10:30',1,2,'Room 101'),
(2,1,'09:45','10:30',2,3,'Room 102'),
(3,1,'09:45','10:30',5,4,'Room 201'),
(1,1,'10:30','11:15',2,3,'Room 101'),
(2,1,'10:30','11:15',5,4,'Room 102'),
(3,1,'10:30','11:15',1,2,'Room 201'),
(1,2,'08:00','08:45',5,4,'Room 101'),
(2,2,'08:00','08:45',3,3,'Room 102'),
(3,2,'08:00','08:45',1,2,'Room 201'),
(1,2,'08:45','09:30',2,3,'Room 101'),
(2,2,'08:45','09:30',1,2,'Room 102'),
(3,2,'08:45','09:30',7,4,'Room 201'),
(1,2,'09:45','10:30',5,4,'Room 101'),
(2,2,'09:45','10:30',2,3,'Room 102'),
(3,2,'09:45','10:30',1,2,'Room 201'),
(1,2,'10:30','11:15',3,3,'Room 101'),
(2,2,'10:30','11:15',1,2,'Room 102'),
(3,2,'10:30','11:15',7,4,'Room 201'),
(1,3,'08:00','08:45',1,2,'Room 101'),
(2,3,'08:00','08:45',2,3,'Room 102'),
(3,3,'08:00','08:45',5,4,'Room 201'),
(1,3,'08:45','09:30',2,3,'Room 101'),
(2,3,'08:45','09:30',5,4,'Room 102'),
(3,3,'08:45','09:30',1,2,'Room 201'),
(1,3,'09:45','10:30',1,2,'Room 101'),
(2,3,'09:45','10:30',3,3,'Room 102'),
(3,3,'09:45','10:30',5,4,'Room 201'),
(1,3,'10:30','11:15',3,3,'Room 101'),
(2,3,'10:30','11:15',5,4,'Room 102'),
(3,3,'10:30','11:15',1,2,'Room 201'),
(1,4,'08:00','08:45',5,4,'Room 101'),
(2,4,'08:00','08:45',2,3,'Room 102'),
(3,4,'08:00','08:45',1,2,'Room 201'),
(1,4,'08:45','09:30',3,3,'Room 101'),
(2,4,'08:45','09:30',1,2,'Room 102'),
(3,4,'08:45','09:30',7,4,'Room 201'),
(1,4,'09:45','10:30',5,4,'Room 101'),
(2,4,'09:45','10:30',3,3,'Room 102'),
(3,4,'09:45','10:30',1,2,'Room 201'),
(1,4,'10:30','11:15',2,3,'Room 101'),
(2,4,'10:30','11:15',1,2,'Room 102'),
(3,4,'10:30','11:15',7,4,'Room 201'),
(1,5,'08:00','08:45',1,2,'Room 101'),
(2,5,'08:00','08:45',3,3,'Room 102'),
(3,5,'08:00','08:45',5,4,'Room 201'),
(1,5,'08:45','09:30',3,3,'Room 101'),
(2,5,'08:45','09:30',5,4,'Room 102'),
(3,5,'08:45','09:30',1,2,'Room 201'),
(1,5,'09:45','10:30',1,2,'Room 101'),
(2,5,'09:45','10:30',2,3,'Room 102'),
(3,5,'09:45','10:30',5,4,'Room 201'),
(1,5,'10:30','11:15',2,3,'Room 101'),
(2,5,'10:30','11:15',5,4,'Room 102'),
(3,5,'10:30','11:15',1,2,'Room 201'),
(1,6,'08:00','08:45',5,4,'Room 101'),
(2,6,'08:00','08:45',3,3,'Room 102'),
(3,6,'08:00','08:45',1,2,'Room 201'),
(1,6,'08:45','09:30',2,3,'Room 101'),
(2,6,'08:45','09:30',1,2,'Room 102'),
(3,6,'08:45','09:30',7,4,'Room 201'),
(1,6,'09:45','10:30',5,4,'Room 101'),
(2,6,'09:45','10:30',2,3,'Room 102'),
(3,6,'09:45','10:30',1,2,'Room 201'),
(1,6,'10:30','11:15',3,3,'Room 101'),
(2,6,'10:30','11:15',1,2,'Room 102'),
(3,6,'10:30','11:15',7,4,'Room 201');

-- ---- sample notices (Module 3) --------------------------------------
INSERT INTO notices (title, content, category, scope, class_id, subject_id, pinned, expiry_date, posted_by) VALUES
 ('Annual Science Exhibition - Registrations Open',
  'Students of classes 9 and 10 can register their projects with their class teacher.\nLast date for registration: 10 December.\nThe exhibition will be held in the school auditorium.',
  'COMPETITION','SCHOOL',NULL,NULL,TRUE, DATE_ADD(CURDATE(), INTERVAL 30 DAY), 1),
 ('Winter Break',
  'The school will remain closed for winter break from 25 December to 1 January. Classes resume on 2 January.',
  'HOLIDAY','SCHOOL',NULL,NULL,FALSE, NULL, 1),
 ('Maths Unit Test - Chapter 4',
  'Unit test on Quadratic Equations next Monday in the first period. Bring your geometry box.',
  'EXAM','CLASS',1,1,FALSE, DATE_ADD(CURDATE(), INTERVAL 10 DAY), 2);

-- ---- sample doubts (Module 4) ---------------------------------------
INSERT INTO doubts (doubt_id, class_id, subject_id, student_id, title, description, status, resolved_at) VALUES
 (1, 1, 1, 11, 'When is the discriminant zero?',
  'In quadratic equations, what does it mean when b^2 - 4ac = 0? How many roots do we get?', 'RESOLVED', NOW()),
 (2, 1, 2, 14, 'Sign convention for concave mirror',
  'Is the focal length of a concave mirror negative or positive? I keep getting the wrong answer in mirror formula questions.', 'OPEN', NULL);
INSERT INTO doubt_replies (doubt_id, user_id, content, is_accepted) VALUES
 (1, 10, 'I think it means both roots are the same.', FALSE),
 (1, 2,  'Correct. When D = 0 the equation has two equal real roots, x = -b / 2a. Example: x^2 - 4x + 4 = 0 gives x = 2 (twice).', TRUE);
INSERT INTO doubt_upvotes (doubt_id, user_id) VALUES (2, 10), (2, 11);

-- ---- sample grievances (Module 5) -----------------------------------
INSERT INTO grievances (grievance_id, student_id, title, description, category, is_anonymous, status, priority, routed_to, updated_at) VALUES
 (1, 11, 'Ceiling fans not working in Room 101',
  'Two of the four ceiling fans in Room 101 (Class 10-A) have not been working for a week. It gets very hot after the second period.',
  'INFRASTRUCTURE', FALSE, 'FORWARDED', 'HIGH', 'Maintenance Department', NOW()),
 (2, 14, 'Chemistry practicals are often skipped',
  'Our chemistry practical periods are frequently used for theory. We have done only two experiments this term and the board practical exam is coming.',
  'ACADEMIC', TRUE, 'SUBMITTED', 'MEDIUM', NULL, NULL);
INSERT INTO grievance_updates (grievance_id, user_id, old_status, new_status, remark) VALUES
 (1, 11, NULL, 'SUBMITTED', 'Grievance submitted.'),
 (2, 14, NULL, 'SUBMITTED', 'Grievance submitted.'),
 (1, 1, 'SUBMITTED', 'UNDER_REVIEW', 'We have noted the issue.'),
 (1, 1, 'UNDER_REVIEW', 'FORWARDED', 'Forwarded to the Maintenance Department. An electrician will check the fans this week.');

-- ---- sample results (Module 6) --------------------------------------
-- Grades: A1 >=91%, A2 >=81, B1 >=71, B2 >=61, C1 >=51, C2 >=41, D >=33, E below 33
INSERT INTO assessments (assessment_id, class_id, subject_id, title, exam_type, exam_date, max_marks, published, published_at, created_by) VALUES
 (1, 1, 1, 'Unit Test 1', 'UNIT_TEST', DATE_SUB(CURDATE(), INTERVAL 20 DAY), 25, TRUE, NOW(), 2),
 (2, 1, 2, 'Unit Test 1', 'UNIT_TEST', DATE_SUB(CURDATE(), INTERVAL 18 DAY), 25, TRUE, NOW(), 3),
 (3, 1, 1, 'Class Test - Quadratic Equations', 'CLASS_TEST', DATE_SUB(CURDATE(), INTERVAL 5 DAY), 10, TRUE, NOW(), 2),
 (4, 1, 5, 'Unit Test 1', 'UNIT_TEST', DATE_SUB(CURDATE(), INTERVAL 3 DAY), 25, FALSE, NULL, 4);
INSERT INTO results (assessment_id, student_id, marks, is_absent, grade, remarks, teacher_id) VALUES
 (1, 10, 23.0, FALSE, 'A1', 'Excellent', 2),
 (1, 11, 18.0, FALSE, 'B1', NULL, 2),
 (1, 14, 11.0, FALSE, 'C2', 'Needs more practice', 2),
 (2, 10, 20.0, FALSE, 'B1', NULL, 3),
 (2, 11, NULL, TRUE,  NULL, 'Absent - medical leave', 3),
 (2, 14, 16.0, FALSE, 'B2', NULL, 3),
 (3, 10, 9.0,  FALSE, 'A2', NULL, 2),
 (3, 11, 7.5,  FALSE, 'B1', NULL, 2),
 (3, 14, 6.0,  FALSE, 'C1', NULL, 2),
 (4, 10, 20.0, FALSE, 'B1', NULL, 4),
 (4, 11, 22.0, FALSE, 'A2', NULL, 4),
 (4, 14, 15.0, FALSE, 'C1', NULL, 4);

-- ---- sample remarks (Module 7) --------------------------------------
INSERT INTO remarks (remark_id, student_id, teacher_id, subject_id, remark_type, content, notify_parent, created_at, seen_at) VALUES
 (1, 10, 4, 5, 'APPRECIATION', 'Excellent essay on "My Favourite Book". Read it aloud in class - well done!', TRUE, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
 (2, 14, 2, 1, 'ACADEMIC', 'Scored 11/25 in Unit Test 1. Please practise Exercise 4.3 daily and attend the Saturday remedial class.', TRUE, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL),
 (3, 14, 3, 2, 'HOMEWORK', 'Physics assignment on reflection not submitted. Submit by Monday.', TRUE, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL);
INSERT INTO parent_notifications (remark_id, student_id, phone, message, status, simulated, attempts, provider_response, created_at, sent_at) VALUES
 (1, 10, '+919100000010', 'Dear Parent, appreciation for Aarav Patel (10-A) from Ms. Anjali Mehta [English]: Excellent essay on "My Favourite Book". Read it aloud in class - well done! - School Portal', 'SENT', TRUE, 1, 'SIMULATED (sms.provider=log)', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
 (2, 14, '+919100000014', 'Dear Parent, academic remark for Rohan Desai (10-A) from Mrs. Sunita Sharma [Mathematics]: Scored 11/25 in Unit Test 1. Please practise Exercise 4.3 daily and attend the Saturday remedial class. - School Portal', 'SENT', TRUE, 1, 'SIMULATED (sms.provider=log)', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
 (3, 14, '+919100000014', 'Dear Parent, homework remark for Rohan Desai (10-A) from Mr. Rajesh Verma [Physics]: Physics assignment on reflection not submitted. Submit by Monday. - School Portal', 'SENT', TRUE, 1, 'SIMULATED (sms.provider=log)', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));
