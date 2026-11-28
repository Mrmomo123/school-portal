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
for u in "admin admin@school.edu Admin@123" "sharma sharma@school.edu Teacher@123" \
         "aarav aarav@school.edu Student@123" "rohan rohan@school.edu Student@123" "kabir kabir@school.edu Student@123"; do
  set -- $u; login $1 $2 $3 >/dev/null; done
TA=$(tok admin $B/grievances); TAa=$(tok aarav $B/grievances); TR=$(tok rohan $B/grievances); TK=$(tok kabir $B/grievances)
post(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar --data-urlencode "_csrf=$2" "${@:4}" "$B$3"; }
postf(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar -F "_csrf=$2" "${@:4}" "$B$3"; }
upd(){ post admin $TA /grievances/update -d id=$1 -d status=$2 -d priority=$3 --data-urlencode "routedTo=$4" --data-urlencode "remark=$5" >/dev/null; }

echo "== MODULE 5: Grievance Redressal =="
ok "$(code sharma $B/grievances)" "403" "teacher cannot access grievances"
ok "$(code sharma $B/grievances/view?id=1)" "403" "teacher cannot open a grievance"
L=$(curl -s -b rohan.jar $B/grievances)
has "$L" "GRV-0002" "student sees own grievance"
has "$L" "Anonymous</span>" "own anonymous grievance marked"
hasnot "$L" "Ceiling fans" "student does not see others' grievances"
ok "$(code rohan $B/grievances/view?id=1)" "404" "student cannot open another student's grievance"
A=$(curl -s -b admin.jar $B/grievances)
has "$A" "Ceiling fans" "admin sees all grievances"
has "$A" "Diya Shah (10-A)" "admin sees name for non-anonymous grievance"
hasnot "$A" "Rohan" "anonymous student's name not in admin list"
AV=$(curl -s -b admin.jar "$B/grievances/view?id=2")
hasnot "$AV" "Rohan" "anonymous student's name not on admin view"
hasnot "$AV" "10-A" "anonymous student's class not on admin view"
has "$AV" "Anonymous student" "admin sees 'Anonymous student'"

has "$(curl -s -b aarav.jar -F "_csrf=$TAa" -F title=x -F description=y $B/grievances/save)" "choose a category" "category required"
has "$(curl -s -b aarav.jar -F "_csrf=$TAa" -F category=SAFETY -F title=x -F description= $B/grievances/save)" "describe the problem" "description required"
printf 'JPEGDATA' > wire.jpg
R=$(curl -s -o /dev/null -w '%{redirect_url}' -b aarav.jar -F "_csrf=$TAa" -F category=SAFETY -F "title=Loose electrical wire near the staircase" -F "description=There is an exposed wire near the 2nd floor staircase." -F anonymous=on -F file=@wire.jpg $B/grievances/save)
G=$(q "select grievance_id from grievances where title like 'Loose electrical%'")
ok "$R" "$B/grievances/view?id=$G" "student submits anonymous grievance with photo"
has "$(curl -s -b aarav.jar "$B/grievances/view?id=$G")" "Your reference number is GRV-000$G" "submission confirmation with reference number"
ok "$(q "select concat(status,'/',is_anonymous,'/',student_id) from grievances where grievance_id=$G")" "SUBMITTED/1/10" "stored with status (identity kept privately)"
N=$(curl -s -b admin.jar $B/notifications)
has "$N" "New grievance GRV-000$G (Safety / Behaviour)" "routed to administrator (notified)"
hasnot "$N" "Aarav" "admin notification has no student name"
hasnot "$(curl -s -b admin.jar "$B/grievances/view?id=$G")" "Aarav" "anonymous identity hidden on admin page"
ok "$(curl -s -b admin.jar "$B/grievances/download?id=$G")" "JPEGDATA" "admin downloads the photo"
ok "$(curl -s -b aarav.jar "$B/grievances/download?id=$G")" "JPEGDATA" "student downloads own photo"
ok "$(code kabir "$B/grievances/download?id=$G")" "404" "other students cannot download"

postf kabir $TK /grievances/save -F category=CANTEEN -F "title=Water cooler not cleaned" -F "description=The cooler near the canteen is dirty." >/dev/null
GK=$(q "select grievance_id from grievances where student_id=12")
has "$(curl -s -b admin.jar $B/grievances)" "Kabir Singh (10-B)" "named grievance shows student and class to admin"
for i in 1 2 3 4; do postf kabir $TK /grievances/save -F category=OTHER -F "title=Spam $i" -F "description=x" >/dev/null; done
has "$(curl -s -b kabir.jar -F "_csrf=$TK" -F category=OTHER -F "title=Spam 5" -F "description=x" $B/grievances/save)" "at most 5 grievances in 24 hours" "rate limit: max 5 per day"
q "delete from grievances where title like 'Spam%'"

