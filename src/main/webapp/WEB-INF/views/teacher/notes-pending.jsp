<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Pending Approvals" />
<%@ include file="../common/header.jsp" %>
<h1>Notes Awaiting Approval</h1>
<p class="muted">Notes uploaded by Class Representatives. Approved notes become visible to the whole class.</p>

<c:forEach var="n" items="${pending}">
<div class="card">
    <div class="toolbar" style="margin-bottom:8px">
        <h2 style="margin:0"><a href="${ctx}/notes/view?id=${n.noteId}"><c:out value="${n.title}" /></a></h2>
        <span class="badge orange">PENDING</span>
    </div>
    <p class="muted" style="margin-top:0">
        <c:out value="${n.className}" /> &middot; <c:out value="${n.subjectName}" /> &middot;
        by <c:out value="${n.uploaderName}" /> (CR) on <fmt:formatDate value="${n.uploadDate}" pattern="dd MMM yyyy, HH:mm" />
    </p>
    <c:if test="${not empty n.content}">
        <div style="white-space:pre-wrap; max-height:160px; overflow:auto; background:#fafbfd; border:1px solid var(--border); padding:10px; border-radius:5px"><c:out value="${n.content}" /></div>
    </c:if>
    <c:if test="${n.hasFile}">
        <p><a href="${ctx}/notes/download?id=${n.noteId}">&#128206; <c:out value="${n.fileName}" /></a> <span class="muted">(${n.fileSizeLabel})</span></p>
    </c:if>
    <form method="post" action="${ctx}/teacher/notes/review" class="actions" style="margin-top:12px">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <input type="hidden" name="id" value="${n.noteId}">
        <input type="text" name="comment" maxlength="500" placeholder="Comment (required when rejecting)" style="max-width:380px">
        <button class="btn success" type="submit" name="action" value="approve">Approve</button>
        <button class="btn danger" type="submit" name="action" value="reject">Reject</button>
    </form>
</div>
</c:forEach>
<c:if test="${empty pending}"><div class="card empty">Nothing to review. &#10004;</div></c:if>
<%@ include file="../common/footer.jsp" %>
