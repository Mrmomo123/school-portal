<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#6d28d9">
    <title>Login | School Portal</title>
    <link rel="stylesheet" href="${ctx}/assets/css/style.css">
</head>
<body>
<%@ include file="../common/icons.jspf" %>
<div class="login-wrap">
    <section class="login-art">
        <span class="logo"><svg class="ic"><use href="#i-graduation-cap"/></svg></span>
        <h2>Your whole school day,<br>in one place.</h2>
        <p>Catch up on notes you missed, see today's timetable changes, ask doubts, check your results
           and never miss a notice again.</p>
        <ul class="feature-list">
            <li><svg class="ic"><use href="#i-book-open"/></svg>Class notes anytime</li>
            <li><svg class="ic"><use href="#i-calendar-days"/></svg>Live timetable</li>
            <li><svg class="ic"><use href="#i-messages-square"/></svg>Ask &amp; answer doubts</li>
            <li><svg class="ic"><use href="#i-trophy"/></svg>Track your results</li>
            <li><svg class="ic"><use href="#i-megaphone"/></svg>Events &amp; competitions</li>
            <li><svg class="ic"><use href="#i-shield-alert"/></svg>Speak up safely</li>
        </ul>
    </section>
    <section class="login-panel">
        <div class="login-box">
            <h1>Welcome back! &#128075;</h1>
            <p class="sub">Sign in to your School Portal account.</p>

            <c:if test="${not empty sessionScope.flashMsg}">
                <div class="alert ${sessionScope.flashType}"><c:out value="${sessionScope.flashMsg}" /></div>
                <c:remove var="flashMsg" scope="session" /><c:remove var="flashType" scope="session" />
            </c:if>
            <c:if test="${not empty error}"><div class="alert error"><c:out value="${error}" /></div></c:if>

            <form method="post" action="${ctx}/login" autocomplete="on">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <div class="row">
                    <label for="email">Email</label>
                    <div class="field"><svg class="ic"><use href="#i-mail"/></svg>
                        <input type="email" id="email" name="email" value="<c:out value='${email}'/>" placeholder="you@school.edu" required autofocus></div>
                </div>
                <div class="row">
                    <label for="password">Password</label>
                    <div class="field"><svg class="ic"><use href="#i-lock"/></svg>
                        <input type="password" id="password" name="password" placeholder="Your password" required></div>
                </div>
                <button class="btn" type="submit">Sign in <svg class="ic"><use href="#i-arrow-right"/></svg></button>
            </form>
            <p class="login-foot">Forgot your password? Ask your class teacher or the school office to reset it.</p>
        </div>
    </section>
</div>
</body>
</html>
