<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="isNew" value="${assessment.assessmentId == 0}" />
<c:set var="pageTitle" value="${isNew ? 'New Assessment' : 'Edit Assessment'}" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/results/manage">&larr; All assessments</a></p>
<h1>${isNew ? 'New Assessment' : 'Edit Assessment'}</h1>
<div class="card">
<c:choose>
<c:when test="${isNew and empty assignments}"><div class="alert info">You have no class/subject assignments. Ask the administrator to assign your subjects.</div></c:when>
<c:otherwise>
<form method="post" action="${ctx}/results/assessment/save">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <c:if test="${!isNew}"><input type="hidden" name="id" value="${assessment.assessmentId}"></c:if>
    <div class="grid2">
        <div class="row"><label>Class &amp; Subject *</label>
            <c:choose>
                <c:when test="${isNew}">
                    <select name="assignment" required>
                        <option value="">-- Select --</option>
                        <c:forEach var="a" items="${assignments}">
                            <option value="${a.classId}:${a.subjectId}" ${assessment.classId == a.classId && assessment.subjectId == a.subjectId ? 'selected' : ''}><c:out value="${a.label}" /><c:if test="${me.role == 'ADMIN'}"> (<c:out value="${a.teacherName}" />)</c:if></option>
                        </c:forEach>
                    </select>
                </c:when>
                <c:otherwise><input type="text" disabled value="<c:out value='${assessment.className} · ${assessment.subjectName}'/>"></c:otherwise>
            </c:choose></div>
        <div class="row"><label>Type *</label>
            <select name="examType" required>
                <c:forEach var="t" items="${types}"><option value="${t.key}" ${assessment.examType == t.key ? 'selected' : ''}><c:out value="${t.value}" /></option></c:forEach>
            </select></div>
        <div class="row"><label>Title *</label><input type="text" name="title" maxlength="100" required value="<c:out value='${assessment.title}'/>" placeholder="e.g. Unit Test 2"></div>
        <div class="row"><label>Date *</label>
            <input type="date" name="examDate" required value="<c:choose><c:when test='${not empty formDate}'><c:out value='${formDate}'/></c:when><c:otherwise><fmt:formatDate value='${assessment.examDate}' pattern='yyyy-MM-dd'/></c:otherwise></c:choose>"></div>
        <div class="row"><label>Maximum marks *</label>
            <input type="text" name="maxMarks" required inputmode="decimal" value="<c:out value='${not empty formMax ? formMax : assessment.maxMarksLabel}'/>" placeholder="e.g. 25"
                   ${assessment.enteredCount > 0 ? 'readonly' : ''}>
            <c:if test="${assessment.enteredCount > 0}"><div class="hint">Cannot be changed after marks are entered.</div></c:if></div>
    </div>
    <button class="btn" type="submit">${isNew ? 'Create & Enter Marks' : 'Save'}</button>
</form>
</c:otherwise>
</c:choose>
</div>
<%@ include file="../common/footer.jsp" %>
