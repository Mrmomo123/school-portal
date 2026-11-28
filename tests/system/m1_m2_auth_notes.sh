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
rm -f x.jar; T=$(tok x $B/login)
has "$(curl -s -b x.jar -c x.jar -d "_csrf=$T&email=admin@school.edu&password=wrong" $B/login)" "Invalid username or password" "wrong password rejected"
ok "$(code x -X POST -d 'email=admin@school.edu&password=Admin@123' $B/login)" "403" "POST without CSRF token blocked"
ok "$(login admin admin@school.edu Admin@123)" "$B/admin/dashboard" "admin -> Administrator Dashboard"
ok "$(login verma verma@school.edu Teacher@123)" "$B/teacher/dashboard" "teacher -> Teacher Dashboard"
ok "$(login aarav aarav@school.edu Student@123)" "$B/student/dashboard" "student -> Student Dashboard"
login diya diya@school.edu Student@123 >/dev/null; login kabir kabir@school.edu Student@123 >/dev/null
login mehta mehta@school.edu Teacher@123 >/dev/null; login sharma sharma@school.edu Teacher@123 >/dev/null
has "$(curl -s -b admin.jar $B/admin/dashboard)" ">5</div>" "admin dashboard shows 5 students"
ok "$(code diya $B/admin/users)" "403" "student cannot open admin pages"
ok "$(code verma $B/student/notes)" "403" "teacher cannot open student pages"
ok "$(code admin $B/teacher/notes)" "403" "admin cannot open teacher pages"
has "$(curl -s -b aarav.jar $B/student/dashboard)" "Upload Notes (CR)" "CR sees CR menu"
hasnot "$(curl -s -b diya.jar $B/student/dashboard)" "Upload Notes (CR)" "normal student has no CR menu"
ok "$(code diya $B/cr/notes)" "403" "non-CR student cannot open CR upload page"

