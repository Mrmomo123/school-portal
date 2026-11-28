<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="a" value="${assessment}" />
<c:set var="pageTitle" value="Marks - ${a.title}" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/results/manage">&larr; All assessments</a></p>
<div class="toolbar">
    <h1 style="margin:0"><c:out value="${a.title}" /> &middot; <c:out value="${a.subjectName}" /> &middot; <c:out value="${a.className}" /></h1>
    <span class="badge ${a.published ? 'green' : 'orange'}" style="font-size:14px">${a.published ? 'Published' : 'Draft &mdash; not visible to students'}</span>
</div>
<p class="muted"><c:out value="${a.typeLabel}" /> &middot; <fmt:formatDate value="${a.examDate}" pattern="dd MMM yyyy" /> &middot; Maximum marks <strong><c:out value="${a.maxMarksLabel}" /></strong>
   &middot; <a href="${ctx}/results/form?id=${a.assessmentId}">Edit details</a></p>

<div class="tiles">
    <div class="tile"><div class="num">${a.enteredCount}/${a.studentCount}</div><div class="label">Marks entered</div></div>
    <div class="tile"><div class="num"><c:out value="${empty a.average ? '–' : a.average}" /></div><div class="label">Class average</div></div>
    <div class="tile"><div class="num"><c:out value="${empty a.highest ? '–' : a.highest.stripTrailingZeros().toPlainString()}" /></div><div class="label">Highest</div></div>
    <div class="tile"><div class="num">${a.passCount}</div><div class="label">Passed (33% or more) &middot; ${a.absentCount} absent</div></div>
</div>

<c:if test="${not empty errors}">
    <div class="alert error"><strong>Nothing was saved. Please correct:</strong>
        <ul style="margin:6px 0 0 18px; padding:0"><c:forEach var="e" items="${errors}"><li><c:out value="${e}" /></li></c:forEach></ul></div>
</c:if>

<form method="post" action="${ctx}/results/marks/save">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${a.assessmentId}">
    <div class="card" style="padding:0">
    <table>
        <thead><tr><th style="width:70px">Roll</th><th>Student</th><th style="width:130px">Marks (/ <c:out value="${a.maxMarksLabel}" />)</th><th style="width:80px">Absent</th><th style="width:70px">Grade</th><th>Remark</th></tr></thead>
        <tbody>
        <c:forEach var="r" items="${sheet}">
            <tr>
                <td><c:out value="${r.rollNumber}" /></td>
                <td><c:out value="${r.studentName}" /></td>
                <td><input type="text" inputmode="decimal" name="marks_${r.studentId}" value="<c:out value='${r.marksLabel}'/>" style="max-width:100px" aria-label="Marks for roll ${r.rollNumber}"></td>
                <td><input type="checkbox" name="absent_${r.studentId}" ${r.absent ? 'checked' : ''} aria-label="Absent"></td>
                <td><c:if test="${not empty r.grade}"><span class="badge ${r.passed ? 'green' : 'red'}"><c:out value="${r.grade}" /></span></c:if></td>
                <td><input type="text" name="remarks_${r.studentId}" maxlength="200" value="<c:out value='${r.remarks}'/>" placeholder="optional"></td>
            </tr>
        </c:forEach>
        <c:if test="${empty sheet}"><tr><td colspan="6" class="empty">No active students in this class.</td></tr></c:if>
        </tbody>
    </table>
    </div>
    <p class="hint">Leave marks empty for students not yet marked. Up to one decimal place (e.g. 17.5). Grades are calculated automatically.</p>
    <button class="btn" type="submit">Save Marks</button>
</form>

<div class="grid2" style="margin-top:20px">
<div class="card">
    <h2>Upload marks from a CSV file</h2>
    <form method="post" action="${ctx}/results/marks/upload" enctype="multipart/form-data">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${a.assessmentId}">
        <div class="row"><input type="file" name="csv" accept=".csv,.txt" required></div>
        <p class="hint">One line per student: <code>roll_number,marks,remark</code> (remark optional). Use <code>AB</code> for absent.
            Example:<br><code>roll,marks,remark<br>1,23,Excellent<br>2,AB<br>3,17.5</code></p>
        <button class="btn secondary" type="submit">Upload CSV</button>
    </form>
</div>
<div class="card">
    <h2>Publish</h2>
    <p class="muted">${a.published ? 'Students can see these results. Hiding them returns the assessment to draft.' : 'Students cannot see these marks until you publish. The class is notified when you publish.'}</p>
    <form method="post" action="${ctx}/results/publish" class="actions">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${a.assessmentId}">
        <input type="hidden" name="action" value="${a.published ? 'unpublish' : 'publish'}">
        <button class="btn ${a.published ? 'secondary' : 'success'}" type="submit">${a.published ? 'Hide from students' : 'Publish to students'}</button>
    </form>
    <form method="post" action="${ctx}/results/assessment/delete" style="margin-top:14px" onsubmit="return confirm('Delete this assessment and all its marks?')">
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}"><input type="hidden" name="id" value="${a.assessmentId}">
        <button class="btn small danger" type="submit">Delete assessment</button>
    </form>
</div>
</div>
<%@ include file="../common/footer.jsp" %>
