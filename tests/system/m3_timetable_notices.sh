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
D=$(date -d "next monday" +%F)            # a future Monday
for u in "admin admin@school.edu Admin@123" "sharma sharma@school.edu Teacher@123" "verma verma@school.edu Teacher@123" \
         "mehta mehta@school.edu Teacher@123" "aarav aarav@school.edu Student@123" "rohan rohan@school.edu Student@123" "kabir kabir@school.edu Student@123"; do
  set -- $u; login $1 $2 $3 >/dev/null; done
TA=$(tok admin $B/notices); TS=$(tok sharma $B/notices); TV=$(tok verma $B/notices); TM=$(tok mehta $B/notices); TK=$(tok kabir $B/notices)

echo "== MODULE 3a: Timetable =="
P=$(curl -s -b rohan.jar $B/timetable)
has "$P" "Timetable &middot; Class 10-A" "student sees own class timetable"
has "$P" "08:00 - 08:45" "weekly grid has periods"
has "$(curl -s -b rohan.jar "$B/timetable?classId=2")" "Class 10-A" "student cannot switch to another class"
ok "$(code rohan $B/timetable/my)" "403" "student has no teacher schedule"
has "$(curl -s -b mehta.jar $B/timetable/my)" "9-A &middot; History" "teacher's own weekly schedule"
has "$(curl -s -b admin.jar "$B/timetable?classId=3")" "Class 9-A" "admin views any class"
ok "$(code rohan $B/timetable/manage)" "403" "student cannot edit timetable"
ok "$(code sharma "$B/timetable/manage?classId=2")" "403" "teacher cannot edit a class they are not class teacher of"
ok "$(code sharma "$B/timetable/manage?classId=1")" "200" "class teacher can edit own class"
addslot(){ curl -s -o /dev/null -b $1.jar -c $1.jar -d "_csrf=$2&classId=$3&day=$4&startTime=$5&endTime=$6&subjectId=$7&room=R1" $B/timetable/slot/add; curl -s -b $1.jar "$B/timetable/manage?classId=$3"; }
has "$(addslot admin $TA 1 1 08:30 09:00 5)" "Clash: the class already has" "class clash blocked"
has "$(addslot admin $TA 3 1 11:30 12:15 1)" "" "" >/dev/null
N=$(q "select count(*) from timetable where class_id=3 and day_of_week=1 and start_time='11:30:00'")
has "$(addslot admin $TA 1 1 11:45 12:30 1)" "Clash: Mrs. Sunita Sharma already teaches 9-A" "teacher clash across classes blocked"
has "$(addslot admin $TA 1 1 12:00 11:00 5)" "End time must be after start time" "end before start rejected"
has "$(addslot admin $TA 1 1 12:30 13:00 4)" "No teacher is assigned" "subject without teacher rejected"
BEFORE=$(q "select count(*) from timetable where class_id=1")
has "$(addslot sharma $TS 1 2 11:30 12:15 5)" "Period added" "class teacher adds a period"
ok "$(q "select teacher_id from timetable where class_id=1 and day_of_week=2 and start_time='11:30:00'")" "4" "teacher taken from teaching assignment (Mehta)"
NEW=$(q "select timetable_id from timetable where class_id=1 and day_of_week=2 and start_time='11:30:00'")
code sharma -d "_csrf=$TS&classId=1&id=$NEW" $B/timetable/slot/delete >/dev/null
ok "$(q "select count(*) from timetable where class_id=1")" "$BEFORE" "class teacher removes a period"
ok "$(code verma -d "_csrf=$TV&classId=1&id=1" $B/timetable/slot/delete >/dev/null; q "select count(*) from timetable where timetable_id=1")" "1" "other teacher cannot delete a period"

