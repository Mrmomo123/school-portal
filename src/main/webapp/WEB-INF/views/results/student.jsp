<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="My Results" />
<%@ include file="../common/header.jsp" %>
<h1>My Results</h1>
<p class="muted"><c:out value="${me.name}" /> &middot; Class <c:out value="${me.className}" /> &middot; Roll No. <c:out value="${me.rollNumber}" />
   &middot; <span class="badge">Read-only</span></p>

<c:choose>
<c:when test="${empty bySubject}">
    <div class="card empty">No results have been published yet.</div>
</c:when>
<c:otherwise>
<div class="tiles">
    <div class="tile"><div class="num"><fmt:formatNumber value="${overallPercent}" maxFractionDigits="1" />%</div><div class="label">Overall (all published tests)</div></div>
    <div class="tile"><div class="num"><c:out value="${overallGrade}" /></div><div class="label">Overall grade</div></div>
    <c:forEach var="sp" items="${subjectPercent}">
        <div class="tile"><div class="title"><c:out value="${sp.key}" /></div>
            <div class="num" style="font-size:22px"><fmt:formatNumber value="${sp.value}" maxFractionDigits="1" />% <span class="badge">${subjectGrade[sp.key]}</span></div>
            <div class="bar"><span style="width:${sp.value}%"></span></div></div>
    </c:forEach>
</div>

<c:forEach var="entry" items="${bySubject}">
    <h2><c:out value="${entry.key}" /></h2>
    <div class="card" style="padding:0">
    <table>
        <thead><tr><th>Assessment</th><th>Date</th><th>Marks</th><th>%</th><th>Grade</th><th>Class average</th><th>Highest</th><th>Teacher's remark</th></tr></thead>
        <tbody>
        <c:forEach var="r" items="${entry.value}">
            <tr>
                <td><c:out value="${r.assessmentTitle}" /><div class="muted" style="font-size:12px"><c:out value="${r.typeLabel}" /></div></td>
                <td class="muted"><fmt:formatDate value="${r.examDate}" pattern="dd MMM yyyy" /></td>
                <td><c:choose><c:when test="${r.absent}"><span class="badge red">Absent</span></c:when>
                        <c:otherwise><strong><c:out value="${r.marksLabel}" /></strong> / <c:out value="${r.maxMarksLabel}" /></c:otherwise></c:choose></td>
                <td><c:if test="${not r.absent}"><fmt:formatNumber value="${r.percentage}" maxFractionDigits="1" />%</c:if></td>
                <td><c:if test="${not r.absent}"><span class="badge ${r.passed ? 'green' : 'red'}"><c:out value="${r.grade}" /></span></c:if></td>
                <td class="muted"><c:out value="${r.classAverage}" /></td>
                <td class="muted"><c:out value="${r.classHighest.stripTrailingZeros().toPlainString()}" /></td>
                <td><c:out value="${r.remarks}" /></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
    </div>
</c:forEach>
</c:otherwise>
</c:choose>
<p class="hint">Grades: A1 91-100% &middot; A2 81-90 &middot; B1 71-80 &middot; B2 61-70 &middot; C1 51-60 &middot; C2 41-50 &middot; D 33-40 &middot; E below 33 (needs improvement).
   If you think a mark is wrong, speak to your subject teacher.</p>
<%@ include file="../common/footer.jsp" %>
