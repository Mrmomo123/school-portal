<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Results" />
<%@ include file="../common/header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">Results &amp; Assessments</h1>
    <a class="btn" href="${ctx}/results/form">+ New Assessment</a>
</div>
<form method="get" action="${ctx}/results/manage" class="actions" style="margin-bottom:14px">
    <select name="classId" onchange="this.form.submit()" style="max-width:160px">
        <option value="">All classes</option>
        <c:forEach var="cl" items="${classes}"><option value="${cl.classId}" ${classFilter == cl.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option></c:forEach>
    </select>
    <noscript><button class="btn small" type="submit">Filter</button></noscript>
</form>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Assessment</th><th>Class</th><th>Subject</th><th>Date</th><th>Max</th><th>Marks entered</th><th>Average</th><th>Status</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="a" items="${assessments}">
        <tr>
            <td><a href="${ctx}/results/marks?id=${a.assessmentId}"><c:out value="${a.title}" /></a><div class="muted" style="font-size:12px"><c:out value="${a.typeLabel}" /></div></td>
            <td><c:out value="${a.className}" /></td>
            <td><c:out value="${a.subjectName}" /></td>
            <td class="muted"><fmt:formatDate value="${a.examDate}" pattern="dd MMM yyyy" /></td>
            <td><c:out value="${a.maxMarksLabel}" /></td>
            <td>${a.enteredCount} / ${a.studentCount}<c:if test="${not a.complete}"> <span class="badge orange">incomplete</span></c:if></td>
            <td><c:out value="${a.average}" /></td>
            <td><span class="badge ${a.published ? 'green' : 'orange'}">${a.published ? 'Published' : 'Draft'}</span></td>
            <td><a class="btn small secondary" href="${ctx}/results/marks?id=${a.assessmentId}">Marks</a></td>
        </tr>
    </c:forEach>
    <c:if test="${empty assessments}"><tr><td colspan="9" class="empty">No assessments yet. Create one to enter marks.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
