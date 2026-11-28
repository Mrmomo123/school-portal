<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Timetable Change" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}${back}">&larr; Back to timetable</a></p>
<h1>Change a Period</h1>
<div class="card">
    <table>
        <tr><th style="width:160px">Class</th><td><c:out value="${slot.className}" /></td></tr>
        <tr><th>Date</th><td><c:out value="${slot.dateLabel}" /></td></tr>
        <tr><th>Time</th><td><c:out value="${slot.timeLabel}" /></td></tr>
        <tr><th>Subject</th><td><c:out value="${slot.subjectName}" /></td></tr>
        <tr><th>Regular teacher</th><td><c:out value="${slot.teacherName}" /></td></tr>
        <tr><th>Room</th><td><c:out value="${slot.room}" /></td></tr>
        <c:if test="${slot.changed}">
            <tr><th>Current change</th><td><span class="badge ${slot.cancelled ? 'red' : 'orange'}"><c:out value="${slot.changeLabel}" /></span>
                <span class="muted">set by <c:out value="${slot.changedByName}" /></span></td></tr>
        </c:if>
    </table>
</div>

<div class="card">
    <h2>${slot.changed ? 'Update the change' : 'Record a change for this day'}</h2>
    <form method="post" action="${ctx}/timetable/change">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <input type="hidden" name="slotId" value="${slot.slotId}">
        <input type="hidden" name="date" value="${slot.dateIso}">
        <input type="hidden" name="back" value="<c:out value='${back}'/>">
        <div class="row">
            <label><input type="radio" name="changeType" value="SUBSTITUTION" ${slot.substituted or not slot.changed ? 'checked' : ''}> Substitute teacher</label>
            <label><input type="radio" name="changeType" value="CANCELLED" ${slot.cancelled ? 'checked' : ''}> Period cancelled</label>
            <label><input type="radio" name="changeType" value="ROOM_CHANGE" ${slot.roomChanged ? 'checked' : ''}> Room change</label>
        </div>
        <div class="grid2">
            <div class="row"><label>Substitute teacher (for substitution)</label>
                <select name="substituteId">
                    <option value="">-- Select --</option>
                    <c:forEach var="t" items="${teachers}">
                        <option value="${t.userId}" ${slot.substituteTeacherId == t.userId ? 'selected' : ''}><c:out value="${t.name}" /></option>
                    </c:forEach>
                </select>
                <div class="hint">The system checks the substitute is free at this time.</div></div>
            <div class="row"><label>New room (for room change)</label>
                <input type="text" name="newRoom" maxlength="30" value="<c:out value='${slot.newRoom}'/>"></div>
        </div>
        <div class="row"><label>Note for students (optional)</label>
            <input type="text" name="note" maxlength="300" value="<c:out value='${slot.changeNote}'/>" placeholder="e.g. Bring your lab record" style="max-width:none"></div>
        <button class="btn" type="submit">Save &amp; notify class</button>
    </form>
    <c:if test="${slot.changed}">
        <form method="post" action="${ctx}/timetable/change/delete" style="margin-top:12px">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="changeId" value="${slot.changeId}">
            <input type="hidden" name="back" value="<c:out value='${back}'/>">
            <button class="btn secondary" type="submit">Withdraw change (regular period applies)</button>
        </form>
    </c:if>
</div>
<%@ include file="../common/footer.jsp" %>
