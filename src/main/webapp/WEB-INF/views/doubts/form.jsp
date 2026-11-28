<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Ask a Doubt" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/doubts">&larr; All doubts</a></p>
<h1>Ask a Doubt</h1>
<div class="alert info">Tip: <a href="${ctx}/doubts">search existing doubts</a> first &mdash; a classmate may already have asked the same question.
    Your doubt is visible to your classmates and teachers of Class <c:out value="${me.className}" />.</div>
<div class="card">
<c:choose>
<c:when test="${empty subjects}"><div class="alert info">No subjects are assigned to your class yet.</div></c:when>
<c:otherwise>
<form method="post" action="${ctx}/doubts/save" enctype="multipart/form-data">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <div class="grid2">
        <div class="row"><label>Subject *</label>
            <select name="subjectId" required>
                <option value="">-- Select subject --</option>
                <c:forEach var="s" items="${subjects}">
                    <option value="${s.subjectId}" ${form.subjectId == s.subjectId ? 'selected' : ''}><c:out value="${s.name}" /></option>
                </c:forEach>
            </select></div>
    </div>
    <div class="row"><label>Your question (short) *</label>
        <input type="text" name="title" maxlength="200" required value="<c:out value='${form.title}'/>" placeholder="e.g. Why is the focal length of a concave mirror negative?" style="max-width:none"></div>
    <div class="row"><label>Details *</label>
        <textarea name="description" required maxlength="5000" placeholder="Explain what you tried and where you are stuck."><c:out value="${form.description}" /></textarea></div>
    <div class="row"><label>Attachment (optional)</label>
        <input type="file" name="file" accept=".pdf,.doc,.docx,.txt,.jpg,.jpeg,.png">
        <div class="hint">e.g. a photo of the problem from your notebook &middot; max 10 MB.</div></div>
    <button class="btn" type="submit">Post Doubt</button>
</form>
</c:otherwise>
</c:choose>
</div>
<%@ include file="../common/footer.jsp" %>
