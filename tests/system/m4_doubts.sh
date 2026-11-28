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
for u in "admin admin@school.edu Admin@123" "sharma sharma@school.edu Teacher@123" "verma verma@school.edu Teacher@123" \
         "aarav aarav@school.edu Student@123" "rohan rohan@school.edu Student@123" "kabir kabir@school.edu Student@123" "meera meera@school.edu Student@123"; do
  set -- $u; login $1 $2 $3 >/dev/null; done
TA=$(tok admin $B/doubts); TS=$(tok sharma $B/doubts); TV=$(tok verma $B/doubts); TAa=$(tok aarav $B/doubts); TR=$(tok rohan $B/doubts); TK=$(tok kabir $B/doubts); TMe=$(tok meera $B/doubts)
postf(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar -F "_csrf=$2" "${@:4}" "$B$3"; }
post(){ curl -s -o /dev/null -w '%{http_code}' -b $1.jar -c $1.jar --data-urlencode "_csrf=$2" "${@:4}" "$B$3"; }

echo "== MODULE 4: Doubt Discussion =="
L=$(curl -s -b rohan.jar $B/doubts)
has "$L" "When is the discriminant zero" "student sees class doubts"
has "$L" "Teacher answered" "answered doubt is marked"
has "$L" "2</strong> also have this doubt" "me-too count shown in list"
hasnot "$(curl -s -b kabir.jar $B/doubts)" "discriminant" "other class's doubts hidden"
ok "$(code kabir "$B/doubts/view?id=2")" "403" "other class cannot open a doubt directly"
has "$(curl -s -b verma.jar $B/doubts)" "Sign convention" "teacher of the class sees doubts"
ok "$(code admin "$B/doubts/view?id=1")" "200" "admin can view (monitoring)"
ok "$(code verma $B/doubts/new)" "403" "teacher cannot ask a doubt"
ok "$(code admin -F "_csrf=$TA" -F subjectId=1 -F title=x -F description=y $B/doubts/save)" "403" "admin cannot ask a doubt"
has "$(curl -s -b aarav.jar -F "_csrf=$TAa" -F subjectId=7 -F title=x -F description=y $B/doubts/save)" "subject taught in your class" "subject must be taught in class"
has "$(curl -s -b aarav.jar -F "_csrf=$TAa" -F subjectId=2 -F title=x -F description= $B/doubts/save)" "describe your doubt" "description required"
printf 'PNGDATA' > prob.png
R=$(curl -s -o /dev/null -w '%{redirect_url}' -b aarav.jar -F "_csrf=$TAa" -F subjectId=2 -F "title=Why does a convex lens form a virtual image?" -F "description=When the object is inside F the image is virtual. Why?" -F file=@prob.png $B/doubts/save)
D=$(q "select doubt_id from doubts where title like 'Why does a convex%'")
ok "$R" "$B/doubts/view?id=$D" "student posts doubt with attachment"
ok "$(q "select concat(class_id,'/',subject_id,'/',status) from doubts where doubt_id=$D")" "1/2/OPEN" "doubt tagged by class and subject"
has "$(curl -s -b verma.jar $B/notifications)" "New doubt in Physics (10-A) from Aarav Patel" "subject teacher notified"
ok "$(curl -s -b rohan.jar "$B/doubts/download?id=$D")" "PNGDATA" "classmate downloads attachment"
ok "$(code kabir "$B/doubts/download?id=$D")" "403" "other class cannot download attachment"
postf meera $TMe /doubts/save -F subjectId=7 -F "title=Causes of the 1857 revolt" -F "description=Please list the main causes." >/dev/null
DM=$(q "select doubt_id from doubts where title like 'Causes of the 1857%'")
ok "$(code verma "$B/doubts/view?id=$DM")" "403" "teacher who doesn't teach the class cannot view"
post verma $TV /doubts/reply -d id=$DM --data-urlencode "content=hello" >/dev/null
ok "$(q "select count(*) from doubt_replies where doubt_id=$DM")" "0" "teacher who doesn't teach the class cannot reply"
post kabir $TK /doubts/reply -d id=$D --data-urlencode "content=hi" >/dev/null
ok "$(q "select count(*) from doubt_replies where doubt_id=$D")" "0" "other class student cannot reply"

# me too
post rohan $TR /doubts/metoo -d id=$D >/dev/null
ok "$(q "select count(*) from doubt_upvotes where doubt_id=$D")" "1" "classmate marks 'me too'"
has "$(curl -s -b rohan.jar "$B/doubts/view?id=$D")" "You have this doubt too (1)" "me-too state shown"
post aarav $TAa /doubts/metoo -d id=$D >/dev/null
ok "$(q "select count(*) from doubt_upvotes where doubt_id=$D")" "1" "author cannot 'me too' own doubt"
post rohan $TR /doubts/metoo -d id=$D >/dev/null
ok "$(q "select count(*) from doubt_upvotes where doubt_id=$D")" "0" "'me too' toggles off"
post rohan $TR /doubts/metoo -d id=$D >/dev/null

