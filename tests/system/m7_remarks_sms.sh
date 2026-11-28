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
for u in "admin admin@school.edu Admin@123" "sharma sharma@school.edu Teacher@123" "verma verma@school.edu Teacher@123" "mehta mehta@school.edu Teacher@123" \
         "rohan rohan@school.edu Student@123" "kabir kabir@school.edu Student@123" "aarav aarav@school.edu Student@123"; do
  set -- $u; login $1 $2 $3 >/dev/null; done
TA=$(tok admin $B/remarks); TV=$(tok verma $B/remarks); TM=$(tok mehta $B/remarks); TR=$(tok rohan $B/remarks/new)
post(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar --data-urlencode "_csrf=$2" "${@:4}" "$B$3"; }
page(){ curl -s -b $1.jar "$B$2"; }
flashmsg(){ curl -s -b $1.jar "$B$2" | grep -o 'class="alert [a-z]*">[^<]*' | head -1; }
waitsms(){ for i in $(seq 1 20); do [ "$(q "select count(*) from parent_notifications where status in ('PENDING','SENDING')")" = "0" ] && return; sleep 1; done; }

echo "== MODULE 7: Remarks and Notification =="
has "$(page rohan /student/dashboard)" "new remark(s)" "student dashboard shows new remarks"
D=$(page rohan /remarks)
has "$D" "Exercise 4.3 daily" "student sees remarks in diary"
has "$D" 'badge orange">New' "unseen remarks highlighted"
has "$D" "Parent informed by SMS (simulated)" "parent SMS status shown (honestly marked simulated)"
ok "$(q "select count(*) from remarks where student_id=14 and seen_at is null")" "0" "remarks marked seen after viewing"
hasnot "$(page rohan /remarks)" 'badge orange">New' "no longer 'New' on next visit"
hasnot "$(page kabir /remarks)" "Exercise 4.3" "students see only their own remarks"
ok "$(code rohan $B/remarks/new)" "403" "student cannot write remarks"
post rohan $TR /remarks/save -d classId=1 -d studentId=11 -d type=GENERAL --data-urlencode "content=hi" >/dev/null
ok "$(q "select count(*) from remarks where content='hi'")" "0" "student POST rejected"
ok "$(code rohan $B/remarks/sms)" "403" "student cannot see SMS log"
ok "$(code verma $B/remarks/sms)" "403" "teacher cannot see SMS log"
ok "$(code verma "$B/remarks/new?classId=3")" "403" "teacher cannot open a class they don't teach"
post verma $TV /remarks/save -d classId=3 -d studentId=13 -d type=GENERAL --data-urlencode "content=x" >/dev/null
ok "$(q "select count(*) from remarks where student_id=13")" "0" "teacher cannot remark students of other classes"
has "$(flashmsg verma /remarks/new)" "only write remarks for classes you teach" "error message shown"
post verma $TV /remarks/save -d classId=1 -d studentId=12 -d type=GENERAL --data-urlencode "content=x" >/dev/null
ok "$(q "select count(*) from remarks where student_id=12")" "0" "student must belong to the chosen class"
post verma $TV /remarks/save -d classId=1 -d studentId=10 -d subjectId=7 -d type=GENERAL --data-urlencode "content=x" >/dev/null
has "$(flashmsg verma /remarks/new)" "subject you teach" "subject must be taught by the teacher"
post verma $TV /remarks/save -d classId=1 -d studentId=10 -d type=GENERAL --data-urlencode "content=" >/dev/null
has "$(flashmsg verma /remarks/new)" "write the remark" "empty remark rejected"
has "$(page verma "/remarks/new?classId=1")" "Diya Shah" "form lists students of the class"

