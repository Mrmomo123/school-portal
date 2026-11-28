<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Student Dashboard" />
<%@ include file="../common/header.jsp" %>
<c:set var="heroSub" value="Class ${me.className} · Roll No. ${me.rollNumber}${me.cr ? ' · Class Representative' : ''}" />
<c:set var="heroChips">
    <a class="chip" href="${ctx}/timetable"><svg class="ic"><use href="#i-clock"/></svg>${todaySlots.size()} classes today</a>
    <a class="chip" href="${ctx}/remarks"><svg class="ic"><use href="#i-notebook-pen"/></svg>${newRemarks} new remark${newRemarks == 1 ? '' : 's'}</a>
    <a class="chip" href="${ctx}/notifications"><svg class="ic"><use href="#i-bell"/></svg>${unreadCount} unread</a>
</c:set>
<%@ include file="../common/hero.jspf" %>

<c:if test="${newRemarks > 0}">
    <div class="alert info">&#128221; You have <strong>${newRemarks}</strong> new remark(s) from your teachers. <a href="${ctx}/remarks">Open your diary</a></div>
</c:if>

<div class="tiles">
    <a class="tile mc-notes" href="${ctx}/student/notes"><span class="tile-ic"><svg class="ic"><use href="#i-book-open"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">Class Notes</div><div class="label">Missed a class? Catch up with approved notes.</div></a>
    <a class="tile mc-time" href="${ctx}/timetable"><span class="tile-ic"><svg class="ic"><use href="#i-calendar-days"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">Timetable</div><div class="label">Your week, with substitutions and room changes.</div></a>
    <a class="tile mc-doubt" href="${ctx}/doubts"><span class="tile-ic"><svg class="ic"><use href="#i-messages-square"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">Doubt Discussion</div><div class="label">Stuck? Ask - classmates and teachers can help.</div></a>
    <a class="tile mc-result" href="${ctx}/results"><span class="tile-ic"><svg class="ic"><use href="#i-trophy"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">My Results</div><div class="label">See your marks, grades and progress.</div></a>
    <a class="tile mc-notice" href="${ctx}/notices"><span class="tile-ic"><svg class="ic"><use href="#i-megaphone"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">Notices</div><div class="label">Events, competitions, exams and holidays.</div></a>
    <a class="tile mc-diary" href="${ctx}/remarks"><span class="tile-ic"><svg class="ic"><use href="#i-notebook-pen"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">My Diary</div><div class="label">Remarks and appreciation from your teachers.</div></a>
    <a class="tile mc-griev" href="${ctx}/grievances"><span class="tile-ic"><svg class="ic"><use href="#i-shield-alert"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
        <div class="title">Grievances</div><div class="label">Report a problem - anonymously if you like.</div></a>
    <c:if test="${me.cr}">
        <a class="tile mc-notes" href="${ctx}/cr/notes"><span class="tile-ic"><svg class="ic"><use href="#i-cloud-upload"/></svg></span><svg class="ic go"><use href="#i-arrow-right"/></svg>
            <div class="title">Upload Notes (CR)</div><div class="label">Share class notes for teacher approval.</div></a>
    </c:if>
</div>

<div class="section-title"><h2><svg class="ic"><use href="#i-clock"/></svg>Today &middot; <c:out value="${todayLabel}" /></h2><a href="${ctx}/timetable">Full week &rarr;</a></div>
<div class="card day-list">
    <c:forEach var="s" items="${todaySlots}">
        <div class="slot s${s.subjectId % 8} ${s.cancelled ? 'cancelled' : s.changed ? 'changed' : ''}">
            <span class="when"><c:out value="${s.timeLabel}" /></span>
            <span><span class="subj"><c:out value="${s.subjectName}" /></span>
                <span class="meta"> &middot; <c:out value="${s.effectiveTeacherName}" /><c:if test="${not empty s.effectiveRoom}"> &middot; <c:out value="${s.effectiveRoom}" /></c:if></span>
                <c:if test="${s.changed}"><span class="chg"> &nbsp;<c:out value="${s.changeLabel}" /></span></c:if>
                <c:if test="${not empty s.changeNote}"><span class="meta"> &middot; <c:out value="${s.changeNote}" /></span></c:if></span>
        </div>
    </c:forEach>
    <c:if test="${empty todaySlots}"><div class="empty">No classes today - enjoy your day! &#127881;</div></c:if>
</div>
<%@ include file="../common/latest-notices.jspf" %>
<%@ include file="../common/footer.jsp" %>
