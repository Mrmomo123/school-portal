<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Academic Notes" />
<%@ include file="../common/header.jsp" %>
<h1>Academic Notes (All Classes)</h1>
<form method="get" action="${ctx}/admin/notes" class="actions" style="margin-bottom:16px">
    <select name="classId" style="max-width:180px">
        <option value="">All classes</option>
        <c:forEach var="cl" items="${classes}">
            <option value="${cl.classId}" ${selectedClass == cl.classId ? 'selected' : ''}><c:out value="${cl.displayName}" /></option>
        </c:forEach>
    </select>
    <select name="status" style="max-width:180px">
        <option value="">All statuses</option>
        <option value="APPROVED" ${selectedStatus == 'APPROVED' ? 'selected' : ''}>Approved</option>
        <option value="PENDING"  ${selectedStatus == 'PENDING'  ? 'selected' : ''}>Pending</option>
        <option value="REJECTED" ${selectedStatus == 'REJECTED' ? 'selected' : ''}>Rejected</option>
    </select>
    <button class="btn" type="submit">Filter</button>
</form>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Title</th><th>Class</th><th>Subject</th><th>Uploaded by</th><th>Date</th><th>Status</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="n" items="${notes}">
        <tr>
            <td><a href="${ctx}/notes/view?id=${n.noteId}"><c:out value="${n.title}" /></a></td>
            <td><c:out value="${n.className}" /></td>
            <td><c:out value="${n.subjectName}" /></td>
            <td><c:out value="${n.uploaderName}" /><c:if test="${n.uploaderRole == 'STUDENT'}"> <span class="badge">CR</span></c:if></td>
            <td class="muted"><fmt:formatDate value="${n.uploadDate}" pattern="dd MMM yyyy" /></td>
            <td><span class="badge ${n.status == 'APPROVED' ? 'green' : n.status == 'REJECTED' ? 'red' : 'orange'}"><c:out value="${n.status}" /></span></td>
            <td><form class="inline" method="post" action="${ctx}/admin/notes/delete" onsubmit="return confirm('Delete this note permanently?')">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="id" value="${n.noteId}">
                <button class="btn small danger" type="submit">Delete</button></form></td>
        </tr>
    </c:forEach>
    <c:if test="${empty notes}"><tr><td colspan="7" class="empty">No notes found.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