# one-day changes, on next Monday
SA=$(q "select timetable_id from timetable where class_id=1 and day_of_week=1 and start_time='08:00:00'")   # 10-A Mon P1
TA_T=$(q "select teacher_id from timetable where timetable_id=$SA")
S9=$(q "select timetable_id from timetable where class_id=3 and day_of_week=1 and start_time='08:00:00'")   # 9-A Mon P1
T9=$(q "select teacher_id from timetable where timetable_id=$S9")
SB=$(q "select timetable_id from timetable where class_id=2 and day_of_week=1 and start_time='08:00:00'")
TB=$(q "select teacher_id from timetable where timetable_id=$SB")
echo "   (10-A Mon P1 slot $SA teacher $TA_T; 9-A slot $S9 teacher $T9; 10-B teacher $TB; date $D)"
chg(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar --data-urlencode "_csrf=$2" -d "slotId=$3&date=$4&changeType=$5&substituteId=$6" --data-urlencode "newRoom=$7" --data-urlencode "note=$8" -d "back=/timetable" $B/timetable/change; }
ok "$(code mehta "$B/timetable/change?slotId=$SB&date=$D")" "$([ $TB = 4 ] && echo 200 || echo 403)" "teacher can only change own period / own class"
ok "$(code rohan "$B/timetable/change?slotId=$SA&date=$D")" "403" "student cannot change timetable"
chg admin $TA $SA $D SUBSTITUTION $TB "" "" >/dev/null
has "$(curl -s -b admin.jar "$B/timetable/change?slotId=$SA&date=$D")" "is not free" "busy substitute rejected"
chg admin $TA $SA $(date -d "$D +1 day" +%F) CANCELLED "" "" "" >/dev/null
has "$(curl -s -b admin.jar "$B/timetable/change?slotId=$SA&date=$D")" "please choose a Monday" "date must match the period's weekday"
chg admin $TA $SA $(date -d "last monday" +%F) CANCELLED "" "" "" >/dev/null
has "$(curl -s -b admin.jar "$B/timetable/change?slotId=$SA&date=$D")" "today or a future date" "past dates rejected"
chg admin $TA $SA $D ROOM_CHANGE "" "" "" >/dev/null
has "$(curl -s -b admin.jar "$B/timetable/change?slotId=$SA&date=$D")" "enter the new room" "room change needs a room"
ok "$(chg admin $TA $S9 $D CANCELLED '' '' 'Teacher on exam duty')" "302" "admin cancels 9-A period (frees its teacher)"
ok "$(chg sharma $TS $SA $D SUBSTITUTION $T9 '' 'Revise chapter 3')" "302" "class teacher assigns the now-free teacher as substitute"
ok "$(q "select change_type, substitute_teacher_id from timetable_changes where timetable_id=$SA and change_date='$D'" | tr '\t' ' ')" "SUBSTITUTION $T9" "substitution stored"
W=$(curl -s -b rohan.jar "$B/timetable?week=$D")
SUBNAME=$(q "select name from users where user_id=$T9")
has "$W" "Substitute: $SUBNAME" "student timetable shows the substitute"
has "$W" "Revise chapter 3" "student sees the change note"
has "$(curl -s -b rohan.jar "$B/timetable")" "Upcoming changes" "upcoming changes panel shown"
has "$(curl -s -b rohan.jar $B/notifications)" "Timetable change on" "class students notified"
hasnot "$(curl -s -b kabir.jar $B/notifications)" "Timetable change on" "other class not notified"
SUBJAR=$( [ $T9 = 2 ] && echo sharma || ([ $T9 = 3 ] && echo verma || echo mehta) )
has "$(curl -s -b $SUBJAR.jar "$B/timetable/my?week=$D")" "Covering for" "substitute's schedule shows the covered period"
has "$(curl -s -b $SUBJAR.jar $B/notifications)" "You are substituting" "substitute teacher notified"
has "$(curl -s -b admin.jar $B/admin/dashboard)" "Substitute: $SUBNAME" "admin dashboard lists upcoming changes"
CID=$(q "select change_id from timetable_changes where timetable_id=$SA and change_date='$D'")
code sharma -d "_csrf=$TS&changeId=$CID&back=/timetable" $B/timetable/change/delete >/dev/null
ok "$(q "select count(*) from timetable_changes where timetable_id=$SA")" "0" "change withdrawn"
has "$(curl -s -b rohan.jar $B/notifications)" "change withdrawn" "students told change was withdrawn"
ok "$(curl -s -o /dev/null -w '%{redirect_url}' -b admin.jar -d "_csrf=$TA&changeId=99999&back=https://evil.example" $B/timetable/change/delete)" "$B/timetable" "no open redirect via back parameter"
has "$(curl -s -b aarav.jar $B/student/dashboard)" "Today &middot;" "student dashboard shows today's classes"
has "$(curl -s -b mehta.jar $B/teacher/dashboard)" "Today &middot;" "teacher dashboard shows today's schedule"

