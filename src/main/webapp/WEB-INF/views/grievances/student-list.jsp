<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="My Grievances" />
<%@ include file="../common/header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">My Grievances</h1>
    <a class="btn" href="${ctx}/grievances/new">+ Submit a Grievance</a>
</div>
<p class="muted">Report academic or infrastructure problems to the school administration. You can submit anonymously &mdash; your name is then never shown to anyone.</p>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Reference</th><th>Title</th><th>Category</th><th>Submitted</th><th>Status</th></tr></thead>
    <tbody>
    <c:forEach var="g" items="${grievances}">
        <tr>
            <td><a href="${ctx}/grievances/view?id=${g.grievanceId}"><c:out value="${g.reference}" /></a></td>
            <td><a href="${ctx}/grievances/view?id=${g.grievanceId}"><c:out value="${g.title}" /></a>
                <c:if test="${g.anonymous}"> <span class="badge">Anonymous</span></c:if></td>
            <td><c:out value="${g.categoryLabel}" /></td>
            <td class="muted"><fmt:formatDate value="${g.submissionDate}" pattern="dd MMM yyyy" /></td>
            <td><span class="badge ${g.statusColor}"><c:out value="${g.statusLabel}" /></span>
                <c:if test="${g.status == 'FORWARDED'}"><div class="muted" style="font-size:12px">to <c:out value="${g.routedTo}" /></div></c:if></td>
        </tr>
    </c:forEach>
    <c:if test="${empty grievances}"><tr><td colspan="5" class="empty">You have not submitted any grievances.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
