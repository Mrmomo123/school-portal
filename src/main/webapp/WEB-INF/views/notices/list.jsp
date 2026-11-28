<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Notices" />
<%@ include file="../common/header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">Notices &amp; Announcements</h1>
    <c:if test="${me.role != 'STUDENT'}"><a class="btn" href="${ctx}/notices/form">+ Post Notice</a></c:if>
</div>
<div class="filters" style="margin-bottom:16px">
    <a class="btn small ${empty selectedCategory ? '' : 'secondary'}" href="${ctx}/notices">All</a>
    <c:forEach var="cat" items="${categories}">
        <a class="btn small ${selectedCategory == cat.key ? '' : 'secondary'}" href="${ctx}/notices?category=${cat.key}"><c:out value="${cat.value}" /></a>
    </c:forEach>
</div>
<div class="card" style="padding:0">
    <c:forEach var="n" items="${notices}">
        <a class="notice-item" href="${ctx}/notices/view?id=${n.noticeId}">
            <div class="t"><c:if test="${n.pinned}"><span class="pin" title="Pinned">&#128204;</span> </c:if><c:out value="${n.title}" />
                <c:if test="${n.hasFile}"> <span class="muted">&#128206;</span></c:if>
                <c:if test="${n.expired}"> <span class="badge red">Expired</span></c:if></div>
            <div class="m">
                <span class="badge"><c:out value="${n.categoryLabel}" /></span>
                <span class="badge ${n.schoolWide ? 'green' : ''}"><c:out value="${n.audienceLabel}" /></span>
                &middot; <c:out value="${n.postedByName}" /> &middot; <fmt:formatDate value="${n.postedDate}" pattern="dd MMM yyyy" />
                <c:if test="${not empty n.expiryDate and not n.expired}"> &middot; valid till <fmt:formatDate value="${n.expiryDate}" pattern="dd MMM" /></c:if>
            </div>
            <div class="p"><c:out value="${n.content}" /></div>
        </a>
    </c:forEach>
    <c:if test="${empty notices}"><div class="empty">No notices.</div></c:if>
</div>
<%@ include file="../common/footer.jsp" %>