echo; echo "== MODULE 3b: Notices =="
L=$(curl -s -b rohan.jar $B/notices)
has "$L" "Science Exhibition" "student sees school-wide notice"
has "$L" "Maths Unit Test" "10-A student sees own class notice"
hasnot "$(curl -s -b kabir.jar $B/notices)" "Maths Unit Test" "10-B student does not see 10-A notice"
N10A=$(q "select notice_id from notices where title like 'Maths Unit%'")
ok "$(code kabir "$B/notices/view?id=$N10A")" "403" "other class cannot open the notice directly"
ok "$(code kabir $B/notices/form)" "403" "student cannot open notice form"
ok "$(code kabir -F "_csrf=$TK" -F title=x -F content=y -F category=GENERAL -F scope=SCHOOL $B/notices/save)" "403" "student cannot post notices"
has "$(curl -s -b rohan.jar "$B/notices?category=HOLIDAY")" "Winter Break" "category filter shows matching"
hasnot "$(curl -s -b rohan.jar "$B/notices?category=HOLIDAY")" "Science Exhibition" "category filter hides others"
q "insert into notices(title,content,category,scope,expiry_date,posted_by) values('Old Sports Day','x','SPORTS','SCHOOL','2020-01-01',1)"
hasnot "$(curl -s -b rohan.jar $B/notices)" "Old Sports Day" "expired notice hidden from students"
has "$(curl -s -b admin.jar $B/notices)" "Expired" "admin still sees expired notice"
has "$(curl -s -b verma.jar -F "_csrf=$TV" -F "title=Lab" -F "content=x" -F category=ACADEMIC -F scope=CLASS -F classId=3 $B/notices/save)" "only post notices for classes you teach" "teacher cannot post for a class they don't teach"
has "$(curl -s -b verma.jar -F "_csrf=$TV" -F "title=Lab" -F "content=x" -F category=ACADEMIC -F scope=CLASS -F classId=1 -F subjectId=7 $B/notices/save)" "not taught in the selected class" "subject must be taught in the class"
has "$(curl -s -b verma.jar -F "_csrf=$TV" -F "title=Lab" -F "content=x" -F category=ACADEMIC -F scope=CLASS -F classId=1 -F expiryDate=2020-01-01 $B/notices/save)" "cannot be in the past" "past expiry rejected"
printf 'Lab safety rules' > lab.txt
ok "$(code verma -F "_csrf=$TV" -F "title=Physics Practical Schedule" -F "content=Practicals start next week. Bring lab coats." -F category=ACADEMIC -F scope=SCHOOL -F classId=1 -F subjectId=2 -F file=@lab.txt $B/notices/save)" "302" "teacher posts class notice with attachment"
NV=$(q "select notice_id from notices where title='Physics Practical Schedule'")
ok "$(q "select scope, class_id from notices where notice_id=$NV" | tr '\t' ' ')" "CLASS 1" "teacher notice forced to class-level (not school-wide)"
has "$(curl -s -b rohan.jar $B/notifications)" "New notice for your class: Physics Practical Schedule" "class students notified of notice"
hasnot "$(curl -s -b kabir.jar $B/notifications)" "Physics Practical" "other class not notified"
ok "$(curl -s -b rohan.jar "$B/notices/download?id=$NV")" "Lab safety rules" "student downloads notice attachment"
ok "$(code kabir "$B/notices/download?id=$NV")" "403" "other class cannot download attachment"
ok "$(code mehta "$B/notices/form?id=$NV")" "403" "another teacher cannot edit the notice"
ok "$(code verma -F "_csrf=$TV" -F id=$NV -F "title=Physics Practical Schedule (updated)" -F "content=Starts Wednesday." -F category=ACADEMIC -F classId=1 -F removeFile=on $B/notices/save)" "302" "author edits notice and removes attachment"
ok "$(q "select concat(title,'|',ifnull(stored_name,'none')) from notices where notice_id=$NV")" "Physics Practical Schedule (updated)|none" "edit saved, attachment removed"
ok "$(code admin -F "_csrf=$TA" -F "title=Republic Day Celebration" -F "content=Assembly at 8 AM" -F category=EVENT -F scope=SCHOOL -F pinned=on $B/notices/save)" "302" "admin posts pinned school-wide notice"
has "$(curl -s -b kabir.jar $B/notifications)" "New notice: Republic Day" "all students notified of school-wide notice"
has "$(curl -s -b mehta.jar $B/notifications)" "New notice: Republic Day" "teachers notified of school-wide notice"
FIRST=$(curl -s -b kabir.jar $B/notices | grep -o 'class="t">[^<]*<span class="pin"' | head -1)
has "$(curl -s -b kabir.jar $B/notices | grep -A1 'class="notice-item"' | head -3)" "pin" "pinned notice listed first"
code admin -d "_csrf=$TA&id=$NV" $B/notices/delete >/dev/null
ok "$(q "select count(*) from notices where notice_id=$NV")" "0" "admin deletes a teacher's notice"
has "$(curl -s -b rohan.jar $B/student/dashboard)" "Latest Notices" "dashboard shows latest notices"
has "$(curl -s -b rohan.jar "$B/notices?category=%3Cscript%3E")" "Notices" "bad category handled safely"
echo; echo "RESULT: $pass passed, $fail failed"
