package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.MasterDAO;
import com.scs.dao.UserDAO;
import com.scs.model.Role;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/** Administrator: assign subject teachers to classes (who teaches what, where). */
@WebServlet({"/admin/assignments", "/admin/assignments/save", "/admin/assignments/delete"})
public class AdminAssignmentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final MasterDAO masterDAO = new MasterDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            req.setAttribute("assignments", assignmentDAO.findAll());
            req.setAttribute("teachers", userDAO.findAll(Role.TEACHER));
            req.setAttribute("classes", masterDAO.findClasses());
            req.setAttribute("subjects", masterDAO.findSubjects());
            render(req, res, "admin/assignments");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            if (req.getServletPath().endsWith("/delete")) {
                Integer id = intParam(req, "id");
                if (id != null) assignmentDAO.delete(id);
                flash(req, "success", "Assignment removed.");
            } else {
                Integer t = intParam(req, "teacherId"), c = intParam(req, "classId"), s = intParam(req, "subjectId");
                if (t == null || c == null || s == null) {
                    flash(req, "error", "Please choose a teacher, class and subject.");
                } else {
                    assignmentDAO.create(t, c, s);
                    flash(req, "success", "Subject teacher assigned (replaces any previous teacher for that class and subject).");
                }
            }
            redirect(req, res, "/admin/assignments");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