# admin creates a student
T=$(tok admin $B/admin/users/form?role=STUDENT)
ok "$(code admin -d "_csrf=$T&role=STUDENT&name=Test Kid&email=TestKid@School.edu&password=short&classId=1&rollNumber=9" $B/admin/users/save)" "200" "weak password re-shows form"
has "$(curl -s -b admin.jar -d "_csrf=$T&role=STUDENT&name=Test Kid&email=aarav@school.edu&password=Passw0rd1&classId=1&rollNumber=9" $B/admin/users/save)" "already uses this email" "duplicate email rejected"
ok "$(curl -s -o /dev/null -w '%{redirect_url}' -b admin.jar -d "_csrf=$T&role=STUDENT&name=Test Kid&email=TestKid@School.edu&password=Passw0rd1&classId=1&rollNumber=9&parentPhone=9111111111" $B/admin/users/save)" "$B/admin/users?role=STUDENT" "admin creates student"
ok "$(login kid testkid@school.edu Passw0rd1)" "$B/student/dashboard" "new student can log in (email case-insensitive)"
KID=$(mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select user_id from users where email='testkid@school.edu'")
code admin -d "_csrf=$T&id=$KID" $B/admin/users/toggle >/dev/null
ok "$(curl -s -o /dev/null -w '%{redirect_url}' -b kid.jar $B/student/dashboard)" "$B/login" "deactivated student's live session is ended"
has "$(rm -f k2.jar; T2=$(tok k2 $B/login); curl -s -b k2.jar -c k2.jar -d "_csrf=$T2&email=testkid@school.edu&password=Passw0rd1" $B/login)" "deactivated" "deactivated student cannot log in"
# change password
T=$(tok diya $B/profile)
has "$(curl -s -b diya.jar -d "_csrf=$T&currentPassword=bad&newPassword=NewPass123&confirmPassword=NewPass123" $B/profile)" "Current password is incorrect" "change password needs current password"
ok "$(code diya -d "_csrf=$T&currentPassword=Student@123&newPassword=NewPass123&confirmPassword=NewPass123" $B/profile)" "302" "student changes own password"
ok "$(login diya diya@school.edu NewPass123)" "$B/student/dashboard" "login works with new password"

echo; echo "== MODULE 2: Academic Notes =="
L=$(curl -s -b diya.jar $B/student/notes)
has "$L" "Quadratic Equations" "student sees approved note"
hasnot "$L" "Light - Reflection" "student does NOT see pending CR note"
ok "$(code kabir $B/notes/view?id=1)" "403" "student of 10-B cannot open 10-A note"
ok "$(code diya $B/notes/view?id=2)" "403" "student cannot open pending note directly"
printf 'Ohm law V = IR\n' > ohm.txt; printf 'MZ fake exe' > bad.exe
T=$(tok aarav $B/cr/notes)
has "$(curl -s -b aarav.jar -F "_csrf=$T" -F subjectId=2 -F title=Bad -F file=@bad.exe $B/cr/notes/upload)" "File type not allowed" "CR: .exe upload rejected"
has "$(curl -s -b aarav.jar -F "_csrf=$T" -F subjectId=7 -F title=Hist -F content=x $B/cr/notes/upload)" "subject taught in your class" "CR: subject not taught in class rejected"
has "$(curl -s -b aarav.jar -F "_csrf=$T" -F subjectId=2 -F title=Empty $B/cr/notes/upload)" "attach a file or type" "CR: empty note rejected"
ok "$(code aarav -F "_csrf=$T" -F subjectId=2 -F "title=Electricity - Ohm's Law" -F "content=See attached" -F file=@ohm.txt $B/cr/notes/upload)" "302" "CR uploads notes with file (multipart + CSRF)"
NID=$(mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select note_id from notes where title like 'Electricity%'")
ok "$(mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select status from notes where note_id=$NID")" "PENDING" "CR upload stored as PENDING"
hasnot "$(curl -s -b diya.jar $B/student/notes)" "Electricity" "pending note hidden from class"
has "$(curl -s -b admin.jar $B/admin/notes)" "All Classes" "admin notes page loads without filters"
P=$(curl -s -b verma.jar $B/teacher/notes/pending)
has "$P" "Electricity" "physics teacher sees it in Pending Approvals"
has "$(curl -s -b verma.jar $B/teacher/dashboard)" 'badge orange">' "physics teacher gets a notification"
hasnot "$(curl -s -b mehta.jar $B/teacher/notes/pending)" "Electricity" "unrelated teacher does not see it"
T=$(tok mehta $B/teacher/notes)
ok "$(code mehta -d "_csrf=$T&id=$NID&action=approve" $B/teacher/notes/review >/dev/null; mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select status from notes where note_id=$NID")" "PENDING" "unrelated teacher cannot approve"
T=$(tok verma $B/teacher/notes/pending)
code verma -d "_csrf=$T&id=2&action=reject" $B/teacher/notes/review >/dev/null
has "$(curl -s -b verma.jar $B/teacher/notes/pending)" "reason when rejecting" "reject without reason refused"
code verma -d "_csrf=$T&id=2&action=reject&comment=Incomplete, please add diagrams" $B/teacher/notes/review >/dev/null
ok "$(mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select status from notes where note_id=2")" "REJECTED" "teacher rejects CR note with reason"
code verma -d "_csrf=$T&id=$NID&action=approve" $B/teacher/notes/review >/dev/null
ok "$(mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select status from notes where note_id=$NID")" "APPROVED" "teacher approves CR note"
has "$(curl -s -b diya.jar $B/student/notes)" "Electricity" "approved note now visible to class"
ok "$(curl -s -b diya.jar $B/notes/download?id=$NID)" "Ohm law V = IR" "student downloads the file"
has "$(curl -s -D - -o /dev/null -b diya.jar $B/notes/download?id=$NID)" "filename\*=UTF-8''ohm.txt" "download has attachment filename"
ok "$(code kabir $B/notes/download?id=$NID)" "403" "other class cannot download"
N=$(curl -s -b aarav.jar $B/notifications)
has "$N" "were approved by Mr. Rajesh Verma" "CR notified of approval"
has "$N" "were rejected by Mr. Rajesh Verma: Incomplete" "CR notified of rejection with reason"
has "$(curl -s -b aarav.jar $B/cr/notes)" "Incomplete, please add diagrams" "CR sees status + teacher comment"
T=$(tok mehta $B/teacher/notes)
has "$(curl -s -b mehta.jar -F "_csrf=$T" -F assignment=1:2 -F title=Hack -F content=x $B/teacher/notes/upload)" "only upload notes for subjects you teach" "teacher cannot upload for subject not taught"
ok "$(code mehta -F "_csrf=$T" -F assignment=1:5 -F "title=Poem: The Road Not Taken" -F "content=Summary and themes" $B/teacher/notes/upload)" "302" "teacher uploads notes directly"
has "$(curl -s -b diya.jar $B/student/notes)" "The Road Not Taken" "teacher note visible immediately"
has "$(curl -s -b diya.jar '$B/student/notes?subjectId=5' ; curl -s -b diya.jar "$B/student/notes?subjectId=5")" "The Road Not Taken" "subject filter works"
hasnot "$(curl -s -b diya.jar "$B/student/notes?subjectId=5")" "Quadratic" "subject filter excludes other subjects"
has "$(curl -s -b admin.jar "$B/admin/notes?status=REJECTED")" "Light - Reflection" "admin filters notes by status"
T=$(tok admin $B/admin/notes)
code admin -d "_csrf=$T&id=$NID" $B/admin/notes/delete >/dev/null
ok "$(mysql -u"${MYSQL_ADMIN_USER:-root}" -p"${MYSQL_ADMIN_PASSWORD:-root}" -N school_portal -e "select count(*) from notes where note_id=$NID")" "0" "admin deletes a note"
ok "$(ls ${UPLOAD_DIR:-$HOME/school-portal-uploads} | wc -l)" "0" "stored file removed from disk too"
has "$(curl -s -b diya.jar "$B/student/notes?subjectId=%3Cscript%3E")" "Class Notes" "bad parameter handled safely"
echo; echo "RESULT: $pass passed, $fail failed"
