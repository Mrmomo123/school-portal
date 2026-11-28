<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Teacher Dashboard" />
<%@ include file="../common/header.jsp" %>
<c:set var="heroSub" value="${empty me.deptName ? 'Teacher' : me.deptName.concat(' department')}" />
<c:set var="heroChips">
    <a class="chip" href="${ctx}/timetable/my"><svg class="ic"><use href="#i-clock"/></svg>${todaySlots.size()} periods today</a>
    <a class="chip" href="${ctx}/notifications"><svg class="ic"><use href="#i-bell"/></svg>${unreadCount} unread</a>
</c:set>
<%@ include file="../common/hero.jspf" %>

<div class="tiles">
    <a class="tile stat mc-notes" href="${ctx}/teacher/notes/pending"><div class="num">${pendingCount}</div><div class="label">Notes awaiting your approval</div></a>
    <a class="tile stat mc-doubt" href="${ctx}/doubts?unanswered=1"><div class="num">${unansweredDoubts}</div><div class="label">Student doubts waiting for a teacher's answer</div></a>
    <a class="tile stat mc-result" href="${ctx}/results/manage"><div class="num">${draftResults}</div><div class="label">Result sheets in draft (not yet published)</div></a>
</div>
<div class="tiles">
    <a class="tile mc-notes" href="${ctx}/teacher/notes"><span class="tile-ic"><svg class="ic"><use href="#i-book-open"/></svg></span><div class="title">Academic Notes</div><div class="label">Upload notes for your classes.</div></a>
    <a class="tile mc-time" href="${ctx}/timetable/my"><span class="tile-ic"><svg class="ic"><use href="#i-calendar-days"/></svg></span><div class="title">My Schedule</div><div class="label">Your periods this week, including substitutions.</div></a>
    <a class="tile mc-diary" href="${ctx}/remarks/new"><span class="tile-ic"><svg class="ic"><use href="#i-notebook-pen"/></svg></span><div class="title">Write a Remark</div><div class="label">Digital diary entry; parents are informed by SMS.</div></a>
    <a class="tile mc-notice" href="${ctx}/notices/form"><span class="tile-ic"><svg class="ic"><use href="#i-megaphone"/></svg></span><div class="title">Post a Notice</div><div class="label">Class-level or subject-related notice.</div></a>
</div>

<div class="section-title"><h2><svg class="ic"><use href="#i-clock"/></svg>Today &middot; <c:out value="${todayLabel}" /></h2><a href="${ctx}/timetable/my">Full week &rarr;</a></div>
<div class="card day-list">
    <c:forEach var="s" items="${todaySlots}">
        <div class="slot s${s.subjectId % 8} ${s.covering ? 'covering' : s.cancelled ? 'cancelled' : s.changed ? 'changed' : ''}">
            <span class="when"><c:out value="${s.timeLabel}" /></span>
            <span><span class="subj"><c:out value="${s.className}" /> &middot; <c:out value="${s.subjectName}" /></span>
                <span class="meta"> &middot; <c:out value="${s.effectiveRoom}" /></span>
                <c:choose>
                    <c:when test="${s.covering}"><span class="chg"> &nbsp;Covering for <c:out value="${s.teacherName}" /></span></c:when>
                    <c:when test="${s.substituted}"><span class="chg"> &nbsp;Covered by <c:out value="${s.substituteName}" /></span></c:when>
                    <c:when test="${s.changed}"><span class="chg"> &nbsp;<c:out value="${s.changeLabel}" /></span></c:when>
                </c:choose></span>
        </div>
    </c:forEach>
    <c:if test="${empty todaySlots}"><div class="empty">No periods today.</div></c:if>
</div>
<%@ include file="../common/latest-notices.jspf" %>
<%@ include file="../common/footer.jsp" %>
