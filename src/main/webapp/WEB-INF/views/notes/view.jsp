<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${note.title}" />
<%@ include file="../common/header.jsp" %>
<p><a href="javascript:history.back()">&larr; Back</a></p>
<div class="card">
    <h1 style="margin-bottom:6px"><c:out value="${note.title}" /></h1>
    <p class="muted" style="margin-top:0">
        <c:out value="${note.subjectName}" /> &middot; Class <c:out value="${note.className}" /> &middot;
        Uploaded by <c:out value="${note.uploaderName}" /><c:if test="${note.uploaderRole == 'STUDENT'}"> (CR)</c:if>
        on <fmt:formatDate value="${note.uploadDate}" pattern="dd MMM yyyy" />
        <c:if test="${note.status != 'APPROVED'}">
            &middot; <span class="badge ${note.status == 'PENDING' ? 'orange' : 'red'}"><c:out value="${note.status}" /></span>
        </c:if>
    </p>
    <c:if test="${not empty note.content}">
        <div style="white-space:pre-wrap; line-height:1.6; margin:16px 0"><c:out value="${note.content}" /></div>
    </c:if>
    <c:if test="${note.hasFile}">
        <p><a class="btn" href="${ctx}/notes/download?id=${note.noteId}">&#11015; Download <c:out value="${note.fileName}" /></a>
           <span class="muted">(${note.fileSizeLabel})</span></p>
    </c:if>
    <c:if test="${not empty note.reviewComment}">
        <div class="alert info">Teacher's comment: <c:out value="${note.reviewComment}" /></div>
    </c:if>
</div>
<%@ include file="../common/footer.jsp" %>
