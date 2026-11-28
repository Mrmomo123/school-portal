<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Remarks" />
<%@ include file="../common/header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">Student Remarks<c:if test="${me.role == 'TEACHER'}"> <span class="muted" style="font-size:14px;font-weight:normal">(written by you, and for your class as class teacher)</span></c:if></h1>
    <div class="actions">
        <c:if test="${me.role == 'TEACHER'}"><a class="btn" href="${ctx}/remarks/new">+ Write Remark</a></c:if>
        <c:if test="${me.role == 'ADMIN'}"><a class="btn secondary" href="${ctx}/remarks/sms">SMS delivery log</a></c:if>
    </div>
</div>
<form method="get" action="${ctx}/remarks" class="actions" style="margin-bottom:14px">
    <select name="classId" style="max-width:160px">
        <option value="">All classes</option>
        <c:forEach var="cl" items="${classes}"><option value="${cl.classId}" ${classFilter == cl.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option></c:forEach>
    </select>
    <c:if test="${me.role == 'ADMIN'}">
        <select name="type" style="max-width:170px">
            <option value="">All types</option>
            <c:forEach var="t" items="${types}"><option value="${t.key}" ${typeFilter == t.key ? 'selected' : ''}><c:out value="${t.value}" /></option></c:forEach>
        </select>
    </c:if>
    <button class="btn small" type="submit">Filter</button>
</form>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Date</th><th>Student</th><th>Type</th><th>Remark</th><th>By</th><th>Parent SMS</th><th>Seen</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="r" items="${remarks}">
        <tr>
            <td class="muted" style="white-space:nowrap"><fmt:formatDate value="${r.createdAt}" pattern="dd MMM yyyy" /></td>
            <td><c:out value="${r.studentName}" /><div class="muted" style="font-size:12px"><c:out value="${r.className}" /> &middot; Roll <c:out value="${r.rollNumber}" /></div></td>
            <td><span class="badge ${r.typeColor}"><c:out value="${r.typeLabel}" /></span>
                <c:if test="${not empty r.subjectName}"><div class="muted" style="font-size:12px"><c:out value="${r.subjectName}" /></div></c:if></td>
            <td style="max-width:360px"><c:out value="${r.content}" /></td>
            <td><c:out value="${r.teacherName}" /></td>
            <td><c:choose>
                <c:when test="${not r.notifyParent}"><span class="muted">Not sent</span></c:when>
                <c:otherwise><span class="badge ${r.smsStatus == 'SENT' ? 'green' : r.smsStatus == 'FAILED' ? 'red' : r.smsStatus == 'SKIPPED' ? '' : 'orange'}"><c:out value="${r.smsStatus}" /></span>
                    <c:if test="${r.smsSimulated}"><div class="muted" style="font-size:11px">simulated</div></c:if></c:otherwise>
            </c:choose></td>
            <td>${r.seen ? '&#10003;' : '<span class="muted">&ndash;</span>'}</td>
            <td><c:if test="${me.role == 'ADMIN' or (r.teacherId == me.userId and r.deletable)}">
                <form class="inline" method="post" action="${ctx}/remarks/delete" onsubmit="return confirm('Delete this remark? An SMS already sent cannot be recalled.')">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${r.remarkId}">
                    <button class="btn small secondary" type="submit">Delete</button></form></c:if></td>
        </tr>
    </c:forEach>
    <c:if test="${empty remarks}"><tr><td colspan="8" class="empty">No remarks.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
