<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${notice.title}" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/notices">&larr; All notices</a></p>
<div class="card">
    <div class="toolbar" style="margin-bottom:6px">
        <h1 style="margin:0"><c:if test="${notice.pinned}"><span class="pin">&#128204;</span> </c:if><c:out value="${notice.title}" /></h1>
        <c:if test="${canEdit}">
            <div class="actions">
                <a class="btn small secondary" href="${ctx}/notices/form?id=${notice.noticeId}">Edit</a>
                <form class="inline" method="post" action="${ctx}/notices/delete" onsubmit="return confirm('Delete this notice?')">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="id" value="${notice.noticeId}">
                    <button class="btn small danger" type="submit">Delete</button>
                </form>
            </div>
        </c:if>
    </div>
    <p class="muted" style="margin-top:0">
        <span class="badge"><c:out value="${notice.categoryLabel}" /></span>
        <span class="badge ${notice.schoolWide ? 'green' : ''}"><c:out value="${notice.audienceLabel}" /></span>
        &middot; Posted by <c:out value="${notice.postedByName}" /> on <fmt:formatDate value="${notice.postedDate}" pattern="dd MMM yyyy, HH:mm" />
        <c:if test="${not empty notice.updatedAt}"> &middot; edited <fmt:formatDate value="${notice.updatedAt}" pattern="dd MMM yyyy" /></c:if>
        <c:if test="${not empty notice.expiryDate}"> &middot; valid till <fmt:formatDate value="${notice.expiryDate}" pattern="dd MMM yyyy" /></c:if>
        <c:if test="${notice.expired}"> <span class="badge red">Expired</span></c:if>
    </p>
    <div style="white-space:pre-wrap; line-height:1.6; margin:16px 0"><c:out value="${notice.content}" /></div>
    <c:if test="${notice.hasFile}">
        <p><a class="btn" href="${ctx}/notices/download?id=${notice.noticeId}">&#11015; Download <c:out value="${notice.fileName}" /></a>
           <span class="muted">(${notice.fileSizeLabel})</span></p>
    </c:if>
</div>
<%@ include file="../common/footer.jsp" %>
