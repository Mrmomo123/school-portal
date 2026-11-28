# System test scripts

Automated system (end-to-end) tests used for the project report (Chapter 6). They drive the
running application over HTTP with `curl` (login, CSRF tokens, forms, file uploads) and check
pages and the database with SQL.

| Script | Covers |
|---|---|
| m1_m2_auth_notes.sh | Module 1 (authentication, roles) and Module 2 (academic notes) |
| m3_timetable_notices.sh | Module 3 (timetable, substitutions, notices) |
| m4_doubts.sh | Module 4 (doubt discussion) |
| m5_grievances.sh | Module 5 (grievance redressal, anonymity) |
| m6_results.sh | Module 6 (results, CSV import, publishing) |
| m7_remarks_sms.sh | Module 7 (remarks, SMS outbox, simulated mode) |
| m7_http_gateway.sh | Module 7 with a real HTTP gateway (needs `mock/sms_mock.py` running and Tomcat started with `SMS_PROVIDER=http SMS_HTTP_URL=http://127.0.0.1:9988/send SMS_HTTP_AUTH_VALUE="Bearer test-key"`) |

Before **each** script: deploy the WAR to Tomcat on port 8080 and reset the database:

    mysql -u root -p < db/schema.sql && mysql -u root -p < db/seed.sql && mysql -u root -p < db/access_rights.sql

Environment variables: `MYSQL_ADMIN_USER` / `MYSQL_ADMIN_PASSWORD` (for SQL checks, default root/root),
`UPLOAD_DIR` (upload folder used by Tomcat), `CATALINA_LOG` (Tomcat log, for the simulated-SMS check).
Each script prints PASS/FAIL per check and ends with `RESULT: n passed, 0 failed`.
Note: m1_m2_auth_notes.sh changes Diya's password, so reset the database before running other scripts.
