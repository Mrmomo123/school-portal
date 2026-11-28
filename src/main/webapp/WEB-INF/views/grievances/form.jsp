<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Submit a Grievance" />
<%@ include file="../common/header.jsp" %>
<p><a href="${ctx}/grievances">&larr; My grievances</a></p>
<h1>Submit a Grievance</h1>
<div class="card">
<form method="post" action="${ctx}/grievances/save" enctype="multipart/form-data">
    <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
    <div class="grid2">
        <div class="row"><label>Category *</label>
            <select name="category" required>
                <option value="">-- Select --</option>
                <c:forEach var="cat" items="${categories}">
                    <option value="${cat.key}" ${form.category == cat.key ? 'selected' : ''}><c:out value="${cat.value}" /></option>
                </c:forEach>
            </select></div>
        <div class="row"><label>Title *</label><input type="text" name="title" maxlength="200" required value="<c:out value='${form.title}'/>" placeholder="e.g. Broken benches in the science lab"></div>
    </div>
    <div class="row"><label>Describe the problem *</label>
        <textarea name="description" required maxlength="5000" style="min-height:150px" placeholder="What is the problem, where, and since when?"><c:out value="${form.description}" /></textarea></div>
    <div class="row"><label>Photo / document (optional)</label>
        <input type="file" name="file" accept=".pdf,.jpg,.jpeg,.png,.doc,.docx,.txt">
        <div class="hint">Max 10 MB.</div></div>
    <div class="row" style="background:#f7f9fb; border:1px solid var(--border); border-radius:6px; padding:12px">
        <label><input type="checkbox" name="anonymous" ${form.anonymous ? 'checked' : ''}> Submit anonymously</label>
        <div class="hint">Your name and class will not be shown to anyone, including the administrator.
            You can still track the grievance and receive status updates here.</div>
    </div>
    <button class="btn" type="submit">Submit Grievance</button>
</form>
</div>
<%@ include file="../common/footer.jsp" %>
