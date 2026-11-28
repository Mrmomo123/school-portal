<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Academic Notes" />
<%@ include file="../common/header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">Academic Notes</h1>
    <a class="btn ${pendingCount > 0 ? '' : 'secondary'}" href="${ctx}/teacher/notes/pending">Pending approvals (${pendingCount})</a>
</div>

<div class="card">
    <h2>Upload Notes</h2>
    <c:choose>
    <c:when test="${empty assignments}">
        <div class="alert info">You have no class/subject assignments yet. Ask the administrator to assign your subjects.</div>
    </c:when>
    <c:otherwise>
    <form method="post" action="${ctx}/teacher/notes/upload" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="grid2">
            <div class="row"><label>Class &amp; Subject *</label>
                <select name="assignment" required>
                    <option value="">-- Select --</option>
                    <c:forEach var="a" items="${assignments}">
                        <option value="${a.classId}:${a.subjectId}" ${form.classId == a.classId && form.subjectId == a.subjectId ? 'selected' : ''}><c:out value="${a.label}" /></option>
                    </c:forEach>
                </select></div>
            <div class="row"><label>Title *</label><input type="text" name="title" maxlength="200" required value="<c:out value='${form.title}'/>"></div>
        </div>
        <div class="row"><label>Notes / Description</label><textarea name="content"><c:out value="${form.content}" /></textarea></div>
        <div class="row"><label>Attach file</label><input type="file" name="file" accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt,.jpg,.jpeg,.png">
            <div class="hint">Max 10 MB. Notes uploaded by a teacher are published to the class immediately.</div></div>
        <button class="btn" type="submit">Upload &amp; Publish</button>
    </form>
    </c:otherwise>
    </c:choose>
</div>

<h2>Published Notes for My Classes</h2>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Title</th><th>Class</th><th>Subject</th><th>Uploaded by</th><th>Date</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="n" items="${notes}">
        <tr>
            <td><a href="${ctx}/notes/view?id=${n.noteId}"><c:out value="${n.title}" /></a>
                <c:if test="${n.hasFile}"> <span class="muted">&#128206;</span></c:if></td>
            <td><c:out value="${n.className}" /></td>
            <td><c:out value="${n.subjectName}" /></td>
            <td><c:out value="${n.uploaderName}" /><c:if test="${n.uploaderRole == 'STUDENT'}"> <span class="badge">CR</span></c:if></td>
            <td class="muted"><fmt:formatDate value="${n.uploadDate}" pattern="dd MMM yyyy" /></td>
            <td><form class="inline" method="post" action="${ctx}/teacher/notes/delete" onsubmit="return confirm('Delete this note permanently?')">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <input type="hidden" name="id" value="${n.noteId}">
                <button class="btn small danger" type="submit">Delete</button></form></td>
        </tr>
    </c:forEach>
    <c:if test="${empty notes}"><tr><td colspan="6" class="empty">No notes published yet.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
