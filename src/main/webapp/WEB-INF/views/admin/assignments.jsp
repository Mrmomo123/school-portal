<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Teaching Assignments" />
<%@ include file="../common/header.jsp" %>
<h1>Teaching Assignments</h1>
<p class="muted">Assign a subject teacher for each class. The subject teacher can upload notes for that class and approves notes uploaded by its Class Representative.</p>
<div class="card">
    <form method="post" action="${ctx}/admin/assignments/save" class="actions">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <select name="classId" required style="max-width:160px">
            <option value="">Class</option>
            <c:forEach var="cl" items="${classes}"><option value="${cl.classId}"><c:out value="${cl.displayName}" /></option></c:forEach>
        </select>
        <select name="subjectId" required style="max-width:200px">
            <option value="">Subject</option>
            <c:forEach var="s" items="${subjects}"><option value="${s.subjectId}"><c:out value="${s.name}" /></option></c:forEach>
        </select>
        <select name="teacherId" required style="max-width:220px">
            <option value="">Teacher</option>
            <c:forEach var="t" items="${teachers}"><c:if test="${t.active}"><option value="${t.userId}"><c:out value="${t.name}" /></option></c:if></c:forEach>
        </select>
        <button class="btn" type="submit">Assign</button>
    </form>
</div>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Class</th><th>Subject</th><th>Teacher</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="a" items="${assignments}">
        <tr>
            <td><c:out value="${a.className}" /></td>
            <td><c:out value="${a.subjectName}" /></td>
            <td><c:out value="${a.teacherName}" /></td>
            <td><form class="inline" method="post" action="${ctx}/admin/assignments/delete">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="id" value="${a.assignmentId}">
                <button class="btn small danger" type="submit">Remove</button></form></td>
        </tr>
    </c:forEach>
    <c:if test="${empty assignments}"><tr><td colspan="4" class="empty">No assignments yet.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
