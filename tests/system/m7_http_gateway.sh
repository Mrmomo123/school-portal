#!/bin/bash
B=http://localhost:8080/school-portal
pass=0; fail=0
ok(){ if [ "$1" = "$2" ]; then echo "PASS  $3"; pass=$((pass+1)); else echo "FAIL  $3 (got '$1' expected '$2')"; fail=$((fail+1)); fi; }
has(){ if echo "$1" | grep -q "$2"; then echo "PASS  $3"; pass=$((pass+1)); else echo "FAIL  $3 (missing '$2')"; fail=$((fail+1)); fi; }
hasnot(){ if echo "$1" | grep -q "$2"; then echo "FAIL  $3 (found '$2')"; fail=$((fail+1)); else echo "PASS  $3"; pass=$((pass+1)); fi; }
tok(){ curl -s -b $1.jar -c $1.jar $B/login >/dev/null; grep -o 'name="_csrf" value="[^"]*"' <(curl -s -b $1.jar -c $1.jar "$2") | head -1 | sed 's/.*value="//;s/"//'; }
login(){ rm -f $1.jar; T=$(tok $1 $B/login); curl -s -o /dev/null -w "%{redirect_url}" -b $1.jar -c $1.jar -d "_csrf=$T" --data-urlencode "email=$2" --data-urlencode "password=$3" $B/login; }
code(){ curl -s -o /dev/null -w "%{http_code}" -b $1.jar -c $1.jar "${@:2}"; }

echo "== MODULE 1: Authentication & Roles =="
ok "$(curl -s -o /dev/null -w '%{redirect_url}' $B/student/dashboard)" "$B/login" "unauthenticated user redirected to login"
q(){ mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "$1"; }
M=${MOCK_DIR:-$(pwd)/mock}
login admin admin@school.edu Admin@123 >/dev/null; login verma verma@school.edu Teacher@123 >/dev/null
TA=$(tok admin $B/remarks); TV=$(tok verma $B/remarks)
post(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar --data-urlencode "_csrf=$2" "${@:4}" "$B$3"; }
waitfor(){ for i in $(seq 1 40); do [ "$(q "$1")" = "$2" ] && return; sleep 1; done; }

echo "== MODULE 7: real HTTP SMS gateway (mock provider) =="
echo ok > $M/mode.txt; : > $M/requests.log
post verma $TV /remarks/save -d classId=1 -d studentId=10 -d subjectId=2 -d type=ACADEMIC -d notifyParent=on --data-urlencode "content=Good improvement in numericals." >/dev/null
ID=$(q "select max(notification_id) from parent_notifications")
waitfor "select status from parent_notifications where notification_id=$ID" "SENT"
ok "$(q "select concat(status,'/',simulated,'/',attempts) from parent_notifications where notification_id=$ID")" "SENT/0/1" "real gateway: SMS sent (not simulated)"
has "$(q "select provider_response from parent_notifications where notification_id=$ID")" 'HTTP 200: {"status":"success","id":"MSG123"}' "provider response recorded"
has "$(cat $M/requests.log)" "Bearer test-key|{'to': \['+919100000010'\]" "gateway called with API key and parent's number"
has "$(cat $M/requests.log)" "Good improvement in numericals" "gateway received the message text"
echo fail > $M/mode.txt
post verma $TV /remarks/save -d classId=1 -d studentId=11 -d type=GENERAL -d notifyParent=on --data-urlencode "content=Please meet the class teacher on Friday." >/dev/null
ID2=$(q "select max(notification_id) from parent_notifications")
waitfor "select concat(status,'/',attempts) from parent_notifications where notification_id=$ID2" "PENDING/1"
ok "$(q "select concat(status,'/',attempts) from parent_notifications where notification_id=$ID2")" "PENDING/1" "gateway error: kept for retry (attempt 1)"
ok "$(q "select next_attempt_at > NOW() from parent_notifications where notification_id=$ID2")" "1" "retry scheduled for later (back-off)"
has "$(q "select provider_response from parent_notifications where notification_id=$ID2")" "HTTP 503" "error response recorded"
q "update parent_notifications set attempts=2, next_attempt_at=NOW() where notification_id=$ID2"
waitfor "select status from parent_notifications where notification_id=$ID2" "FAILED"
ok "$(q "select concat(status,'/',attempts) from parent_notifications where notification_id=$ID2")" "FAILED/3" "marked FAILED after 3 attempts"
has "$(curl -s -b admin.jar $B/admin/dashboard)" '<div class="num">1</div><div class="label">Parent SMS failed' "admin dashboard counts failed SMS"
has "$(curl -s -b admin.jar "$B/remarks/sms?status=FAILED")" "gateway down" "failed message visible in delivery log"
echo ok > $M/mode.txt
post admin $TA /remarks/sms/retry -d id=$ID2 >/dev/null
waitfor "select status from parent_notifications where notification_id=$ID2" "SENT"
ok "$(q "select concat(status,'/',simulated) from parent_notifications where notification_id=$ID2")" "SENT/0" "admin retry delivers the failed SMS"
has "$(curl -s -b admin.jar $B/remarks/sms)" "Sending through the configured HTTP SMS gateway" "log page shows real gateway mode"
echo; echo "RESULT: $pass passed, $fail failed"