# replies
has "$(post rohan $TR /doubts/reply -d id=$D --data-urlencode "content=  "; curl -s -b rohan.jar "$B/doubts/view?id=$D")" "Reply cannot be empty" "empty reply rejected"
post rohan $TR /doubts/reply -d id=$D --data-urlencode "content=Maybe because the rays diverge after the lens?" >/dev/null
has "$(curl -s -b aarav.jar $B/notifications)" "Rohan Desai replied to your doubt" "author notified of classmate reply"
post verma $TV /doubts/reply -d id=$D --data-urlencode "content=Rohan is right: refracted rays diverge, so they only appear to meet on the same side. That is a virtual, erect, magnified image (magnifying glass)." >/dev/null
has "$(curl -s -b aarav.jar $B/notifications)" "Mr. Rajesh Verma (Teacher) replied to your doubt" "author notified of teacher reply"
has "$(curl -s -b rohan.jar $B/notifications)" "replied to a doubt you follow" "followers (me-too / repliers) notified"
V=$(curl -s -b aarav.jar "$B/doubts/view?id=$D")
has "$V" "2 Replies" "all replies stored and shown"
has "$V" 'badge green">Teacher' "teacher reply labelled"
has "$(curl -s -b rohan.jar "$B/doubts?q=concave")" "Sign convention" "keyword search finds match"
hasnot "$(curl -s -b rohan.jar "$B/doubts?q=concave")" "discriminant" "keyword search excludes others"
has "$(curl -s -b rohan.jar "$B/doubts?q=100%25")" "No doubts found" "search with % handled literally"
U=$(curl -s -b sharma.jar "$B/doubts?unanswered=1")
has "$U" "Sign convention" "teacher filter: unanswered by teacher"
hasnot "$U" "convex lens" "teacher-answered doubt excluded from unanswered"
has "$(curl -s -b sharma.jar $B/teacher/dashboard)" "waiting for a teacher" "teacher dashboard shows unanswered doubts"

# accept / resolve
RV=$(q "select reply_id from doubt_replies where doubt_id=$D and user_id=3")
RR=$(q "select reply_id from doubt_replies where doubt_id=$D and user_id=14")
post rohan $TR /doubts/accept -d replyId=$RV >/dev/null
ok "$(q "select status from doubts where doubt_id=$D")" "OPEN" "non-author student cannot accept an answer"
post aarav $TAa /doubts/accept -d replyId=$RV >/dev/null
ok "$(q "select concat(d.status,'/',r.is_accepted) from doubts d join doubt_replies r on r.doubt_id=d.doubt_id where r.reply_id=$RV")" "RESOLVED/1" "author accepts teacher's answer -> resolved"
has "$(curl -s -b verma.jar $B/notifications)" "Your answer was accepted" "answer author notified"
has "$(curl -s -b aarav.jar "$B/doubts/view?id=$D" | grep -A3 'class="card" style="border:2px')" "Mr. Rajesh Verma" "accepted answer shown first"
post aarav $TAa /doubts/status -d id=$D -d action=reopen >/dev/null
ok "$(q "select concat(status,'/',(select sum(is_accepted) from doubt_replies where doubt_id=$D)) from doubts where doubt_id=$D")" "OPEN/0" "reopen clears accepted answer"
post sharma $TS /doubts/status -d id=$D -d action=resolve >/dev/null
ok "$(q "select status from doubts where doubt_id=$D")" "RESOLVED" "teacher of class marks resolved"
has "$(curl -s -b rohan.jar "$B/doubts?status=RESOLVED")" "convex lens" "status filter works"

# deletes
post rohan $TR /doubts/reply/delete -d replyId=$RV >/dev/null
ok "$(q "select count(*) from doubt_replies where reply_id=$RV")" "1" "student cannot delete someone else's reply"
post rohan $TR /doubts/reply/delete -d replyId=$RR >/dev/null
ok "$(q "select count(*) from doubt_replies where reply_id=$RR")" "0" "student deletes own reply"
post aarav $TAa /doubts/delete -d id=$D >/dev/null
ok "$(q "select count(*) from doubts where doubt_id=$D")" "1" "author cannot delete once others replied"
post sharma $TS /doubts/delete -d id=$D >/dev/null
ok "$(q "select count(*) from doubts where doubt_id=$D")" "0" "teacher of class removes doubt (moderation)"
ok "$(q "select count(*) from doubt_replies where doubt_id=$D")" "0" "its replies removed too"
ok "$(ls ${UPLOAD_DIR:-$HOME/school-portal-uploads} | wc -l)" "0" "attachment file removed"
postf kabir $TK /doubts/save -F subjectId=1 --form-string "title=<script>alert(1)</script>" --form-string "description=<b>bold</b>" >/dev/null
DK=$(q "select doubt_id from doubts where student_id=12")
V=$(curl -s -b kabir.jar "$B/doubts/view?id=$DK")
has "$V" "&lt;script&gt;alert(1)&lt;/script&gt;" "HTML in doubts is escaped (no XSS)"
post kabir $TK /doubts/delete -d id=$DK >/dev/null
ok "$(q "select count(*) from doubts where doubt_id=$DK")" "0" "author deletes own unanswered doubt"
post admin $TA /doubts/delete -d id=$DM >/dev/null
ok "$(q "select count(*) from doubts where doubt_id=$DM")" "0" "admin removes a doubt"
has "$(curl -s -b admin.jar $B/admin/dashboard)" "Open student doubts" "admin dashboard shows open doubts"
echo; echo "RESULT: $pass passed, $fail failed"
