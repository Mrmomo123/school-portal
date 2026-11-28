<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Class Notes" />
<%@ include file="../common/header.jsp" %>
<h1>Class Notes &middot; <c:out value="${me.className}" /></h1>
<div class="toolbar">
    <div class="filters">
        <a class="btn small ${empty selectedSubject ? '' : 'secondary'}" href="${ctx}/student/notes">All subjects</a>
        <c:forEach var="s" items="${subjects}">
            <a class="btn small ${selectedSubject == s.subjectId ? '' : 'secondary'}" href="${ctx}/student/notes?subjectId=${s.subjectId}"><c:out value="${s.name}" /></a>
        </c:forEach>
    </div>
</div>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Title</th><th>Subject</th><th>Uploaded by</th><th>Date</th><th>File</th></tr></thead>
    <tbody>
    <c:forEach var="n" items="${notes}">
        <tr>
            <td><a href="${ctx}/notes/view?id=${n.noteId}"><c:out value="${n.title}" /></a></td>
            <td><c:out value="${n.subjectName}" /></td>
            <td><c:out value="${n.uploaderName}" /><c:if test="${n.uploaderRole == 'STUDENT'}"> <span class="badge">CR</span></c:if></td>
            <td class="muted"><fmt:formatDate value="${n.uploadDate}" pattern="dd MMM yyyy" /></td>
            <td><c:choose>
                <c:when test="${n.hasFile}"><a class="btn small secondary" href="${ctx}/notes/download?id=${n.noteId}">Download</a> <span class="muted">${n.fileSizeLabel}</span></c:when>
                <c:otherwise><span class="muted">Text only</span></c:otherwise>
            </c:choose></td>
        </tr>
    </c:forEach>
    <c:if test="${empty notes}"><tr><td colspan="5" class="empty">No notes have been shared yet.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
