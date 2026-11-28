package com.scs.controller;

import com.scs.dao.UserDAO;
import com.scs.model.User;
import com.scs.util.PasswordUtil;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * MODULE 1 - User Authentication.
 * Input: username (email) + password.  Validates against DB, identifies role,
 * creates a secure session and redirects to the role's dashboard.
 */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final int MAX_ATTEMPTS = 5;

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        if (u != null) { redirect(req, res, u.getRole().home()); return; }
        render(req, res, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String email = Validator.trim(req.getParameter("email"));
        String password = req.getParameter("password");
        HttpSession session = req.getSession();

        Integer attempts = (Integer) session.getAttribute("loginAttempts");
        if (attempts != null && attempts >= MAX_ATTEMPTS) {
            fail(req, res, email, "Too many failed attempts. Please close the browser and try again later.");
            return;
        }

        if (Validator.isBlank(email) || Validator.isBlank(password)) {
            fail(req, res, email, "Please enter both username and password.");
            return;
        }

        try {
            User user = userDAO.findByEmail(email.toLowerCase());
            if (user == null || !PasswordUtil.verify(password, user.getPasswordHash())) {
                session.setAttribute("loginAttempts", attempts == null ? 1 : attempts + 1);
                fail(req, res, email, "Invalid username or password.");
                return;
            }
            if (!user.isActive()) {
                fail(req, res, email, "Your account has been deactivated. Please contact the school administrator.");
                return;
            }

            // Prevent session fixation: discard the pre-login session and start a new one.
            session.invalidate();
            HttpSession fresh = req.getSession(true);
            fresh.setAttribute("user", user);
            userDAO.touchLastLogin(user.getUserId());

            redirect(req, res, user.getRole().home());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void fail(HttpServletRequest req, HttpServletResponse res, String email, String msg)
            throws ServletException, IOException {
        req.setAttribute("error", msg);
        req.setAttribute("email", email);
        render(req, res, "auth/login");
    }
}