# bulk remark with parent SMS
post verma $TV /remarks/save -d classId=1 -d studentId=10 -d studentId=11 -d subjectId=2 -d type=HOMEWORK -d notifyParent=on --data-urlencode "content=Lab record not submitted. Please bring it on Monday." >/dev/null
ok "$(q "select count(*) from remarks where content like 'Lab record%'")" "2" "same remark saved for 2 students"
waitsms
ok "$(q "select group_concat(concat(status,'/',simulated,'/',phone) order by r.student_id) from parent_notifications pn join remarks r on r.remark_id=pn.remark_id where r.content like 'Lab record%'")" "SENT/1/+919100000010,SENT/1/+919100000011" "SMS queued and sent in background (simulated)"
ok "$(q "select message from parent_notifications pn join remarks r on r.remark_id=pn.remark_id where r.student_id=10 and r.content like 'Lab record%'")" "Dear Parent, homework remark for Aarav Patel (10-A) from Mr. Rajesh Verma [Physics]: Lab record not submitted. Please bring it on Monday. - School Portal" "parent message composed correctly"
has "$(page aarav /notifications)" "New homework remark from Mr. Rajesh Verma" "student notified in-app"
grep -q "SIMULATED SMS] to +919100000010" ${CATALINA_LOG:-$CATALINA_HOME/logs/catalina.out} && ok 1 1 "simulated SMS written to server log" || ok 0 1 "simulated SMS written to server log"
# no phone on record
q "update students set parent_phone=NULL where student_id=14"
post verma $TV /remarks/save -d classId=1 -d studentId=14 -d type=ATTENDANCE -d notifyParent=on --data-urlencode "content=Late to class three times this week." >/dev/null
has "$(flashmsg verma /remarks)" "could not be notified: no valid phone number" "teacher told parent has no phone"
ok "$(q "select status from parent_notifications pn join remarks r on r.remark_id=pn.remark_id where r.content like 'Late to class%'")" "SKIPPED" "SMS skipped when no phone"
has "$(page rohan /remarks)" "no phone number on record" "student sees parent could not be notified"
q "update students set parent_phone='9100000014' where student_id=14"
post verma $TV /remarks/save -d classId=1 -d studentId=14 -d type=APPRECIATION --data-urlencode "content=Very neat diagrams <b>today</b>." >/dev/null
RN=$(q "select remark_id from remarks where content like 'Very neat%'")
ok "$(q "select count(*) from parent_notifications where remark_id=$RN")" "0" "no SMS when 'notify parent' unticked"
has "$(page rohan /remarks)" "Very neat diagrams &lt;b&gt;today&lt;/b&gt;." "remark text escaped (no XSS)"
has "$(page rohan /remarks)" "Parent not notified" "student sees parent was not notified"

# teacher views
has "$(page sharma /remarks)" "Lab record not submitted" "class teacher sees other teachers' remarks on own class"
hasnot "$(page mehta /remarks)" "Lab record not submitted" "other teachers don't see them"
has "$(page verma "/remarks?classId=2")" "No remarks" "teacher class filter works"
RV=$(q "select remark_id from remarks where student_id=10 and content like 'Lab record%'")
post mehta $TM /remarks/delete -d id=$RV >/dev/null
ok "$(q "select count(*) from remarks where remark_id=$RV")" "1" "teacher cannot delete another teacher's remark"
q "update remarks set created_at = DATE_SUB(NOW(), INTERVAL 2 DAY) where remark_id=$RN"
post verma $TV /remarks/delete -d id=$RN >/dev/null
ok "$(q "select count(*) from remarks where remark_id=$RN")" "1" "own remark cannot be deleted after 24 hours"
post verma $TV /remarks/delete -d id=$RV >/dev/null
ok "$(q "select count(*) from remarks where remark_id=$RV")" "0" "teacher deletes own recent remark"
ok "$(q "select count(*) from parent_notifications where remark_id is null and student_id=10")" "1" "SMS log entry kept after remark deleted"
post admin $TA /remarks/delete -d id=$RN >/dev/null
ok "$(q "select count(*) from remarks where remark_id=$RN")" "0" "admin can delete any remark"

L=$(page admin /remarks/sms)
has "$L" "Simulated mode" "admin SMS log explains simulated mode"
has "$L" "+919100000011" "delivery log lists messages"
has "$(page admin "/remarks?type=HOMEWORK")" "Lab record" "admin filters remarks by type"
has "$(page admin /admin/dashboard)" "Parent SMS failed" "admin dashboard shows failed SMS"
echo; echo "RESULT: $pass passed, $fail failed"
