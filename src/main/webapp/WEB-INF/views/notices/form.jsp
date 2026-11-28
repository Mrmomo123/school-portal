<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="isNew" value="${notice.noticeId == 0}" />
<c:set var="pageTitle" value="${isNew ? 'Post Notice' : 'Edit Notice'}" />
<%@ include file="../common/header.jsp" %>
<h1>${isNew ? 'Post a Notice' : 'Edit Notice'}</h1>
<div class="card">
<form method="post" action="${ctx}/notices/save" enctype="multipart/form-data">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <c:if test="${!isNew}"><input type="hidden" name="id" value="${notice.noticeId}"></c:if>

    <div class="grid2">
        <div class="row"><label>Title *</label><input type="text" name="title" maxlength="200" required value="<c:out value='${notice.title}'/>"></div>
        <div class="row"><label>Category *</label>
            <select name="category" required>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.key}" ${notice.category == cat.key ? 'selected' : ''}><c:out value="${cat.value}" /></option>
                </c:forEach>
            </select></div>
    </div>

    <div class="row"><label>Notice *</label><textarea name="content" required style="min-height:160px"><c:out value="${notice.content}" /></textarea></div>

    <div class="grid2">
        <c:choose>
            <c:when test="${me.role == 'ADMIN'}">
                <div class="row"><label>Audience *</label>
                    <select name="scope" id="scope" onchange="toggleClass()">
                        <option value="SCHOOL" ${notice.scope == 'SCHOOL' ? 'selected' : ''}>School-wide (all students and teachers)</option>
                        <option value="CLASS" ${notice.scope == 'CLASS' ? 'selected' : ''}>One class</option>
                    </select></div>
            </c:when>
            <c:otherwise><input type="hidden" name="scope" value="CLASS"></c:otherwise>
        </c:choose>
        <div class="row" id="classRow"><label>Class *</label>
            <select name="classId">
                <option value="">-- Select class --</option>
                <c:forEach var="cl" items="${classes}">
                    <option value="${cl.classId}" ${notice.classId == cl.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option>
                </c:forEach>
            </select></div>
        <div class="row" id="subjectRow"><label>Subject (optional)</label>
            <select name="subjectId">
                <option value="">-- Not subject-specific --</option>
                <c:forEach var="s" items="${subjects}">
                    <option value="${s.subjectId}" ${notice.subjectId == s.subjectId ? 'selected' : ''}><c:out value="${s.name}" /></option>
                </c:forEach>
            </select></div>
        <div class="row"><label>Show until (optional)</label>
            <input type="date" name="expiryDate" value="<fmt:formatDate value='${notice.expiryDate}' pattern='yyyy-MM-dd' />">
            <div class="hint">Students stop seeing the notice after this date.</div></div>
    </div>

    <div class="row"><label>Attachment (optional)</label>
        <c:if test="${notice.hasFile}">
            <p class="muted" style="margin:0 0 6px">Current: <c:out value="${notice.fileName}" />
               &nbsp;<label style="display:inline; font-weight:normal"><input type="checkbox" name="removeFile"> remove</label></p>
        </c:if>
        <input type="file" name="file" accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.txt,.jpg,.jpeg,.png">
        <div class="hint">e.g. circular, registration form or poster &middot; max 10 MB.</div></div>

    <div class="row"><label><input type="checkbox" name="pinned" ${notice.pinned ? 'checked' : ''}> Pin to top</label></div>

    <div class="actions">
        <button class="btn" type="submit">${isNew ? 'Publish & Notify' : 'Save Changes'}</button>
        <a class="btn secondary" href="${ctx}/notices">Cancel</a>
    </div>
</form>
</div>
<script>
function toggleClass() {
    var s = document.getElementById('scope');
    var show = !s || s.value === 'CLASS';
    document.getElementById('classRow').style.display = show ? '' : 'none';
    document.getElementById('subjectRow').style.display = show ? '' : 'none';
}
toggleClass();
</script>
<%@ include file="../common/footer.jsp" %>