# admin actions
upd $G FORWARDED MEDIUM "" "Sent"
has "$(curl -s -b admin.jar "$B/grievances/view?id=$G")" "choose the authority" "forwarding needs an authority"
upd $G RESOLVED MEDIUM "" ""
has "$(curl -s -b admin.jar "$B/grievances/view?id=$G")" "add a remark" "resolving needs a remark"
upd $G UNDER_REVIEW MEDIUM "Hackers Inc" ""
has "$(curl -s -b admin.jar "$B/grievances/view?id=$G")" "authority from the list" "only listed authorities allowed"
upd $G SUBMITTED MEDIUM "" ""
has "$(curl -s -b admin.jar "$B/grievances/view?id=$G")" "valid status" "invalid status rejected"
upd $G UNDER_REVIEW HIGH "" ""
ok "$(q "select concat(status,'/',priority) from grievances where grievance_id=$G")" "UNDER_REVIEW/HIGH" "admin marks under review, high priority"
has "$(curl -s -b aarav.jar $B/notifications)" "is now Under Review" "student notified of status change"
upd $G FORWARDED HIGH "Maintenance Department" "An electrician has been asked to fix it today."
ok "$(q "select concat(status,'/',routed_to) from grievances where grievance_id=$G")" "FORWARDED/Maintenance Department" "admin forwards to an authority"
V=$(curl -s -b aarav.jar "$B/grievances/view?id=$G")
has "$V" "Forwarded to <strong>Maintenance Department" "student sees where it was forwarded"
has "$V" "An electrician has been asked" "student sees admin remark in timeline"
has "$V" "anonymously" "student told their name is hidden"
upd $G FORWARDED HIGH "Maintenance Department" ""
has "$(curl -s -b admin.jar "$B/grievances/view?id=$G")" "Nothing to update" "no-op update rejected"
post aarav $TAa /grievances/update -d id=$G -d status=RESOLVED -d priority=LOW -d remark=done >/dev/null
ok "$(q "select status from grievances where grievance_id=$G")" "FORWARDED" "student cannot change status"
post aarav $TAa /grievances/comment -d id=$G --data-urlencode "remark=It is still not fixed, please hurry." >/dev/null
has "$(curl -s -b admin.jar $B/notifications)" "Follow-up on grievance GRV-000$G" "admin notified of student follow-up"
TL=$(curl -s -b admin.jar "$B/grievances/view?id=$G")
has "$TL" "Anonymous student" "student comment shown as 'Anonymous student' to admin"
hasnot "$TL" "Aarav" "still no name anywhere on admin page"
post admin $TA /grievances/comment -d id=$G --data-urlencode "remark=Electrician is on the way." >/dev/null
has "$(curl -s -b aarav.jar $B/notifications)" "Message from the administrator" "student notified of admin message"
post aarav $TAa /grievances/withdraw -d id=$G >/dev/null
ok "$(q "select status from grievances where grievance_id=$G")" "FORWARDED" "cannot withdraw once forwarded"
upd $G RESOLVED HIGH "Maintenance Department" "Wire has been insulated and the area made safe."
ok "$(q "select concat(status,'/',closed_at is not null) from grievances where grievance_id=$G")" "RESOLVED/1" "admin resolves with remark (closed date set)"
has "$(curl -s -b aarav.jar $B/grievances)" 'badge green">Resolved' "student list shows Resolved"
post aarav $TAa /grievances/comment -d id=$G --data-urlencode "remark=thanks" >/dev/null
has "$(curl -s -b aarav.jar "$B/grievances/view?id=$G")" "grievance is closed" "student cannot comment on a closed grievance"
post kabir $TK /grievances/withdraw -d id=$GK >/dev/null
ok "$(q "select status from grievances where grievance_id=$GK")" "WITHDRAWN" "student withdraws a submitted grievance"
upd $GK UNDER_REVIEW LOW "" ""
has "$(curl -s -b admin.jar "$B/grievances/view?id=$GK")" "withdrawn by the student" "admin cannot act on withdrawn grievance"
post rohan $TR /grievances/withdraw -d id=1 >/dev/null
ok "$(q "select status from grievances where grievance_id=1")" "FORWARDED" "student cannot withdraw someone else's grievance"
F=$(curl -s -b admin.jar "$B/grievances?status=OPEN&category=ACADEMIC")
has "$F" "Chemistry practicals" "admin filter: open + academic"
hasnot "$F" "Ceiling fans" "filter excludes other categories"
R=$(curl -s -b admin.jar $B/grievances)
has "$R" "Grievance Report" "report table shown"
hasnot "$R" "Average days to resolve</div>.*&ndash;" "average resolution time computed"
has "$(curl -s -b admin.jar $B/admin/dashboard)" "Open grievances" "admin dashboard shows open grievances"
echo; echo "RESULT: $pass passed, $fail failed"
ok "$(curl -s -o /dev/null -w '%{redirect_url}' -b admin.jar --data-urlencode "_csrf=$TA" -d id=1 $B/grievances/update)" "$B/grievances/view?id=1" "update without status/priority handled (no crash)"
echo "RESULT (extra): $pass passed, $fail failed"
