<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="me" value="${sessionScope.user}" />
<c:set var="path" value="${requestScope['jakarta.servlet.forward.servlet_path']}" />
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#6d28d9">
    <title><c:out value="${pageTitle}" /> | School Portal</title>
    <link rel="preload" href="${ctx}/assets/fonts/nunito-latin-700-normal.woff2" as="font" type="font/woff2" crossorigin>
    <link rel="stylesheet" href="${ctx}/assets/css/style.css">
    <link rel="icon" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'%3E%3Crect width='24' height='24' rx='6' fill='%236d28d9'/%3E%3Cpath d='M12 6 4 10l8 4 8-4-8-4Zm-5 6v3c2 2 8 2 10 0v-3' fill='none' stroke='white' stroke-width='1.8' stroke-linejoin='round'/%3E%3C/svg%3E">
</head>
<body>
<%@ include file="icons.jspf" %>
<header class="topbar">
    <a class="brand" href="${ctx}/">
        <span class="logo"><svg class="ic"><use href="#i-graduation-cap"/></svg></span>
        <span>School Portal<small>Learn &middot; Connect &middot; Grow</small></span>
    </a>
    <div class="user">
        <a class="bell" href="${ctx}/notifications" title="Notifications" aria-label="Notifications">
            <svg class="ic"><use href="#i-bell"/></svg>
            <c:if test="${unreadCount > 0}"><span class="badge orange">${unreadCount}</span></c:if>
        </a>
        <a href="${ctx}/profile" class="avatar" title="My profile"><c:out value="${me.initials}" /></a>
        <span class="who"><strong><c:out value="${me.name}" /></strong><span class="role"><c:out value="${me.roleLabel}" /></span></span>
        <form class="inline" method="post" action="${ctx}/logout">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <button class="icon-btn" type="submit" title="Logout" aria-label="Logout"><svg class="ic"><use href="#i-log-out"/></svg></button>
        </form>
    </div>
