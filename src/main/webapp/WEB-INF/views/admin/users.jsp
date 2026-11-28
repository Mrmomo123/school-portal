<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Manage Users" />
<%@ include file="../common/header.jsp" %>
<h1>Manage Users</h1>
<div class="toolbar">
    <div class="filters">
        <a class="btn small ${roleFilter == '' ? '' : 'secondary'}" href="${ctx}/admin/users">All</a>
        <a class="btn small ${roleFilter == 'STUDENT' ? '' : 'secondary'}" href="${ctx}/admin/users?role=STUDENT">Students</a>
        <a class="btn small ${roleFilter == 'TEACHER' ? '' : 'secondary'}" href="${ctx}/admin/users?role=TEACHER">Teachers</a>
        <a class="btn small ${roleFilter == 'ADMIN' ? '' : 'secondary'}" href="${ctx}/admin/users?role=ADMIN">Administrators</a>
    </div>
    <div class="actions">
        <a class="btn" href="${ctx}/admin/users/form?role=STUDENT">+ Student</a>
        <a class="btn" href="${ctx}/admin/users/form?role=TEACHER">+ Teacher</a>
        <a class="btn" href="${ctx}/admin/users/form?role=ADMIN">+ Admin</a>
    </div>
</div>
<div class="card" style="padding:0">
<table>
    <thead><tr><th>Name</th><th>Email (Username)</th><th>Role</th><th>Class / Dept.</th><th>Status</th><th>Last Login</th><th></th></tr></thead>
    <tbody>
    <c:forEach var="u" items="${users}">
        <tr>
            <td><c:out value="${u.name}" /></td>
            <td><c:out value="${u.email}" /></td>
            <td><span class="badge ${u.roleLabel == 'Class Representative' ? 'orange' : ''}"><c:out value="${u.roleLabel}" /></span></td>
            <td>
                <c:if test="${u.role == 'STUDENT'}"><c:out value="${u.className}" /> &middot; Roll <c:out value="${u.rollNumber}" /></c:if>
                <c:if test="${u.role == 'TEACHER'}"><c:out value="${u.deptName}" /></c:if>
            </td>
            <td><span class="badge ${u.active ? 'green' : 'red'}">${u.active ? 'Active' : 'Inactive'}</span></td>
            <td class="muted"><c:choose><c:when test="${empty u.lastLogin}">Never</c:when><c:otherwise><fmt:formatDate value="${u.lastLogin}" pattern="dd MMM yyyy, HH:mm" /></c:otherwise></c:choose></td>
            <td><div class="actions" style="flex-wrap:nowrap">
                <a class="btn small secondary" href="${ctx}/admin/users/form?id=${u.userId}">Edit</a>
                <c:if test="${u.userId != me.userId}">
                <form class="inline" method="post" action="${ctx}/admin/users/toggle">
                    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="id" value="${u.userId}">
                    <button class="btn small ${u.active ? 'danger' : 'success'}" type="submit">${u.active ? 'Deactivate' : 'Activate'}</button>
                </form>
                </c:if>
            </div></td>
        </tr>
    </c:forEach>
    <c:if test="${empty users}"><tr><td colspan="7" class="empty">No users found.</td></tr></c:if>
    </tbody>
</table>
</div>
<%@ include file="../common/footer.jsp" %>
