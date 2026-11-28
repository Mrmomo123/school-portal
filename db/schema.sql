-- =====================================================================
--  Student-Centric School Communication and Academic Support System
--  Database schema  (MySQL 8.x)
--
--  MODULE 1 : User Authentication and Role Management
--  (Tables for later modules are appended below as each module is built.)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS school_portal
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE school_portal;

-- ---------------------------------------------------------------------
-- Department entity
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS departments (
    dept_id    INT AUTO_INCREMENT PRIMARY KEY,
    dept_name  VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- User (base entity).  Student / Teacher / Administrator "inherit"
-- from this table, matching the User class in the UML class diagram.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,      -- used as login username
    password_hash  VARCHAR(255) NOT NULL,             -- PBKDF2, never plain text
    phone          VARCHAR(15),
    role           ENUM('STUDENT','TEACHER','ADMIN') NOT NULL,
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login     TIMESTAMP NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Teacher entity (teacher_id = users.user_id)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS teachers (
    teacher_id  INT PRIMARY KEY,
    dept_id     INT,
    CONSTRAINT fk_teacher_user FOREIGN KEY (teacher_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_teacher_dept FOREIGN KEY (dept_id)    REFERENCES departments(dept_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Class entity  (each class has one class teacher; 1 teacher : N classes)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS classes (
    class_id    INT AUTO_INCREMENT PRIMARY KEY,
    class_name  VARCHAR(20) NOT NULL,     -- e.g. "10"
    section     VARCHAR(5)  NOT NULL,     -- e.g. "A"
    teacher_id  INT NULL,                 -- class teacher
    UNIQUE KEY uk_class (class_name, section),
    CONSTRAINT fk_class_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Student entity (student_id = users.user_id)
-- is_cr = TRUE  -> student has Class Representative privileges
-- parent_* used later by the Remarks & Notification module
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS students (
    student_id    INT PRIMARY KEY,
    roll_number   VARCHAR(20) NOT NULL,
    class_id      INT NOT NULL,
    is_cr         BOOLEAN NOT NULL DEFAULT FALSE,
    parent_name   VARCHAR(100),
    parent_phone  VARCHAR(15),
    UNIQUE KEY uk_roll (class_id, roll_number),
    CONSTRAINT fk_student_user  FOREIGN KEY (student_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_student_class FOREIGN KEY (class_id)   REFERENCES classes(class_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Subject entity
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS subjects (
    subject_id  INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    dept_id     INT,
    CONSTRAINT fk_subject_dept FOREIGN KEY (dept_id) REFERENCES departments(dept_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- =====================================================================
--  MODULE 2 : Academic Notes Management
-- =====================================================================

-- Which teacher teaches which subject in which class ("subject teacher").
-- Used to decide who may upload notes for a class and who approves CR notes.
CREATE TABLE IF NOT EXISTS teacher_assignments (
    assignment_id  INT AUTO_INCREMENT PRIMARY KEY,
    teacher_id     INT NOT NULL,
    class_id       INT NOT NULL,
    subject_id     INT NOT NULL,
    UNIQUE KEY uk_assignment (class_id, subject_id),          -- one subject teacher per class-subject
    CONSTRAINT fk_ta_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id) ON DELETE CASCADE,
    CONSTRAINT fk_ta_class   FOREIGN KEY (class_id)   REFERENCES classes(class_id)    ON DELETE CASCADE,
    CONSTRAINT fk_ta_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Notes entity: Teacher uploads -> APPROVED immediately.
--               CR uploads      -> PENDING until a teacher approves / rejects.
CREATE TABLE IF NOT EXISTS notes (
    note_id         INT AUTO_INCREMENT PRIMARY KEY,
    class_id        INT NOT NULL,
    subject_id      INT NOT NULL,
    title           VARCHAR(200) NOT NULL,
    content         TEXT,                          -- description / typed notes
    file_name       VARCHAR(255),                  -- original file name shown to users
    stored_name     VARCHAR(100),                  -- random name on disk
    file_size       BIGINT,
    content_type    VARCHAR(100),
    uploaded_by     INT NOT NULL,
    upload_date     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status          ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    reviewed_by     INT NULL,
    reviewed_at     TIMESTAMP NULL,
    review_comment  VARCHAR(500),
    INDEX idx_notes_class_status (class_id, status),
    CONSTRAINT fk_note_class    FOREIGN KEY (class_id)    REFERENCES classes(class_id),
    CONSTRAINT fk_note_subject  FOREIGN KEY (subject_id)  REFERENCES subjects(subject_id),
    CONSTRAINT fk_note_uploader FOREIGN KEY (uploaded_by) REFERENCES users(user_id),
    CONSTRAINT fk_note_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(user_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- In-app notifications (approval / rejection of notes; reused by later modules)
CREATE TABLE IF NOT EXISTS notifications (
    notification_id  INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT NOT NULL,
    message          VARCHAR(500) NOT NULL,
    link             VARCHAR(255),
    is_read          BOOLEAN NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notif_user (user_id, is_read),
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
--  MODULE 3 : Timetable and Notice Management
-- =====================================================================

-- Timetable entity: the regular weekly timetable of a class.
-- day_of_week: 1 = Monday ... 6 = Saturday
CREATE TABLE IF NOT EXISTS timetable (
    timetable_id  INT AUTO_INCREMENT PRIMARY KEY,
    class_id      INT NOT NULL,
    day_of_week   TINYINT NOT NULL,
    start_time    TIME NOT NULL,
    end_time      TIME NOT NULL,
    subject_id    INT NOT NULL,
    teacher_id    INT NOT NULL,
    room          VARCHAR(30),
    INDEX idx_tt_class (class_id, day_of_week),
    INDEX idx_tt_teacher (teacher_id, day_of_week),
    CONSTRAINT chk_tt_day  CHECK (day_of_week BETWEEN 1 AND 6),
    CONSTRAINT chk_tt_time CHECK (start_time < end_time),
    CONSTRAINT fk_tt_class   FOREIGN KEY (class_id)   REFERENCES classes(class_id)   ON DELETE CASCADE,
    CONSTRAINT fk_tt_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id),
    CONSTRAINT fk_tt_teacher FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id)
) ENGINE=InnoDB;

-- One-day changes to a timetable slot (teacher substitution, cancelled period, room change).
-- The weekly timetable stays unchanged; the change applies only on change_date.
CREATE TABLE IF NOT EXISTS timetable_changes (
    change_id              INT AUTO_INCREMENT PRIMARY KEY,
    timetable_id           INT NOT NULL,
    change_date            DATE NOT NULL,
    change_type            ENUM('SUBSTITUTION','CANCELLED','ROOM_CHANGE') NOT NULL,
    substitute_teacher_id  INT NULL,
    new_room               VARCHAR(30),
    note                   VARCHAR(300),
    created_by             INT NOT NULL,
    created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_change (timetable_id, change_date),
    INDEX idx_change_date (change_date),
    CONSTRAINT fk_tc_slot   FOREIGN KEY (timetable_id)          REFERENCES timetable(timetable_id) ON DELETE CASCADE,
    CONSTRAINT fk_tc_sub    FOREIGN KEY (substitute_teacher_id) REFERENCES teachers(teacher_id)    ON DELETE SET NULL,
    CONSTRAINT fk_tc_author FOREIGN KEY (created_by)            REFERENCES users(user_id)
) ENGINE=InnoDB;

-- Notice entity.  scope SCHOOL = school-wide (administrator),
--                 scope CLASS  = one class, optionally about one subject (teacher or administrator)
CREATE TABLE IF NOT EXISTS notices (
    notice_id    INT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    content      TEXT NOT NULL,
    category     ENUM('GENERAL','ACADEMIC','EXAM','EVENT','COMPETITION','CLUB','SPORTS','HOLIDAY') NOT NULL DEFAULT 'GENERAL',
    scope        ENUM('SCHOOL','CLASS') NOT NULL,
    class_id     INT NULL,
    subject_id   INT NULL,
    pinned       BOOLEAN NOT NULL DEFAULT FALSE,
    expiry_date  DATE NULL,                         -- hidden from students after this date
    file_name    VARCHAR(255),
    stored_name  VARCHAR(100),
    file_size    BIGINT,
    posted_by    INT NOT NULL,
    posted_date  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NULL,
    INDEX idx_notice_scope (scope, class_id),
    CONSTRAINT fk_notice_class   FOREIGN KEY (class_id)   REFERENCES classes(class_id)   ON DELETE CASCADE,
    CONSTRAINT fk_notice_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE SET NULL,
    CONSTRAINT fk_notice_author  FOREIGN KEY (posted_by)  REFERENCES users(user_id)
) ENGINE=InnoDB;

-- =====================================================================
--  MODULE 4 : Doubt Discussion
-- =====================================================================

-- A doubt raised by a student, tagged by class and subject.
CREATE TABLE IF NOT EXISTS doubts (
    doubt_id     INT AUTO_INCREMENT PRIMARY KEY,
    class_id     INT NOT NULL,
    subject_id   INT NOT NULL,
    student_id   INT NOT NULL,
    title        VARCHAR(200) NOT NULL,
    description  TEXT NOT NULL,
    status       ENUM('OPEN','RESOLVED') NOT NULL DEFAULT 'OPEN',
    file_name    VARCHAR(255),
    stored_name  VARCHAR(100),
    file_size    BIGINT,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at  TIMESTAMP NULL,
    INDEX idx_doubt_class (class_id, subject_id, status),
    CONSTRAINT fk_doubt_class   FOREIGN KEY (class_id)   REFERENCES classes(class_id)   ON DELETE CASCADE,
    CONSTRAINT fk_doubt_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id),
    CONSTRAINT fk_doubt_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Responses by teachers or classmates; stored permanently for future reference.
CREATE TABLE IF NOT EXISTS doubt_replies (
    reply_id     INT AUTO_INCREMENT PRIMARY KEY,
    doubt_id     INT NOT NULL,
    user_id      INT NOT NULL,
    content      TEXT NOT NULL,
    is_accepted  BOOLEAN NOT NULL DEFAULT FALSE,   -- marked as the answer that solved the doubt
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reply_doubt (doubt_id),
    CONSTRAINT fk_reply_doubt FOREIGN KEY (doubt_id) REFERENCES doubts(doubt_id) ON DELETE CASCADE,
    CONSTRAINT fk_reply_user  FOREIGN KEY (user_id)  REFERENCES users(user_id)   ON DELETE CASCADE
) ENGINE=InnoDB;

-- "Me too": classmates who have the same doubt (helps teachers see common doubts).
CREATE TABLE IF NOT EXISTS doubt_upvotes (
    doubt_id  INT NOT NULL,
    user_id   INT NOT NULL,
    PRIMARY KEY (doubt_id, user_id),
    CONSTRAINT fk_vote_doubt FOREIGN KEY (doubt_id) REFERENCES doubts(doubt_id) ON DELETE CASCADE,
    CONSTRAINT fk_vote_user  FOREIGN KEY (user_id)  REFERENCES users(user_id)   ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
--  MODULE 5 : Grievance Redressal
-- =====================================================================

-- Grievance entity. student_id is always stored (so the student can track it and
-- receive updates), but when is_anonymous = TRUE the identity is never displayed.
CREATE TABLE IF NOT EXISTS grievances (
    grievance_id     INT AUTO_INCREMENT PRIMARY KEY,
    student_id       INT NOT NULL,
    title            VARCHAR(200) NOT NULL,
    description      TEXT NOT NULL,
    category         ENUM('ACADEMIC','INFRASTRUCTURE','TRANSPORT','CANTEEN','SAFETY','OTHER') NOT NULL,
    is_anonymous     BOOLEAN NOT NULL DEFAULT FALSE,
    status           ENUM('SUBMITTED','UNDER_REVIEW','FORWARDED','RESOLVED','REJECTED','WITHDRAWN') NOT NULL DEFAULT 'SUBMITTED',
    priority         ENUM('LOW','MEDIUM','HIGH') NOT NULL DEFAULT 'MEDIUM',
    routed_to        VARCHAR(100),                 -- authority the administrator forwarded it to
    file_name        VARCHAR(255),
    stored_name      VARCHAR(100),
    file_size        BIGINT,
    submission_date  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP NULL,
    closed_at        TIMESTAMP NULL,
    INDEX idx_griev_status (status),
    INDEX idx_griev_student (student_id),
    CONSTRAINT fk_griev_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Timeline: every status change and comment, visible to the student.
CREATE TABLE IF NOT EXISTS grievance_updates (
    update_id     INT AUTO_INCREMENT PRIMARY KEY,
    grievance_id  INT NOT NULL,
    user_id       INT NOT NULL,
    old_status    VARCHAR(20),
    new_status    VARCHAR(20),
    remark        TEXT,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_gu_griev (grievance_id),
    CONSTRAINT fk_gu_griev FOREIGN KEY (grievance_id) REFERENCES grievances(grievance_id) ON DELETE CASCADE,
    CONSTRAINT fk_gu_user  FOREIGN KEY (user_id)      REFERENCES users(user_id)          ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
--  MODULE 6 : Result Viewing (Read-Only)
-- =====================================================================

-- A test / examination of one subject in one class (e.g. "Unit Test 1 - Mathematics, 10-A").
-- Results stay hidden from students until the assessment is published.
CREATE TABLE IF NOT EXISTS assessments (
    assessment_id  INT AUTO_INCREMENT PRIMARY KEY,
    class_id       INT NOT NULL,
    subject_id     INT NOT NULL,
    title          VARCHAR(100) NOT NULL,
    exam_type      ENUM('CLASS_TEST','UNIT_TEST','MID_TERM','FINAL') NOT NULL,
    exam_date      DATE NOT NULL,
    max_marks      DECIMAL(5,1) NOT NULL,
    published      BOOLEAN NOT NULL DEFAULT FALSE,
    published_at   TIMESTAMP NULL,
    created_by     INT NOT NULL,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_assess_class (class_id, subject_id),
    CONSTRAINT chk_max_marks CHECK (max_marks > 0),
    CONSTRAINT fk_assess_class   FOREIGN KEY (class_id)   REFERENCES classes(class_id)   ON DELETE CASCADE,
    CONSTRAINT fk_assess_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id),
    CONSTRAINT fk_assess_creator FOREIGN KEY (created_by) REFERENCES users(user_id)
) ENGINE=InnoDB;

-- Result entity: one student's marks in one assessment (subject-wise and student-wise).
CREATE TABLE IF NOT EXISTS results (
    result_id      INT AUTO_INCREMENT PRIMARY KEY,
    assessment_id  INT NOT NULL,
    student_id     INT NOT NULL,
    marks          DECIMAL(5,1) NULL,           -- NULL when absent
    is_absent      BOOLEAN NOT NULL DEFAULT FALSE,
    grade          VARCHAR(3),
    remarks        VARCHAR(200),
    teacher_id     INT NOT NULL,                -- who entered / last changed the marks
    updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_result (assessment_id, student_id),
    INDEX idx_result_student (student_id),
    CONSTRAINT fk_result_assess  FOREIGN KEY (assessment_id) REFERENCES assessments(assessment_id) ON DELETE CASCADE,
    CONSTRAINT fk_result_student FOREIGN KEY (student_id)    REFERENCES students(student_id)       ON DELETE CASCADE,
    CONSTRAINT fk_result_teacher FOREIGN KEY (teacher_id)    REFERENCES users(user_id)
) ENGINE=InnoDB;

-- =====================================================================
--  MODULE 7 : Remarks and Notification
-- =====================================================================

-- Remarks entity: the digital school diary. Stored against the student's record.
CREATE TABLE IF NOT EXISTS remarks (
    remark_id      INT AUTO_INCREMENT PRIMARY KEY,
    student_id     INT NOT NULL,
    teacher_id     INT NOT NULL,
    subject_id     INT NULL,
    remark_type    ENUM('APPRECIATION','ACADEMIC','HOMEWORK','BEHAVIOUR','ATTENDANCE','GENERAL') NOT NULL,
    content        VARCHAR(500) NOT NULL,
    notify_parent  BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    seen_at        TIMESTAMP NULL,                -- when the student first viewed it
    INDEX idx_remark_student (student_id, created_at),
    INDEX idx_remark_teacher (teacher_id),
    CONSTRAINT fk_remark_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE,
    CONSTRAINT fk_remark_teacher FOREIGN KEY (teacher_id) REFERENCES users(user_id),
    CONSTRAINT fk_remark_subject FOREIGN KEY (subject_id) REFERENCES subjects(subject_id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- Outbox of messages to parents (no parent login is needed). A background job sends
-- PENDING rows through the configured SMS channel, retrying failures up to 3 times.
CREATE TABLE IF NOT EXISTS parent_notifications (
    notification_id    INT AUTO_INCREMENT PRIMARY KEY,
    remark_id          INT NULL,
    student_id         INT NOT NULL,
    phone              VARCHAR(20),
    message            VARCHAR(480) NOT NULL,
    channel            ENUM('SMS') NOT NULL DEFAULT 'SMS',
    status             ENUM('PENDING','SENDING','SENT','FAILED','SKIPPED') NOT NULL DEFAULT 'PENDING',
    simulated          BOOLEAN NOT NULL DEFAULT FALSE,   -- sent with sms.provider=log (no real SMS)
    attempts           INT NOT NULL DEFAULT 0,
    next_attempt_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    provider_response  VARCHAR(500),
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at            TIMESTAMP NULL,
    INDEX idx_pn_status (status, next_attempt_at),
    CONSTRAINT fk_pn_remark  FOREIGN KEY (remark_id)  REFERENCES remarks(remark_id)   ON DELETE SET NULL,
    CONSTRAINT fk_pn_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
) ENGINE=InnoDB;
