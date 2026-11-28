<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="SMS Delivery Log" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/remarks">&larr; Remarks</a></p>
<h1>Parent SMS Delivery Log</h1>
<c:choose>
    <c:when test="${provider == 'log'}">
        <div class="alert info"><strong>Simulated mode</strong> (<code>sms.provider=log</code>): messages are recorded here and in the server log but no real SMS is sent.
            To send real SMS, set <code>sms.provider=http</code> and your gateway details in <code>sms.properties</code>.</div>
    </c:when>
    <c:otherwise><div class="alert success">Sending through the configured HTTP SMS gateway.</div></c:otherwise>
</c:choose>
<div class="toolbar">
    <div class="filters">
        <a class="btn small ${empty statusFilter ? '' : 'secondary'}" href="${ctx}/remarks/sms">All</a>
        <c:forEach var="st" items="${['PENDING','SENT','FAILED','SKIPPED']}">
            <a class="btn small ${statusFilter == st ? '' : 'secondary'}" href="${ctx}/remarks/sms?status=${st}">${st}</a>
        </c:forEach>
    </div>
    <div class="actions">
        <span class="muted">${pendingCount} pending &middot; ${failedCount} failed</span>
        <c:if test="${failedCount > 0}">
            <form class="inline" method="post" action="${ctx}/remarks/sms/retry-failed">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <button class="btn small" type="submit">Retry all failed</button></form>
        </c:if>
    </div>
</div>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Created</th><th>Student</th><th>Phone</th><th>Message</th><th>Status</th><th>Attempts</th><th>Provider response</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="m" items="${messages}">
        <tr>
            <td class="muted" style="white-space:nowrap"><fmt:formatDate value="${m.createdAt}" pattern="dd MMM, HH:mm" /></td>
            <td><c:out value="${m.studentName}" /><div class="muted" style="font-size:12px"><c:out value="${m.className}" /></div></td>
            <td style="white-space:nowrap"><c:out value="${empty m.phone ? '-' : m.phone}" /></td>
            <td style="max-width:340px; font-size:13px"><c:out value="${m.message}" /></td>
            <td><span class="badge ${m.statusColor}"><c:out value="${m.status}" /></span><c:if test="${m.simulated}"><div class="muted" style="font-size:11px">simulated</div></c:if></td>
            <td>${m.attempts}</td>
            <td class="muted" style="max-width:200px; font-size:12px; word-break:break-word"><c:out value="${m.providerResponse}" /></td>
            <td><c:if test="${m.status == 'FAILED'}">
                <form class="inline" method="post" action="${ctx}/remarks/sms/retry">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${m.notificationId}">
                    <button class="btn small" type="submit">Retry</button></form></c:if></td>
        </tr>
    </c:forEach>
    <c:if test="${empty messages}"><tr><td colspan="8" class="empty">No messages.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
