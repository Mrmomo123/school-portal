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

/** Any logged-in user: view own profile and change own password. */
@WebServlet("/profile")
public class ProfileServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        render(req, res, "auth/profile");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User sessionUser = currentUser(req);
        String current = req.getParameter("currentPassword");
        String next = req.getParameter("newPassword");
        String confirm = req.getParameter("confirmPassword");
        try {
            User fresh = userDAO.findById(sessionUser.getUserId());
            if (!PasswordUtil.verify(current, fresh.getPasswordHash())) {
                req.setAttribute("error", "Current password is incorrect.");
            } else if (!Validator.isStrongPassword(next)) {
                req.setAttribute("error", "New password must be at least 8 characters and contain a letter and a digit.");
            } else if (!next.equals(confirm)) {
                req.setAttribute("error", "New password and confirmation do not match.");
            } else {
                userDAO.updatePassword(fresh.getUserId(), PasswordUtil.hash(next));
                flash(req, "success", "Password changed successfully.");
                redirect(req, res, "/profile");
                return;
            }
            render(req, res, "auth/profile");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