</header>
<div class="layout">
    <nav class="sidebar">
        <c:choose>
            <c:when test="${me.role == 'ADMIN'}">
                <a href="${ctx}/admin/dashboard" class="${path == '/admin/dashboard' ? 'active' : ''}"><svg class="ic"><use href="#i-layout-dashboard"/></svg>Dashboard</a>
                <div class="section">Users</div>
                <a href="${ctx}/admin/users" class="n-users ${path == '/admin/users' ? 'active' : ''}"><svg class="ic"><use href="#i-users"/></svg>Manage Users</a>
                <a href="${ctx}/admin/assignments" class="n-users ${path == '/admin/assignments' ? 'active' : ''}"><svg class="ic"><use href="#i-clipboard-list"/></svg>Teaching Assignments</a>
                <div class="section">Academics</div>
                <a href="${ctx}/admin/notes" class="n-notes ${path == '/admin/notes' ? 'active' : ''}"><svg class="ic"><use href="#i-book-open"/></svg>Academic Notes</a>
                <a href="${ctx}/doubts" class="n-doubt ${path == '/doubts' ? 'active' : ''}"><svg class="ic"><use href="#i-messages-square"/></svg>Doubt Discussion</a>
                <a href="${ctx}/results/manage" class="n-result ${path == '/results/manage' ? 'active' : ''}"><svg class="ic"><use href="#i-trophy"/></svg>Results</a>
                <a href="${ctx}/remarks" class="n-diary ${path == '/remarks' ? 'active' : ''}"><svg class="ic"><use href="#i-notebook-pen"/></svg>Remarks</a>
                <a href="${ctx}/remarks/sms" class="n-diary ${path == '/remarks/sms' ? 'active' : ''}"><svg class="ic"><use href="#i-smartphone"/></svg>Parent SMS Log</a>
                <div class="section">Communication</div>
                <a href="${ctx}/timetable" class="n-time ${path == '/timetable' ? 'active' : ''}"><svg class="ic"><use href="#i-calendar-days"/></svg>Timetable</a>
                <a href="${ctx}/timetable/manage" class="n-time ${path == '/timetable/manage' ? 'active' : ''}"><svg class="ic"><use href="#i-pencil-line"/></svg>Edit Timetable</a>
                <a href="${ctx}/notices" class="n-notice ${path == '/notices' ? 'active' : ''}"><svg class="ic"><use href="#i-megaphone"/></svg>Notices</a>
                <a href="${ctx}/grievances" class="n-griev ${path == '/grievances' ? 'active' : ''}"><svg class="ic"><use href="#i-shield-alert"/></svg>Grievances</a>
            </c:when>
            <c:when test="${me.role == 'TEACHER'}">
                <a href="${ctx}/teacher/dashboard" class="${path == '/teacher/dashboard' ? 'active' : ''}"><svg class="ic"><use href="#i-layout-dashboard"/></svg>Dashboard</a>
                <div class="section">Academics</div>
                <a href="${ctx}/teacher/notes" class="n-notes ${path == '/teacher/notes' ? 'active' : ''}"><svg class="ic"><use href="#i-book-open"/></svg>Notes</a>
                <a href="${ctx}/teacher/notes/pending" class="n-notes ${path == '/teacher/notes/pending' ? 'active' : ''}"><svg class="ic"><use href="#i-list-checks"/></svg>Pending Approvals</a>
                <a href="${ctx}/doubts" class="n-doubt ${path == '/doubts' ? 'active' : ''}"><svg class="ic"><use href="#i-messages-square"/></svg>Student Doubts</a>
                <a href="${ctx}/results/manage" class="n-result ${path == '/results/manage' ? 'active' : ''}"><svg class="ic"><use href="#i-trophy"/></svg>Results</a>
                <a href="${ctx}/remarks" class="n-diary ${path == '/remarks' ? 'active' : ''}"><svg class="ic"><use href="#i-notebook-pen"/></svg>Remarks</a>
                <div class="section">Communication</div>
                <a href="${ctx}/timetable/my" class="n-time ${path == '/timetable/my' ? 'active' : ''}"><svg class="ic"><use href="#i-clock"/></svg>My Schedule</a>
                <a href="${ctx}/timetable" class="n-time ${path == '/timetable' ? 'active' : ''}"><svg class="ic"><use href="#i-calendar-days"/></svg>Class Timetables</a>
                <a href="${ctx}/timetable/manage" class="n-time ${path == '/timetable/manage' ? 'active' : ''}"><svg class="ic"><use href="#i-pencil-line"/></svg>Edit Timetable</a>
                <a href="${ctx}/notices" class="n-notice ${path == '/notices' ? 'active' : ''}"><svg class="ic"><use href="#i-megaphone"/></svg>Notices</a>
            </c:when>
            <c:otherwise>
                <a href="${ctx}/student/dashboard" class="${path == '/student/dashboard' ? 'active' : ''}"><svg class="ic"><use href="#i-layout-dashboard"/></svg>Dashboard</a>
                <div class="section">Learn</div>
                <a href="${ctx}/student/notes" class="n-notes ${path == '/student/notes' ? 'active' : ''}"><svg class="ic"><use href="#i-book-open"/></svg>Class Notes</a>
                <a href="${ctx}/doubts" class="n-doubt ${path == '/doubts' ? 'active' : ''}"><svg class="ic"><use href="#i-messages-square"/></svg>Doubt Discussion</a>
                <a href="${ctx}/results" class="n-result ${path == '/results' ? 'active' : ''}"><svg class="ic"><use href="#i-trophy"/></svg>My Results</a>
                <a href="${ctx}/remarks" class="n-diary ${path == '/remarks' ? 'active' : ''}"><svg class="ic"><use href="#i-notebook-pen"/></svg>My Diary</a>
                <div class="section">School life</div>
                <a href="${ctx}/timetable" class="n-time ${path == '/timetable' ? 'active' : ''}"><svg class="ic"><use href="#i-calendar-days"/></svg>Timetable</a>
                <a href="${ctx}/notices" class="n-notice ${path == '/notices' ? 'active' : ''}"><svg class="ic"><use href="#i-megaphone"/></svg>Notices</a>
                <a href="${ctx}/grievances" class="n-griev ${path == '/grievances' ? 'active' : ''}"><svg class="ic"><use href="#i-shield-alert"/></svg>Grievances</a>
                <c:if test="${me.cr}">
                    <div class="section">Class Representative</div>
                    <a href="${ctx}/cr/notes" class="n-notes ${path == '/cr/notes' ? 'active' : ''}"><svg class="ic"><use href="#i-cloud-upload"/></svg>My Note Uploads</a>
                </c:if>
            </c:otherwise>
        </c:choose>
        <div class="section">Account</div>
        <a href="${ctx}/notifications" class="${path == '/notifications' ? 'active' : ''}"><svg class="ic"><use href="#i-bell"/></svg>Notifications<c:if test="${unreadCount > 0}"><span class="count">${unreadCount}</span></c:if></a>
        <a href="${ctx}/profile" class="${path == '/profile' ? 'active' : ''}"><svg class="ic"><use href="#i-user-round"/></svg>My Profile</a>
    </nav>
    <main class="content">
        <c:if test="${not empty sessionScope.flashMsg}">
            <div class="alert ${sessionScope.flashType}"><c:out value="${sessionScope.flashMsg}" /></div>
            <c:remove var="flashMsg" scope="session" />
            <c:remove var="flashType" scope="session" />
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert error"><c:out value="${error}" /></div>
        </c:if>
