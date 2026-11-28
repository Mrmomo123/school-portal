<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${g.reference}" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/grievances">&larr; ${me.role == 'ADMIN' ? 'All grievances' : 'My grievances'}</a></p>

<div class="card">
    <div class="toolbar" style="margin-bottom:6px">
        <h1 style="margin:0"><span class="muted" style="font-weight:normal"><c:out value="${g.reference}" /></span> &middot; <c:out value="${g.title}" /></h1>
        <span class="badge ${g.statusColor}" style="font-size:14px"><c:out value="${g.statusLabel}" /></span>
    </div>
    <p class="muted" style="margin-top:0">
        <span class="badge"><c:out value="${g.categoryLabel}" /></span>
        <c:if test="${me.role == 'ADMIN'}"><span class="badge ${g.priority == 'HIGH' ? 'red' : g.priority == 'MEDIUM' ? 'orange' : ''}"><c:out value="${g.priority}" /> priority</span></c:if>
        &middot; Submitted <fmt:formatDate value="${g.submissionDate}" pattern="dd MMM yyyy, HH:mm" />
        by <c:choose><c:when test="${me.role == 'STUDENT'}">you<c:if test="${g.anonymous}"> (anonymously &mdash; your name is hidden)</c:if></c:when>
                     <c:otherwise><c:out value="${g.submittedByLabel}" /></c:otherwise></c:choose>
        <c:if test="${not empty g.routedTo}"> &middot; Forwarded to <strong><c:out value="${g.routedTo}" /></strong></c:if>
    </p>
    <div style="white-space:pre-wrap; line-height:1.6; margin:14px 0"><c:out value="${g.description}" /></div>
    <c:if test="${g.hasFile}">
        <p><a href="${ctx}/grievances/download?id=${g.grievanceId}">&#128206; <c:out value="${g.fileName}" /></a> <span class="muted">(${g.fileSizeLabel})</span></p>
    </c:if>
    <c:if test="${me.role == 'STUDENT' and (g.status == 'SUBMITTED' or g.status == 'UNDER_REVIEW')}">
        <form method="post" action="${ctx}/grievances/withdraw" onsubmit="return confirm('Withdraw this grievance?')">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${g.grievanceId}">
            <button class="btn small secondary" type="submit">Withdraw grievance</button>
        </form>
    </c:if>
</div>

<c:if test="${me.role == 'ADMIN' and g.status != 'WITHDRAWN'}">
<div class="card" style="border-left:4px solid var(--primary)">
    <h2>Take Action</h2>
    <form method="post" action="${ctx}/grievances/update">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${g.grievanceId}">
        <div class="grid2">
            <div class="row"><label>Status</label>
                <select name="status">
                    <c:forEach var="st" items="${statuses}">
                        <c:if test="${st.key != 'SUBMITTED' and st.key != 'WITHDRAWN'}">
                            <option value="${st.key}" ${g.status == st.key ? 'selected' : ''}><c:out value="${st.value}" /></option>
                        </c:if>
                    </c:forEach>
                </select></div>
            <div class="row"><label>Priority</label>
                <select name="priority">
                    <option value="LOW" ${g.priority == 'LOW' ? 'selected' : ''}>Low</option>
                    <option value="MEDIUM" ${g.priority == 'MEDIUM' ? 'selected' : ''}>Medium</option>
                    <option value="HIGH" ${g.priority == 'HIGH' ? 'selected' : ''}>High</option>
                </select></div>
            <div class="row"><label>Route to authority</label>
                <select name="routedTo">
                    <option value="">-- Not forwarded --</option>
                    <c:forEach var="a" items="${authorities}"><option ${g.routedTo == a ? 'selected' : ''}><c:out value="${a}" /></option></c:forEach>
                </select></div>
        </div>
        <div class="row"><label>Remark for the student</label>
            <textarea name="remark" maxlength="2000" style="min-height:80px" placeholder="Required when forwarding, resolving or rejecting."></textarea></div>
        <button class="btn" type="submit">Update &amp; Notify Student</button>
    </form>
</div>
</c:if>

<h2>Timeline</h2>
<div class="card">
    <c:forEach var="up" items="${updates}">
        <div style="border-left:3px solid ${up.byAdmin ? 'var(--primary-light)' : 'var(--border)'}; padding:4px 0 10px 14px; margin-bottom:6px">
            <div class="muted" style="font-size:12px"><fmt:formatDate value="${up.createdAt}" pattern="dd MMM yyyy, HH:mm" /> &middot;
                <c:choose>
                    <c:when test="${me.role == 'STUDENT' and up.userId == me.userId}">You</c:when>
                    <c:otherwise><c:out value="${up.authorLabel}" /></c:otherwise>
                </c:choose></div>
            <c:if test="${up.statusChange}"><div>Status &rarr; <strong><c:out value="${up.newStatusLabel}" /></strong></div></c:if>
            <c:if test="${not empty up.remark}"><div style="white-space:pre-wrap"><c:out value="${up.remark}" /></div></c:if>
        </div>
    </c:forEach>
    <c:if test="${(me.role == 'STUDENT' and not g.closed) or me.role == 'ADMIN'}">
        <form method="post" action="${ctx}/grievances/comment" style="margin-top:12px">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${g.grievanceId}">
            <div class="row"><textarea name="remark" required maxlength="2000" style="min-height:70px"
                placeholder="${me.role == 'ADMIN' ? 'Message to the student (no status change)' : 'Add more information or ask for an update'}"></textarea></div>
            <button class="btn secondary" type="submit">Add Comment</button>
        </form>
    </c:if>
</div>
<%@ include file="../common/footer.jsp" %>
