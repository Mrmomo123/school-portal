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
for u in "admin admin@school.edu Admin@123" "sharma sharma@school.edu Teacher@123" "mehta mehta@school.edu Teacher@123" \
         "rohan rohan@school.edu Student@123" "kabir kabir@school.edu Student@123" "aarav aarav@school.edu Student@123"; do
  set -- $u; login $1 $2 $3 >/dev/null; done
TA=$(tok admin $B/results/manage); TS=$(tok sharma $B/results/manage); TM=$(tok mehta $B/results/manage); TR=$(tok rohan $B/results); TK=$(tok kabir $B/results)
post(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar --data-urlencode "_csrf=$2" "${@:4}" "$B$3"; }
page(){ curl -s -b $1.jar "$B$2"; }
TODAY=$(date +%F)

echo "== MODULE 6: Result Viewing =="
R=$(page rohan /results)
has "$R" "Mathematics" "student sees subject-wise results"
has "$R" "<strong>11</strong> / 25" "student sees own marks"
has "$R" ">C2</span>" "grade shown"
has "$R" "Needs more practice" "teacher remark shown"
hasnot "$R" "English" "unpublished (draft) results hidden"
hasnot "$R" "Excellent" "other students' remarks not visible"
has "$R" "55%" "overall percentage computed"
has "$R" "Read-only" "marked read-only"
has "$(page aarav /results)" "<strong>23</strong> / 25" "each student sees only their own marks"
ok "$(code rohan $B/results/manage)" "403" "student cannot open result management"
ok "$(code rohan "$B/results/marks?id=1")" "403" "student cannot open marks sheet"
ok "$(post rohan $TR /results/marks/save -d id=1 -d marks_14=25)" "403" "student cannot modify marks"
ok "$(q "select marks from results where assessment_id=1 and student_id=14")" "11.0" "student's marks unchanged"
M=$(page mehta /results/manage)
has "$M" "English" "teacher sees assessments of own subjects"
hasnot "$M" "Quadratic" "teacher does not see other teachers' subjects"
ok "$(code mehta "$B/results/marks?id=1")" "403" "teacher cannot open another subject's marks"
post mehta $TM /results/publish -d id=4 -d action=publish >/dev/null; q "update assessments set published=FALSE, published_at=NULL where assessment_id=4"
post mehta $TM /results/publish -d id=1 -d action=unpublish >/dev/null
ok "$(q "select published from assessments where assessment_id=1")" "1" "teacher cannot unpublish another subject"

