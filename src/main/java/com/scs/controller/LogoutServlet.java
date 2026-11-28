package com.scs.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

/** MODULE 1 - ends the user's session (UML: User.logout()). */
@WebServlet("/logout")
public class LogoutServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession s = req.getSession(false);
        if (s != null) s.invalidate();
        req.getSession(true).setAttribute("flashMsg", "You have been logged out.");
        req.getSession().setAttribute("flashType", "info");
        redirect(req, res, "/login");
    }
}
