<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Write Remark" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/remarks">&larr; Remarks</a></p>
<h1>Write a Remark</h1>
<form method="get" action="${ctx}/remarks/new" class="actions" style="margin-bottom:14px">
    <select name="classId" onchange="this.form.submit()" style="max-width:180px" required>
        <option value="">-- Choose class --</option>
        <c:forEach var="cl" items="${classes}"><option value="${cl.classId}" ${selectedClass.classId == cl.classId ? 'selected' : ''}>Class <c:out value="${cl.displayName}" /></option></c:forEach>
    </select>
    <noscript><button class="btn small" type="submit">Show students</button></noscript>
</form>

<c:if test="${not empty selectedClass}">
<form method="post" action="${ctx}/remarks/save">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <input type="hidden" name="classId" value="${selectedClass.classId}">
    <div class="grid2">
    <div class="card">
        <h2>Students of <c:out value="${selectedClass.displayName}" /></h2>
        <label style="font-weight:normal"><input type="checkbox" onclick="document.querySelectorAll('.stu').forEach(function(c){c.checked=this.checked}.bind(this))"> Select all</label>
        <hr style="border:0;border-top:1px solid var(--border)">
        <c:forEach var="s" items="${students}">
            <label style="font-weight:normal; display:flex; justify-content:space-between; gap:8px">
                <span><input type="checkbox" class="stu" name="studentId" value="${s.userId}"> <c:out value="${s.rollNumber}" />. <c:out value="${s.name}" /></span>
                <c:if test="${empty s.parentPhone}"><span class="badge red" title="Parent cannot be notified">no parent phone</span></c:if>
            </label>
        </c:forEach>
        <c:if test="${empty students}"><p class="muted">No active students.</p></c:if>
        <p class="hint">Select several students to give the same remark (e.g. homework not submitted).</p>
    </div>
    <div class="card">
        <div class="row"><label>Type *</label>
            <select name="type" required>
                <c:forEach var="t" items="${types}"><option value="${t.key}"><c:out value="${t.value}" /></option></c:forEach>
            </select></div>
        <div class="row"><label>Subject (optional)</label>
            <select name="subjectId">
                <option value="">-- General --</option>
                <c:forEach var="a" items="${subjects}"><option value="${a.subjectId}"><c:out value="${a.subjectName}" /></option></c:forEach>
            </select></div>
        <div class="row"><label>Remark *</label>
            <textarea name="content" required maxlength="500" placeholder="e.g. Homework on Chapter 4 not submitted. Please ensure it is completed by Monday."></textarea>
            <div class="hint">Max 500 characters. Visible to the student in their diary.</div></div>
        <div class="row"><label><input type="checkbox" name="notifyParent" checked> Notify parent by SMS</label>
            <div class="hint">Sent to the parent's phone number on record. Parents do not need to log in.</div></div>
        <button class="btn" type="submit">Save Remark</button>
    </div>
    </div>
</form>
</c:if>
<%@ include file="../common/footer.jsp" %>