# create assessment
has "$(curl -s -b mehta.jar --data-urlencode "_csrf=$TM" -d "assignment=1:1&examType=UNIT_TEST&title=X&examDate=$TODAY&maxMarks=25" $B/results/assessment/save)" "only add results for subjects you teach" "cannot create for subject not taught"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "assignment=2:1&examType=UNIT_TEST&title=UT1&examDate=$TODAY&maxMarks=0" $B/results/assessment/save)" "between 1 and 1000" "max marks validated"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "assignment=2:1&examType=UNIT_TEST&title=UT1&examDate=notadate&maxMarks=25" $B/results/assessment/save)" "valid date" "date validated"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "assignment=2:1&examType=UNIT_TEST&title=&examDate=$TODAY&maxMarks=25" $B/results/assessment/save)" "enter a title" "title required"
RD=$(curl -s -o /dev/null -w '%{redirect_url}' -b sharma.jar --data-urlencode "_csrf=$TS" -d "assignment=2:1&examType=UNIT_TEST&title=Unit Test 1&examDate=$TODAY&maxMarks=25" $B/results/assessment/save)
A=$(q "select assessment_id from assessments where class_id=2")
ok "$RD" "$B/results/marks?id=$A" "teacher creates assessment for 10-B Maths"
has "$(page sharma "/results/marks?id=$A")" "Kabir Singh" "marks sheet lists students of the class"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "id=$A&marks_12=30" $B/results/marks/save)" "Roll 1: marks must be between 0 and 25" "marks above maximum rejected"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "id=$A&marks_12=abc" $B/results/marks/save)" "is not a valid number" "non-numeric marks rejected"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "id=$A&marks_12=12.25" $B/results/marks/save)" "is not a valid number" "more than one decimal rejected"
ok "$(q "select count(*) from results where assessment_id=$A")" "0" "nothing saved when there are errors"
post sharma $TS /results/marks/save -d id=$A -d marks_12=21.5 --data-urlencode "remarks_12=<b>Good</b> work" >/dev/null
ok "$(q "select concat(marks,'/',grade) from results where assessment_id=$A and student_id=12")" "21.5/A2" "marks saved, grade calculated (86% = A2)"
has "$(page kabir /results)" "No results have been published yet" "draft not visible to student"
has "$(post sharma $TS /results/publish -d id=$A -d action=publish; page sharma "/results/marks?id=$A")" "Results published" "teacher publishes"
has "$(page kabir /notifications)" "Results published: Unit Test 1 - Mathematics" "class notified on publish"
K=$(page kabir /results)
has "$K" "<strong>21.5</strong> / 25" "student sees published result"
has "$K" "&lt;b&gt;Good&lt;/b&gt; work" "remark HTML escaped"
post sharma $TS /results/marks/save -d id=$A -d marks_12=12 --data-urlencode "remarks_12=Revise" >/dev/null
ok "$(q "select concat(marks,'/',grade) from results where assessment_id=$A and student_id=12")" "12.0/C2" "teacher corrects marks after publishing"
has "$(page kabir /notifications)" "has been updated" "student notified of corrected marks"
has "$(curl -s -b sharma.jar --data-urlencode "_csrf=$TS" -d "id=$A&examType=UNIT_TEST&title=Unit Test 1&examDate=$TODAY&maxMarks=50" $B/results/assessment/save)" "cannot be changed after marks" "max marks locked once marks entered"

# CSV upload for English 10-A (draft, Mehta)
printf 'roll,marks,remark\n1,24,Great essay\n2,AB\n3,13.5\n' > ok.csv
printf '1,24\n99,10\n3,30\n3,5\n' > bad.csv
U=$(curl -s -b mehta.jar -F "_csrf=$TM" -F id=4 -F csv=@bad.csv $B/results/marks/upload)
has "$U" "no active student with roll number 99" "CSV: unknown roll reported"
has "$U" "marks must be between 0 and 25" "CSV: out-of-range marks reported"
has "$U" "appears twice" "CSV: duplicate roll reported"
ok "$(q "select concat(marks,'') from results where assessment_id=4 and student_id=10")" "20.0" "CSV with errors saves nothing"
ok "$(curl -s -o /dev/null -w '%{http_code}' -b mehta.jar -F "_csrf=$TM" -F id=4 -F csv=@ok.csv $B/results/marks/upload)" "302" "valid CSV uploaded"
ok "$(q "select group_concat(concat(student_id,':',ifnull(marks,'AB'),':',ifnull(grade,'-')) order by student_id) from results where assessment_id=4")" "10:24.0:A1,11:AB:-,14:13.5:C1" "CSV marks, absences and grades stored"
post mehta $TM /results/publish -d id=4 -d action=publish >/dev/null
has "$(page rohan /results)" "English" "published CSV results visible to student"
post mehta $TM /results/publish -d id=4 -d action=unpublish >/dev/null
hasnot "$(page rohan /results)" "English" "unpublished results hidden again"

ok "$(code admin "$B/results/marks?id=1")" "200" "admin can open any marks sheet"
ok "$(curl -s -o /dev/null -w '%{http_code}' -b admin.jar --data-urlencode "_csrf=$TA" -d "assignment=3:7&examType=MID_TERM&title=Mid Term&examDate=$TODAY&maxMarks=80" $B/results/assessment/save)" "302" "admin creates assessment for any class"
post sharma $TS /results/assessment/delete -d id=$A >/dev/null
ok "$(q "select count(*) from results where assessment_id=$A")" "0" "deleting assessment removes its results"
has "$(page sharma /teacher/dashboard)" "Result sheets in draft" "teacher dashboard shows drafts"
echo; echo "RESULT: $pass passed, $fail failed"
