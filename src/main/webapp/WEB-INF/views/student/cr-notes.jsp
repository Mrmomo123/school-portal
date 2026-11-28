<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Upload Notes (CR)" />
<%@ include file="../common/header.jsp" %>
<h1>Upload Notes &middot; Class Representative</h1>

<div class="card">
    <h2>Submit notes for Class <c:out value="${me.className}" /></h2>
    <p class="muted">Notes you upload are sent to the subject teacher and become visible to the class only after approval.</p>
    <c:choose>
    <c:when test="${empty subjects}">
        <div class="alert info">No subjects are assigned to your class yet. Please contact the administrator.</div>
    </c:when>
    <c:otherwise>
    <form method="post" action="${ctx}/cr/notes/upload" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="grid2">
            <div class="row"><label>Subject *</label>
                <select name="subjectId" required>
                    <option value="">-- Select subject --</option>
                    <c:forEach var="s" items="${subjects}">
                        <option value="${s.subjectId}" ${form.subjectId == s.subjectId ? 'selected' : ''}><c:out value="${s.name}" /></option>
                    </c:forEach>
                </select></div>
            <div class="row"><label>Title *</label><input type="text" name="title" maxlength="200" required value="<c:out value='${form.title}'/>"></div>
        </div>
        <div class="row"><label>Notes / Description</label><textarea name="content"><c:out value="${form.content}" /></textarea></div>
        <div class="row"><label>Attach file</label><input type="file" name="file" accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt,.jpg,.jpeg,.png">
            <div class="hint">PDF, Word, PowerPoint, Excel, text or image &middot; max 10 MB. Attach a file or type the notes (or both).</div></div>
        <button class="btn" type="submit">Submit for Approval</button>
    </form>
    </c:otherwise>
    </c:choose>
</div>

<h2>My Uploads</h2>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Title</th><th>Subject</th><th>Submitted</th><th>Status</th><th>Teacher's comment</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="n" items="${uploads}">
        <tr>
            <td><a href="${ctx}/notes/view?id=${n.noteId}"><c:out value="${n.title}" /></a></td>
            <td><c:out value="${n.subjectName}" /></td>
            <td class="muted"><fmt:formatDate value="${n.uploadDate}" pattern="dd MMM yyyy" /></td>
            <td><span class="badge ${n.status == 'APPROVED' ? 'green' : n.status == 'REJECTED' ? 'red' : 'orange'}"><c:out value="${n.status}" /></span>
                <c:if test="${not empty n.reviewerName}"><div class="muted" style="font-size:12px">by <c:out value="${n.reviewerName}" /></div></c:if></td>
            <td><c:out value="${n.reviewComment}" /></td>
            <td><c:if test="${n.status != 'APPROVED'}">
                <form class="inline" method="post" action="${ctx}/cr/notes/delete" onsubmit="return confirm('Withdraw this upload?')">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="id" value="${n.noteId}">
                    <button class="btn small danger" type="submit">Withdraw</button>
                </form></c:if></td>
        </tr>
    </c:forEach>
    <c:if test="${empty uploads}"><tr><td colspan="6" class="empty">You have not uploaded any notes yet.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
