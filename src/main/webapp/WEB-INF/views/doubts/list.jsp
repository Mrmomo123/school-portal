<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Doubt Discussion" />
<%@ include file="../common/header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">Doubt Discussion<c:if test="${me.role == 'STUDENT'}"> &middot; Class <c:out value="${me.className}" /></c:if></h1>
    <c:if test="${me.role == 'STUDENT'}"><a class="btn" href="${ctx}/doubts/new">+ Ask a Doubt</a></c:if>
</div>

<form method="get" action="${ctx}/doubts" class="card actions" style="padding:14px">
    <input type="text" name="q" value="<c:out value='${q}'/>" placeholder="Search doubts..." maxlength="100" style="max-width:240px">
    <c:if test="${me.role != 'STUDENT'}">
        <select name="classId" style="max-width:140px">
            <option value="">All classes</option>
            <c:forEach var="cl" items="${classes}"><option value="${cl.classId}" ${classFilter == cl.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option></c:forEach>
        </select>
    </c:if>
    <select name="subjectId" style="max-width:170px">
        <option value="">All subjects</option>
        <c:forEach var="s" items="${subjects}"><option value="${s.subjectId}" ${subjectFilter == s.subjectId ? 'selected' : ''}><c:out value="${s.name}" /></option></c:forEach>
    </select>
    <select name="status" style="max-width:180px">
        <option value="">Open &amp; resolved</option>
        <option value="OPEN" ${statusFilter == 'OPEN' ? 'selected' : ''}>Open</option>
        <option value="RESOLVED" ${statusFilter == 'RESOLVED' ? 'selected' : ''}>Resolved</option>
    </select>
    <c:choose>
        <c:when test="${me.role == 'STUDENT'}"><label style="display:inline;font-weight:normal"><input type="checkbox" name="mine" value="1" ${mineFilter ? 'checked' : ''}> My doubts</label></c:when>
        <c:otherwise><label style="display:inline;font-weight:normal"><input type="checkbox" name="unanswered" value="1" ${unansweredFilter ? 'checked' : ''}> Not yet answered by a teacher</label></c:otherwise>
    </c:choose>
    <button class="btn" type="submit">Search</button>
    <a href="${ctx}/doubts">Clear</a>
</form>

<div class="card" style="padding:0">
    <c:forEach var="d" items="${doubts}">
        <a class="notice-item" href="${ctx}/doubts/view?id=${d.doubtId}">
            <div class="t"><c:out value="${d.title}" />
                <c:if test="${d.hasFile}"> <span class="muted">&#128206;</span></c:if></div>
            <div class="m">
                <span class="badge ${d.resolved ? 'green' : 'orange'}">${d.resolved ? 'Resolved' : 'Open'}</span>
                <span class="badge"><c:out value="${d.subjectName}" /></span>
                <c:if test="${me.role != 'STUDENT'}"><span class="badge">Class <c:out value="${d.className}" /></span></c:if>
                <c:if test="${d.teacherReplied}"><span class="badge green">&#10003; Teacher answered</span></c:if>
                &middot; <c:out value="${d.studentName}" /> &middot; <fmt:formatDate value="${d.createdAt}" pattern="dd MMM yyyy" />
                &middot; ${d.replyCount} ${d.replyCount == 1 ? 'reply' : 'replies'}
                <c:if test="${d.meTooCount > 0}"> &middot; <strong>${d.meTooCount}</strong> also have this doubt</c:if>
            </div>
            <div class="p"><c:out value="${d.description}" /></div>
        </a>
    </c:forEach>
    <c:if test="${empty doubts}"><div class="empty">No doubts found.<c:if test="${me.role == 'STUDENT'}"> <a href="${ctx}/doubts/new">Ask one</a>.</c:if></div></c:if>
</div>
<%@ include file="../common/footer.jsp" %>
