<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Notifications" />
<%@ include file="header.jsp" %>
<div class="toolbar">
    <h1 style="margin:0">Notifications</h1>
    <c:if test="${unreadCount > 0}">
        <form method="post" action="${ctx}/notifications/read-all">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <button class="btn secondary small" type="submit">Mark all as read</button>
        </form>
    </c:if>
</div>
<div class="card" style="padding:0">
<table>
    <tbody>
    <c:forEach var="n" items="${notifications}">
        <tr style="${n.read ? '' : 'font-weight:600'}">
            <td style="width:30px">${n.read ? '' : '&#9679;'}</td>
            <td><c:choose>
                <c:when test="${not empty n.link}"><a href="${ctx}${n.link}"><c:out value="${n.message}" /></a></c:when>
                <c:otherwise><c:out value="${n.message}" /></c:otherwise>
            </c:choose></td>
            <td class="muted" style="width:170px; font-weight:normal"><fmt:formatDate value="${n.createdAt}" pattern="dd MMM yyyy, HH:mm" /></td>
        </tr>
    </c:forEach>
    <c:if test="${empty notifications}"><tr><td class="empty">No notifications.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="footer.jsp" %>
