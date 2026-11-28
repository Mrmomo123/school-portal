-- =====================================================================
--  Database users and access rights  (run as MySQL root AFTER schema.sql)
--
--  Principle of least privilege: the web application never connects as root.
--    scs_app     - used by the web application: data read/write only, no DDL
--    scs_report  - read-only reporting account: no password hashes, no anonymous identities
--    scs_dba     - database administrator for maintenance / backups
--  Change the passwords below before deploying.
-- =====================================================================
USE school_portal;

-- ---------------------------------------------------------------------
-- 1. Application account (matches db.properties)
-- ---------------------------------------------------------------------
CREATE USER IF NOT EXISTS 'scs_app'@'localhost' IDENTIFIED BY 'ScsApp@2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON school_portal.* TO 'scs_app'@'localhost';
-- (no CREATE / ALTER / DROP / GRANT: the application cannot change the schema)

-- ---------------------------------------------------------------------
-- 2. Read-only reporting account
-- ---------------------------------------------------------------------
-- View that hides the identity of anonymous grievances
CREATE OR REPLACE VIEW v_grievance_report AS
SELECT g.grievance_id, g.title, g.category, g.status, g.priority, g.routed_to,
       g.submission_date, g.closed_at,
       CASE WHEN g.is_anonymous THEN NULL ELSE g.student_id END AS student_id
FROM grievances g;

CREATE USER IF NOT EXISTS 'scs_report'@'localhost' IDENTIFIED BY 'ScsReport@2026';
-- users: every column EXCEPT password_hash (column-level privilege)
GRANT SELECT (user_id, name, email, phone, role, active, created_at, last_login)
      ON school_portal.users TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.departments          TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.classes              TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.subjects             TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.students             TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.teachers             TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.teacher_assignments  TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.timetable            TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.notices              TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.assessments          TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.results              TO 'scs_report'@'localhost';
GRANT SELECT ON school_portal.v_grievance_report   TO 'scs_report'@'localhost';
-- (no access to grievances table itself, notifications, remarks or the SMS outbox)

-- ---------------------------------------------------------------------
-- 3. Database administrator (maintenance, backup, schema upgrades)
-- ---------------------------------------------------------------------
CREATE USER IF NOT EXISTS 'scs_dba'@'localhost' IDENTIFIED BY 'ScsDba@2026';
GRANT ALL PRIVILEGES ON school_portal.* TO 'scs_dba'@'localhost' WITH GRANT OPTION;

FLUSH PRIVILEGES;
