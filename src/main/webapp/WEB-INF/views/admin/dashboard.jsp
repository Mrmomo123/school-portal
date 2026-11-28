<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Administrator Dashboard" />
<%@ include file="../common/header.jsp" %>
<c:set var="heroSub" value="Administrator" />
<c:set var="heroChips">
    <a class="chip" href="${ctx}/grievances?status=OPEN"><svg class="ic"><use href="#i-shield-alert"/></svg>${openGrievances} open grievances</a>
    <a class="chip" href="${ctx}/notifications"><svg class="ic"><use href="#i-bell"/></svg>${unreadCount} unread</a>
</c:set>
<%@ include file="../common/hero.jspf" %>
<div class="tiles">
    <a class="tile stat mc-users" href="${ctx}/admin/users?role=STUDENT"><div class="num">${studentCount}</div><div class="label">Students</div></a>
    <a class="tile stat mc-users" href="${ctx}/admin/users?role=TEACHER"><div class="num">${teacherCount}</div><div class="label">Teachers</div></a>
    <a class="tile stat mc-notice" href="${ctx}/notices"><div class="num">${noticeCount}</div><div class="label">Active notices</div></a>
    <a class="tile stat mc-griev" href="${ctx}/grievances?status=OPEN"><div class="num">${openGrievances}</div><div class="label">Open grievances</div></a>
    <a class="tile stat mc-diary" href="${ctx}/remarks/sms?status=FAILED"><div class="num">${failedSms}</div><div class="label">Parent SMS failed</div></a>
    <a class="tile stat mc-doubt" href="${ctx}/doubts?status=OPEN"><div class="num">${openDoubts}</div><div class="label">Open student doubts</div></a>
    <a class="tile stat mc-time" href="${ctx}/timetable"><div class="num">${upcomingChanges.size()}</div><div class="label">Timetable changes (next 7 days)</div></a>
</div>
<div class="tiles">
    <a class="tile mc-users" href="${ctx}/admin/users"><span class="tile-ic"><svg class="ic"><use href="#i-users"/></svg></span><div class="title">Manage Users</div><div class="label">Create accounts, assign roles and Class Representatives, reset passwords.</div></a>
    <a class="tile mc-notice" href="${ctx}/notices/form"><span class="tile-ic"><svg class="ic"><use href="#i-megaphone"/></svg></span><div class="title">Post a Notice</div><div class="label">School-wide or class announcement.</div></a>
    <a class="tile mc-time" href="${ctx}/timetable/manage"><span class="tile-ic"><svg class="ic"><use href="#i-calendar-days"/></svg></span><div class="title">Edit Timetable</div><div class="label">Weekly timetable of each class.</div></a>
    <a class="tile mc-notes" href="${ctx}/admin/notes"><span class="tile-ic"><svg class="ic"><use href="#i-book-open"/></svg></span><div class="title">Academic Notes</div><div class="label">Monitor notes uploaded across all classes.</div></a>
</div>

<div class="section-title"><h2><svg class="ic"><use href="#i-calendar-days"/></svg>Upcoming Timetable Changes</h2></div>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Date</th><th>Class</th><th>Time</th><th>Subject</th><th>Change</th></tr></thead>
    <tbody>
    <c:forEach var="ch" items="${upcomingChanges}">
        <tr><td><c:out value="${ch.dateLabel}" /></td><td><c:out value="${ch.className}" /></td><td><c:out value="${ch.timeLabel}" /></td>
            <td><c:out value="${ch.subjectName}" /> <span class="muted">(<c:out value="${ch.teacherName}" />)</span></td>
            <td><span class="badge ${ch.cancelled ? 'red' : 'orange'}"><c:out value="${ch.changeLabel}" /></span></td></tr>
    </c:forEach>
    <c:if test="${empty upcomingChanges}"><tr><td colspan="5" class="empty">No changes scheduled.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/latest-notices.jspf" %>
<%@ include file="../common/footer.jsp" %>
