package com.scs.controller;

import com.scs.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;

/** Common helpers shared by all controllers. */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    protected User currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (User) s.getAttribute("user");
    }

    /** Forward to /WEB-INF/views/{view}.jsp  (views are not directly reachable from the browser). */
    protected void render(HttpServletRequest req, HttpServletResponse res, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, res);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse res, String path) throws IOException {
        res.sendRedirect(req.getContextPath() + path);
    }

    /** One-time message shown on the next page (Post/Redirect/Get pattern). */
    protected void flash(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute("flashType", type);     // success | error | info
        req.getSession().setAttribute("flashMsg", message);
    }

    protected Integer intParam(HttpServletRequest req, String name) {
        return com.scs.util.Validator.toInt(req.getParameter(name));
    }

    protected ServletException dbError(Exception e) {
        log("Database error", e);
        return new ServletException("A database error occurred. Please try again later.", e);
    }
}
