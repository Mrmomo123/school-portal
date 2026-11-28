package com.scs.filter;

import com.scs.model.Role;
import com.scs.model.User;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import java.io.IOException;

/**
 * Role-based access control.
 *  - Public:  /login, /assets/*
 *  - Logged-in users only: everything else
 *  - /admin/*   -> ADMIN only
 *  - /teacher/* -> TEACHER only
 *  - /student/* -> STUDENT only (includes Class Representatives)
 *  - /cr/*      -> STUDENT with Class Representative flag only
 */
public class AuthFilter implements Filter {

    private static final com.scs.dao.UserDAO USER_DAO = new com.scs.dao.UserDAO();
    private static final com.scs.dao.NotificationDAO NOTIFICATION_DAO = new com.scs.dao.NotificationDAO();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        // Stop browsers caching authenticated pages (back button after logout)
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");

        if (path.equals("/login") || path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        // Reload the user on every request so that deactivation or role/CR
        // changes made by the administrator take effect immediately.
        try {
            User fresh = USER_DAO.findById(user.getUserId());
            if (fresh == null || !fresh.isActive()) {
                session.invalidate();
                res.sendRedirect(req.getContextPath() + "/login");
                return;
            }
            session.setAttribute("user", fresh);
            user = fresh;
            req.setAttribute("unreadCount", NOTIFICATION_DAO.countUnread(user.getUserId()));
        } catch (java.sql.SQLException e) {
            throw new ServletException("Database unavailable", e);
        }

        if (!isAllowed(path, user)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "You do not have permission to access this page.");
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean isAllowed(String path, User user) {
        Role role = user.getRole();
        if (path.startsWith("/admin/"))   return role == Role.ADMIN;
        if (path.startsWith("/teacher/")) return role == Role.TEACHER;
        if (path.startsWith("/student/")) return role == Role.STUDENT;
        if (path.startsWith("/cr/"))      return role == Role.STUDENT && ((com.scs.model.Student) user).isCr();
        return true;
    }
}
