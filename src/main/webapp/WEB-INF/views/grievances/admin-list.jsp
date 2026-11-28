<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Grievances" />
<%@ include file="../common/header.jsp" %>
<h1>Grievance Redressal</h1>

<div class="tiles">
    <a class="tile" href="${ctx}/grievances?status=OPEN"><div class="num">${openCount}</div><div class="label">Open grievances</div></a>
    <div class="tile"><div class="num"><c:choose><c:when test="${empty avgDays}">&ndash;</c:when><c:otherwise><fmt:formatNumber value="${avgDays}" maxFractionDigits="1" /></c:otherwise></c:choose></div>
        <div class="label">Average days to resolve</div></div>
</div>

<form method="get" action="${ctx}/grievances" class="card actions" style="padding:14px">
    <input type="text" name="q" value="<c:out value='${q}'/>" placeholder="Search..." maxlength="100" style="max-width:200px">
    <select name="status" style="max-width:170px">
        <option value="">All statuses</option>
        <option value="OPEN" ${statusFilter == 'OPEN' ? 'selected' : ''}>All open</option>
        <c:forEach var="st" items="${statuses}"><option value="${st.key}" ${statusFilter == st.key ? 'selected' : ''}><c:out value="${st.value}" /></option></c:forEach>
    </select>
    <select name="category" style="max-width:200px">
        <option value="">All categories</option>
        <c:forEach var="cat" items="${categories}"><option value="${cat.key}" ${categoryFilter == cat.key ? 'selected' : ''}><c:out value="${cat.value}" /></option></c:forEach>
    </select>
    <select name="priority" style="max-width:150px">
        <option value="">Any priority</option>
        <option value="HIGH" ${priorityFilter == 'HIGH' ? 'selected' : ''}>High</option>
        <option value="MEDIUM" ${priorityFilter == 'MEDIUM' ? 'selected' : ''}>Medium</option>
        <option value="LOW" ${priorityFilter == 'LOW' ? 'selected' : ''}>Low</option>
    </select>
    <button class="btn" type="submit">Filter</button>
    <a href="${ctx}/grievances">Clear</a>
</form>

<div class="card" style="padding:0">
<table>
    <thead><tr><th>Ref.</th><th>Title</th><th>Category</th><th>Submitted by</th><th>Date</th><th>Priority</th><th>Status</th></tr></thead>
    <tbody>
    <c:forEach var="g" items="${grievances}">
        <tr>
            <td><a href="${ctx}/grievances/view?id=${g.grievanceId}"><c:out value="${g.reference}" /></a></td>
            <td><a href="${ctx}/grievances/view?id=${g.grievanceId}"><c:out value="${g.title}" /></a></td>
            <td><c:out value="${g.categoryLabel}" /></td>
            <td><c:choose><c:when test="${g.anonymous}"><span class="muted">Anonymous</span></c:when><c:otherwise><c:out value="${g.submittedByLabel}" /></c:otherwise></c:choose></td>
            <td class="muted"><fmt:formatDate value="${g.submissionDate}" pattern="dd MMM yyyy" /></td>
            <td><span class="badge ${g.priority == 'HIGH' ? 'red' : g.priority == 'MEDIUM' ? 'orange' : ''}"><c:out value="${g.priority}" /></span></td>
            <td><span class="badge ${g.statusColor}"><c:out value="${g.statusLabel}" /></span></td>
        </tr>
    </c:forEach>
    <c:if test="${empty grievances}"><tr><td colspan="7" class="empty">No grievances found.</td></tr></c:if>
    </tbody>
</table>
</div>

<h2>Grievance Report (by category and status)</h2>
<div class="card tt-wrap" style="padding:0">
<table>
    <thead><tr><th>Category</th><c:forEach var="st" items="${statuses}"><th><c:out value="${st.value}" /></th></c:forEach><th>Total</th></tr></thead>
    <tbody>
    <c:forEach var="row" items="${report}">
        <c:set var="total" value="0" />
        <tr><td><c:out value="${categories[row.key]}" /></td>
            <c:forEach var="cell" items="${row.value}"><td>${cell.value == 0 ? '<span class="muted">0</span>' : cell.value}</td><c:set var="total" value="${total + cell.value}" /></c:forEach>
            <td><strong>${total}</strong></td></tr>
    </c:forEach>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
