<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${teacherMode ? 'My Schedule' : 'Timetable'}" />
<%@ include file="../common/header.jsp" %>

<div class="toolbar">
    <h1 style="margin:0">
        <c:choose>
            <c:when test="${teacherMode}">My Schedule</c:when>
            <c:otherwise>Timetable &middot; Class <c:out value="${schoolClass.displayName}" /></c:otherwise>
        </c:choose>
    </h1>
    <div class="actions">
        <c:if test="${not teacherMode and me.role != 'STUDENT'}">
            <form method="get" action="${ctx}/timetable" class="actions">
                <input type="hidden" name="week" value="${grid.weekStart}">
                <select name="classId" onchange="this.form.submit()" style="max-width:140px">
                    <c:forEach var="cl" items="${classes}">
                        <option value="${cl.classId}" ${cl.classId == schoolClass.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option>
                    </c:forEach>
                </select>
                <noscript><button class="btn small" type="submit">Show</button></noscript>
            </form>
        </c:if>
        <c:if test="${canManage}">
            <a class="btn secondary" href="${ctx}/timetable/manage?classId=${schoolClass.classId}">Edit weekly timetable</a>
        </c:if>
    </div>
</div>

<c:if test="${not empty grid}">
<c:set var="weekBase" value="${teacherMode ? '/timetable/my?' : '/timetable?classId=' += schoolClass.classId += '&'}" />
<div class="toolbar">
    <div class="actions">
        <a class="btn small secondary" href="${ctx}${weekBase}week=${grid.prevWeek}">&larr; Previous week</a>
        <a class="btn small secondary" href="${ctx}${weekBase}week=${grid.todayIso}">This week</a>
        <a class="btn small secondary" href="${ctx}${weekBase}week=${grid.nextWeek}">Next week &rarr;</a>
    </div>
    <strong><c:out value="${grid.weekLabel}" /></strong>
</div>

<c:choose>
<c:when test="${empty grid.rows}">
    <div class="card empty">No periods scheduled<c:if test="${canManage}"> &mdash; <a href="${ctx}/timetable/manage?classId=${schoolClass.classId}">add the weekly timetable</a></c:if>.</div>
</c:when>
<c:otherwise>
<div class="card tt-wrap" style="padding:0">
<table class="tt">
    <thead><tr>
        <th class="time">Time</th>
        <c:forEach var="h" items="${grid.dayHeaders}" varStatus="st">
            <th class="${st.index == grid.todayIndex ? 'today' : ''}"><c:out value="${h}" /><c:if test="${st.index == grid.todayIndex}"> &middot; Today</c:if></th>
        </c:forEach>
    </tr></thead>
    <tbody>
    <c:forEach var="row" items="${grid.rows}">
        <tr>
            <td class="time"><c:out value="${row.timeLabel}" /></td>
            <c:forEach var="cell" items="${row.cells}" varStatus="st">
                <td class="${st.index == grid.todayIndex ? 'today' : ''}">
                <c:forEach var="s" items="${cell}">
                    <div class="slot s${s.subjectId % 8} ${s.covering ? 'covering' : s.cancelled ? 'cancelled' : s.changed ? 'changed' : ''}">
                        <c:choose>
                            <c:when test="${teacherMode}">
                                <div class="subj"><c:out value="${s.className}" /> &middot; <c:out value="${s.subjectName}" /></div>
                                <div class="meta"><c:out value="${s.effectiveRoom}" /></div>
                                <c:if test="${s.covering}"><div class="chg">Covering for <c:out value="${s.teacherName}" /></div></c:if>
                                <c:if test="${not s.covering and s.substituted}"><div class="chg">Covered by <c:out value="${s.substituteName}" /></div></c:if>
                                <c:if test="${not s.covering and not s.substituted and s.changed}"><div class="chg"><c:out value="${s.changeLabel}" /></div></c:if>
                            </c:when>
                            <c:otherwise>
                                <div class="subj"><c:out value="${s.subjectName}" /></div>
                                <div class="meta"><c:out value="${s.effectiveTeacherName}" /><c:if test="${not empty s.effectiveRoom}"> &middot; <c:out value="${s.effectiveRoom}" /></c:if></div>
                                <c:if test="${s.changed}"><div class="chg"><c:out value="${s.changeLabel}" /></div></c:if>
                            </c:otherwise>
                        </c:choose>
                        <c:if test="${not empty s.changeNote}"><div class="meta" title="<c:out value='${s.changeNote}'/>">&#9432; <c:out value="${s.changeNote}" /></div></c:if>
                        <c:if test="${s.dateIso >= grid.todayIso and not s.covering and
                                      (canManage or (me.role == 'TEACHER' and s.teacherId == me.userId))}">
                            <c:url var="chUrl" value="/timetable/change">
                                <c:param name="slotId" value="${s.slotId}" /><c:param name="date" value="${s.dateIso}" /><c:param name="back" value="${backUrl}" />
                            </c:url>
                            <a class="edit" href="${chUrl}">${s.changed ? 'Edit change' : 'Change'}</a>
                        </c:if>
                    </div>
                </c:forEach>
                </td>
            </c:forEach>
        </tr>
    </c:forEach>
    </tbody>
</table>
</div>
<div class="legend">
    <span class="l-reg">Regular period</span><span class="l-chg">Substitution / room change</span><span class="l-can">Cancelled</span>
    <c:if test="${teacherMode}"><span class="l-cov">You are covering</span></c:if>
</div>
</c:otherwise>
</c:choose>

<c:if test="${not teacherMode}">
    <h2 style="margin-top:24px">Upcoming changes (next 7 days)</h2>
    <div class="card" style="padding:0">
    <table>
        <thead><tr><th>Date</th><th>Time</th><th>Subject</th><th>Change</th><th>Note</th></tr></thead>
        <tbody>
        <c:forEach var="ch" items="${upcoming}">
            <tr>
                <td><c:out value="${ch.dateLabel}" /></td>
                <td><c:out value="${ch.timeLabel}" /></td>
                <td><c:out value="${ch.subjectName}" /> <span class="muted">(<c:out value="${ch.teacherName}" />)</span></td>
                <td><span class="badge ${ch.cancelled ? 'red' : 'orange'}"><c:out value="${ch.changeLabel}" /></span></td>
                <td class="muted"><c:out value="${ch.changeNote}" /></td>
            </tr>
        </c:forEach>
        <c:if test="${empty upcoming}"><tr><td colspan="5" class="empty">No changes &mdash; the regular timetable applies.</td></tr></c:if>
        </tbody>
    </table>
    </div>
</c:if>
</c:if>
<%@ include file="../common/footer.jsp" %>
