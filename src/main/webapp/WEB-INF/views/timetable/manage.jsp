<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Edit Weekly Timetable" />
<%@ include file="../common/header.jsp" %>
<h1>Edit Weekly Timetable</h1>
<c:choose>
<c:when test="${empty classes}">
    <div class="card empty">Only the administrator or a class teacher can edit a class timetable. You are not class teacher of any class.</div>
</c:when>
<c:otherwise>
<div class="toolbar">
    <form method="get" action="${ctx}/timetable/manage" class="actions">
        <select name="classId" onchange="this.form.submit()" style="max-width:160px">
            <c:forEach var="cl" items="${classes}">
                <option value="${cl.classId}" ${cl.classId == schoolClass.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option>
            </c:forEach>
        </select>
        <noscript><button class="btn small" type="submit">Show</button></noscript>
    </form>
    <a class="btn secondary" href="${ctx}/timetable?classId=${schoolClass.classId}">View timetable</a>
</div>

<div class="card">
    <h2>Add a period</h2>
    <c:choose>
    <c:when test="${empty assignments}">
        <div class="alert info">No subjects are assigned to this class yet. Add them under Teaching Assignments first.</div>
    </c:when>
    <c:otherwise>
    <form method="post" action="${ctx}/timetable/slot/add" class="actions">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <input type="hidden" name="classId" value="${schoolClass.classId}">
        <select name="day" required style="max-width:140px">
            <option value="">Day</option>
            <option value="1">Monday</option><option value="2">Tuesday</option><option value="3">Wednesday</option>
            <option value="4">Thursday</option><option value="5">Friday</option><option value="6">Saturday</option>
        </select>
        <input type="time" name="startTime" required style="max-width:120px" title="Start time">
        <input type="time" name="endTime" required style="max-width:120px" title="End time">
        <select name="subjectId" required style="max-width:260px">
            <option value="">Subject (teacher)</option>
            <c:forEach var="a" items="${assignments}">
                <option value="${a.subjectId}"><c:out value="${a.subjectName}" /> (<c:out value="${a.teacherName}" />)</option>
            </c:forEach>
        </select>
        <input type="text" name="room" placeholder="Room" maxlength="30" style="max-width:120px">
        <button class="btn" type="submit">Add</button>
    </form>
    <p class="hint">The teacher is taken from the subject's teaching assignment. Clashes with the class's other periods, and with the teacher's periods in other classes, are blocked.</p>
    </c:otherwise>
    </c:choose>
</div>

<div class="card" style="padding:0">
<table>
    <thead><tr><th>Day</th><th>Time</th><th>Subject</th><th>Teacher</th><th>Room</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="s" items="${slots}">
        <tr>
            <td><c:out value="${s.dayName}" /></td>
            <td><c:out value="${s.timeLabel}" /></td>
            <td><c:out value="${s.subjectName}" /></td>
            <td><c:out value="${s.teacherName}" /></td>
            <td><c:out value="${s.room}" /></td>
            <td><form class="inline" method="post" action="${ctx}/timetable/slot/delete" onsubmit="return confirm('Remove this period from the weekly timetable?')">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="classId" value="${schoolClass.classId}">
                <input type="hidden" name="id" value="${s.slotId}">
                <button class="btn small danger" type="submit">Remove</button></form></td>
        </tr>
    </c:forEach>
    <c:if test="${empty slots}"><tr><td colspan="6" class="empty">No periods yet.</td></tr></c:if>
    </tbody>
</table>
</div>
</c:otherwise>
</c:choose>
<%@ include file="../common/footer.jsp" %>
