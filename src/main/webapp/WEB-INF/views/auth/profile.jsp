<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My Profile" />
<%@ include file="../common/header.jsp" %>
<h1>My Profile</h1>
<div class="card">
    <table>
        <tr><th style="width:180px">Name</th><td><c:out value="${me.name}" /></td></tr>
        <tr><th>Email / Username</th><td><c:out value="${me.email}" /></td></tr>
        <tr><th>Phone</th><td><c:out value="${empty me.phone ? '-' : me.phone}" /></td></tr>
        <tr><th>Role</th><td><c:out value="${me.roleLabel}" /></td></tr>
        <c:if test="${me.role == 'STUDENT'}">
            <tr><th>Class</th><td><c:out value="${me.className}" /></td></tr>
            <tr><th>Roll Number</th><td><c:out value="${me.rollNumber}" /></td></tr>
            <tr><th>Parent / Guardian</th><td><c:out value="${me.parentName}" /> <span class="muted"><c:out value="${me.parentPhone}" /></span></td></tr>
        </c:if>
        <c:if test="${me.role == 'TEACHER'}">
            <tr><th>Department</th><td><c:out value="${empty me.deptName ? '-' : me.deptName}" /></td></tr>
        </c:if>
    </table>
</div>
<div class="card">
    <h2>Change Password</h2>
    <form method="post" action="${ctx}/profile">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="row"><label>Current Password</label><input type="password" name="currentPassword" required></div>
        <div class="row"><label>New Password</label><input type="password" name="newPassword" required minlength="8">
            <div class="hint">At least 8 characters, including a letter and a digit.</div></div>
        <div class="row"><label>Confirm New Password</label><input type="password" name="confirmPassword" required minlength="8"></div>
        <button class="btn" type="submit">Change Password</button>
    </form>
</div>
<%@ include file="../common/footer.jsp" %>
