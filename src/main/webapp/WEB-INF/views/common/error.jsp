<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}" />
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Error <c:out value="${code}" /> | School Portal</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<div class="login-wrap single">
    <div class="login-box" style="text-align:center">
        <div style="font-size:54px; line-height:1">
            <c:choose><c:when test="${code == 403}">&#128274;</c:when><c:when test="${code == 404}">&#129300;</c:when><c:otherwise>&#128295;</c:otherwise></c:choose>
        </div>
        <h1 style="text-align:center; margin-top:10px">
            <c:choose>
                <c:when test="${code == 403}">Access denied</c:when>
                <c:when test="${code == 404}">Page not found</c:when>
                <c:otherwise>Something went wrong</c:otherwise>
            </c:choose>
        </h1>
        <p class="muted">
            <c:choose>
                <c:when test="${code == 403 or code == 404}"><c:out value="${requestScope['jakarta.servlet.error.message']}" /></c:when>
                <c:otherwise>An unexpected error occurred. Please try again later.</c:otherwise>
            </c:choose>
        </p>
        <a class="btn" href="${pageContext.request.contextPath}/">Back to my dashboard</a>
    </div>
</div>
</body>
</html>
