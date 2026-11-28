<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="${doubt.title}" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/doubts">&larr; All doubts</a></p>

<div class="card">
    <div class="toolbar" style="margin-bottom:6px">
        <h1 style="margin:0"><c:out value="${doubt.title}" /></h1>
        <span class="badge ${doubt.resolved ? 'green' : 'orange'}" style="font-size:13px">${doubt.resolved ? 'Resolved' : 'Open'}</span>
    </div>
    <p class="muted" style="margin-top:0">
        <span class="badge"><c:out value="${doubt.subjectName}" /></span> <span class="badge">Class <c:out value="${doubt.className}" /></span>
        &middot; asked by <c:out value="${doubt.studentName}" /> on <fmt:formatDate value="${doubt.createdAt}" pattern="dd MMM yyyy, HH:mm" />
    </p>
    <div style="white-space:pre-wrap; line-height:1.6; margin:14px 0"><c:out value="${doubt.description}" /></div>
    <c:if test="${doubt.hasFile}">
        <p><a href="${ctx}/doubts/download?id=${doubt.doubtId}">&#128206; <c:out value="${doubt.fileName}" /></a> <span class="muted">(${doubt.fileSizeLabel})</span></p>
    </c:if>
    <div class="actions" style="margin-top:12px">
        <c:choose>
            <c:when test="${canMeToo}">
                <form class="inline" method="post" action="${ctx}/doubts/metoo">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${doubt.doubtId}">
                    <button class="btn small ${doubt.meTooByMe ? '' : 'secondary'}" type="submit">&#9995; ${doubt.meTooByMe ? 'You have this doubt too' : 'I have this doubt too'} (${doubt.meTooCount})</button>
                </form>
            </c:when>
            <c:otherwise><span class="muted">&#9995; ${doubt.meTooCount} classmate(s) have this doubt too</span></c:otherwise>
        </c:choose>
        <c:if test="${canResolve}">
            <form class="inline" method="post" action="${ctx}/doubts/status">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${doubt.doubtId}">
                <input type="hidden" name="action" value="${doubt.resolved ? 'reopen' : 'resolve'}">
                <button class="btn small secondary" type="submit">${doubt.resolved ? 'Reopen' : 'Mark as resolved'}</button>
            </form>
        </c:if>
        <c:if test="${canModerate or doubt.studentId == me.userId}">
            <form class="inline" method="post" action="${ctx}/doubts/delete" onsubmit="return confirm('Delete this doubt and all its replies?')">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${doubt.doubtId}">
                <button class="btn small danger" type="submit">Delete</button>
            </form>
        </c:if>
    </div>
</div>

<h2>${replies.size()} ${replies.size() == 1 ? 'Reply' : 'Replies'}</h2>
<c:forEach var="r" items="${replies}">
    <div class="card" style="${r.accepted ? 'border:2px solid var(--success)' : r.byTeacher ? 'border-left:4px solid var(--primary-light)' : ''}">
        <div class="toolbar" style="margin-bottom:6px">
            <div>
                <strong><c:out value="${r.userName}" /></strong>
                <span class="badge ${r.byTeacher ? 'green' : r.roleLabel == 'CR' ? 'orange' : ''}"><c:out value="${r.roleLabel}" /></span>
                <c:if test="${r.accepted}"><span class="badge green">&#10004; Accepted answer</span></c:if>
                <span class="muted" style="font-size:12px"> &middot; <fmt:formatDate value="${r.createdAt}" pattern="dd MMM yyyy, HH:mm" /></span>
            </div>
            <div class="actions">
                <c:if test="${canResolve and not r.accepted}">
                    <form class="inline" method="post" action="${ctx}/doubts/accept">
                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="replyId" value="${r.replyId}">
                        <button class="btn small success" type="submit">&#10004; Accept answer</button>
                    </form>
                </c:if>
                <c:if test="${canModerate or r.userId == me.userId}">
                    <form class="inline" method="post" action="${ctx}/doubts/reply/delete" onsubmit="return confirm('Delete this reply?')">
                        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="replyId" value="${r.replyId}">
                        <button class="btn small secondary" type="submit">Delete</button>
                    </form>
                </c:if>
            </div>
        </div>
        <div style="white-space:pre-wrap; line-height:1.6"><c:out value="${r.content}" /></div>
    </div>
</c:forEach>
<c:if test="${empty replies}"><div class="card empty">No replies yet.</div></c:if>

<c:choose>
    <c:when test="${canReply}">
        <div class="card">
            <h2>Your reply</h2>
            <form method="post" action="${ctx}/doubts/reply">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${doubt.doubtId}">
                <div class="row"><textarea name="content" required maxlength="5000" placeholder="Explain the answer..."></textarea></div>
                <button class="btn" type="submit">Post Reply</button>
            </form>
        </div>
    </c:when>
    <c:when test="${me.role == 'ADMIN'}"><p class="muted">Administrators can view and remove content but do not take part in class discussions.</p></c:when>
</c:choose>
<%@ include file="../common/footer.jsp" %>
