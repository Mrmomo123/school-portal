package com.scs.controller;

import com.scs.dao.NotificationDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/** In-app notifications for any logged-in user.  GET /notifications   POST /notifications/read-all */
@WebServlet({"/notifications", "/notifications/read-all"})
public class NotificationServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final NotificationDAO notificationDAO = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            req.setAttribute("notifications", notificationDAO.findRecent(currentUser(req).getUserId(), 50));
            render(req, res, "common/notifications");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            notificationDAO.markAllRead(currentUser(req).getUserId());
            redirect(req, res, "/notifications");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
