<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="My Diary" />
<%@ include file="../common/header.jsp" %>
<h1>My Diary &middot; Teacher Remarks</h1>
<p class="muted">Remarks from your teachers. Your parent / guardian is informed by SMS when a teacher chooses to notify them.</p>
<c:forEach var="r" items="${remarks}">
    <div class="card" style="${r.seen ? '' : 'border-left:4px solid var(--warn)'}">
        <div class="toolbar" style="margin-bottom:6px">
            <div>
                <span class="badge ${r.typeColor}"><c:out value="${r.typeLabel}" /></span>
                <c:if test="${not empty r.subjectName}"><span class="badge"><c:out value="${r.subjectName}" /></span></c:if>
                <c:if test="${not r.seen}"><span class="badge orange">New</span></c:if>
                <strong style="margin-left:4px"><c:out value="${r.teacherName}" /></strong>
            </div>
            <span class="muted" style="font-size:12px"><fmt:formatDate value="${r.createdAt}" pattern="dd MMM yyyy, HH:mm" /></span>
        </div>
        <div style="white-space:pre-wrap; line-height:1.6"><c:out value="${r.content}" /></div>
        <div class="muted" style="font-size:12px; margin-top:8px">
            <c:choose>
                <c:when test="${not r.notifyParent}">Parent not notified</c:when>
                <c:when test="${r.smsStatus == 'SENT'}">&#10003; Parent informed by SMS<c:if test="${r.smsSimulated}"> (simulated)</c:if></c:when>
                <c:when test="${r.smsStatus == 'SKIPPED'}">Parent could not be notified (no phone number on record)</c:when>
                <c:when test="${r.smsStatus == 'FAILED'}">SMS to parent could not be delivered</c:when>
                <c:otherwise>SMS to parent is being sent</c:otherwise>
            </c:choose>
        </div>
    </div>
</c:forEach>
<c:if test="${empty remarks}"><div class="card empty">No remarks yet.</div></c:if>
<%@ include file="../common/footer.jsp" %>
