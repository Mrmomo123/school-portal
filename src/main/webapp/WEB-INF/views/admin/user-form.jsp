<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="isNew" value="${editUser.userId == 0}" />
<c:set var="pageTitle" value="${isNew ? 'Add User' : 'Edit User'}" />
<%@ include file="../common/header.jsp" %>
<h1>${isNew ? 'Add' : 'Edit'} <c:out value="${isStudent ? 'Student' : editUser.roleLabel}" /></h1>

<div class="card">
<form method="post" action="${ctx}/admin/users/save">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <c:if test="${!isNew}"><input type="hidden" name="id" value="${editUser.userId}"></c:if>
    <input type="hidden" name="role" value="${editUser.role}">

    <div class="grid2">
        <div class="row"><label>Full Name *</label><input type="text" name="name" value="<c:out value='${editUser.name}'/>" required maxlength="100"></div>
        <div class="row"><label>Email (used as username) *</label><input type="email" name="email" value="<c:out value='${editUser.email}'/>" required maxlength="150"></div>
        <div class="row"><label>Phone</label><input type="tel" name="phone" value="<c:out value='${editUser.phone}'/>" maxlength="15"></div>
        <c:if test="${isNew}">
            <div class="row"><label>Initial Password *</label><input type="password" name="password" required minlength="8">
                <div class="hint">At least 8 characters, including a letter and a digit.</div></div>
        </c:if>
    </div>

    <c:if test="${isStudent}">
        <h2>Student Details</h2>
        <div class="grid2">
            <div class="row"><label>Class *</label>
                <select name="classId" required>
                    <option value="">-- Select class --</option>
                    <c:forEach var="cl" items="${classes}">
                        <option value="${cl.classId}" ${cl.classId == editUser.classId ? 'selected' : ''}><c:out value="${cl.displayName}" /></option>
                    </c:forEach>
                </select></div>
            <div class="row"><label>Roll Number *</label><input type="text" name="rollNumber" value="<c:out value='${editUser.rollNumber}'/>" required maxlength="20"></div>
            <div class="row"><label>Parent / Guardian Name</label><input type="text" name="parentName" value="<c:out value='${editUser.parentName}'/>" maxlength="100"></div>
            <div class="row"><label>Parent Phone (for remark notifications)</label><input type="tel" name="parentPhone" value="<c:out value='${editUser.parentPhone}'/>" maxlength="15"></div>
        </div>
        <div class="row">
            <label><input type="checkbox" name="isCr" ${editUser.cr ? 'checked' : ''}> Class Representative (CR)</label>
            <div class="hint">A CR can upload class notes on behalf of the class; notes become visible only after teacher approval.</div>
        </div>
    </c:if>

    <c:if test="${isTeacher}">
        <h2>Teacher Details</h2>
        <div class="row"><label>Department</label>
            <select name="deptId">
                <option value="">-- None --</option>
                <c:forEach var="d" items="${departments}">
                    <option value="${d.deptId}" ${d.deptId == editUser.deptId ? 'selected' : ''}><c:out value="${d.deptName}" /></option>
                </c:forEach>
            </select></div>
    </c:if>

    <div class="actions">
        <button class="btn" type="submit">${isNew ? 'Create Account' : 'Save Changes'}</button>
        <a class="btn secondary" href="${ctx}/admin/users?role=${editUser.role}">Cancel</a>
    </div>
</form>
</div>

<c:if test="${!isNew}">
<div class="card">
    <h2>Reset Password</h2>
    <form method="post" action="${ctx}/admin/users/reset-password" class="actions">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <input type="hidden" name="id" value="${editUser.userId}">
        <input type="password" name="newPassword" placeholder="New password" required minlength="8" style="max-width:260px">
        <button class="btn danger" type="submit">Reset Password</button>
    </form>
</div>
</c:if>
<%@ include file="../common/footer.jsp" %>
