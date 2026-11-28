package com.scs.controller;

import com.scs.dao.MasterDAO;
import com.scs.dao.UserDAO;
import com.scs.model.*;
import com.scs.util.PasswordUtil;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * MODULE 1 - Role Management (Administrator: "manage user accounts and roles").
 *
 *  GET  /admin/users                 list (filter ?role=STUDENT|TEACHER|ADMIN)
 *  GET  /admin/users/form            new user form (?role=...)  or edit (?id=...)
 *  POST /admin/users/save            create / update
 *  POST /admin/users/toggle          activate / deactivate
 *  POST /admin/users/reset-password  set a new password
 */
@WebServlet({"/admin/users", "/admin/users/form", "/admin/users/save",
             "/admin/users/toggle", "/admin/users/reset-password"})
public class AdminUserServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO = new UserDAO();
    private final MasterDAO masterDAO = new MasterDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            if (req.getServletPath().endsWith("/form")) {
                Integer id = intParam(req, "id");
                User u;
                if (id != null) {
                    u = userDAO.findById(id);
                    if (u == null) { res.sendError(404); return; }
                } else {
                    u = blankUser(parseRole(req.getParameter("role"), Role.STUDENT));
                }
                showForm(req, res, u, null);
            } else {
                Role role = parseRole(req.getParameter("role"), null);
                req.setAttribute("users", userDAO.findAll(role));
                req.setAttribute("roleFilter", role == null ? "" : role.name());
                render(req, res, "admin/users");
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String path = req.getServletPath();
        try {
            if (path.endsWith("/save"))                { save(req, res); }
            else if (path.endsWith("/toggle"))         { toggle(req, res); }
            else if (path.endsWith("/reset-password")) { resetPassword(req, res); }
            else res.sendError(405);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------ actions

    private void save(HttpServletRequest req, HttpServletResponse res) throws SQLException, ServletException, IOException {
        Integer id = intParam(req, "id");
        User u;
        if (id != null) {
            u = userDAO.findById(id);
            if (u == null) { res.sendError(404); return; }
            // ClassRepresentative / Student share one type for editing
            if (u instanceof Student && !(u.getClass() == Student.class)) u = copyToStudent((Student) u);
        } else {
            u = blankUser(parseRole(req.getParameter("role"), Role.STUDENT));
        }

        u.setName(Validator.trim(req.getParameter("name")));
        u.setEmail(Validator.trim(req.getParameter("email")) == null ? null
                : Validator.trim(req.getParameter("email")).toLowerCase());
        u.setPhone(Validator.trim(req.getParameter("phone")));
        if (id == null) u.setActive(true);

        if (u instanceof Student) {
            Student s = (Student) u;
            s.setRollNumber(Validator.trim(req.getParameter("rollNumber")));
            Integer classId = intParam(req, "classId");
            s.setClassId(classId == null ? 0 : classId);
            s.setCr("on".equals(req.getParameter("isCr")));
            s.setParentName(Validator.trim(req.getParameter("parentName")));
            s.setParentPhone(Validator.trim(req.getParameter("parentPhone")));
        } else if (u instanceof Teacher) {
            ((Teacher) u).setDeptId(intParam(req, "deptId"));
        }

        String password = req.getParameter("password");
        String error = validate(u, id == null, password);
        if (error != null) { showForm(req, res, u, error); return; }

        if (id == null) {
            u.setPasswordHash(PasswordUtil.hash(password));
            userDAO.create(u);
            flash(req, "success", u.getRoleLabel() + " account created for " + u.getName() + ".");
        } else {
            userDAO.update(u);
            flash(req, "success", "Account updated for " + u.getName() + ".");
        }
        redirect(req, res, "/admin/users?role=" + u.getRole().name());
    }

    private void toggle(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        Integer id = intParam(req, "id");
        User u = id == null ? null : userDAO.findById(id);
        if (u == null) { res.sendError(404); return; }
        if (u.getUserId() == currentUser(req).getUserId()) {
            flash(req, "error", "You cannot deactivate your own account.");
        } else {
            userDAO.setActive(u.getUserId(), !u.isActive());
            flash(req, "success", u.getName() + (u.isActive() ? " has been deactivated." : " has been activated."));
        }
        redirect(req, res, "/admin/users?role=" + u.getRole().name());
    }

    private void resetPassword(HttpServletRequest req, HttpServletResponse res) throws SQLException, IOException {
        Integer id = intParam(req, "id");
        User u = id == null ? null : userDAO.findById(id);
        if (u == null) { res.sendError(404); return; }
        String pwd = req.getParameter("newPassword");
        if (!Validator.isStrongPassword(pwd)) {
            flash(req, "error", "Password must be at least 8 characters and contain a letter and a digit.");
        } else {
            userDAO.updatePassword(u.getUserId(), PasswordUtil.hash(pwd));
            flash(req, "success", "Password reset for " + u.getName() + ".");
        }
        redirect(req, res, "/admin/users/form?id=" + u.getUserId());
    }

    // ------------------------------------------------------------------ helpers

    private String validate(User u, boolean isNew, String password) throws SQLException {
        if (Validator.isBlank(u.getName()))  return "Name is required.";
        if (!Validator.isEmail(u.getEmail())) return "A valid email address is required (it is used as the username).";
        if (userDAO.emailExists(u.getEmail(), u.getUserId())) return "Another user already uses this email address.";
        if (!Validator.isPhoneOrEmpty(u.getPhone())) return "Phone number is not valid.";
        if (isNew && !Validator.isStrongPassword(password))
            return "Password must be at least 8 characters and contain a letter and a digit.";
        if (u instanceof Student) {
            Student s = (Student) u;
            if (Validator.isBlank(s.getRollNumber())) return "Roll number is required.";
            if (s.getClassId() <= 0) return "Please select a class.";
            if (!Validator.isPhoneOrEmpty(s.getParentPhone())) return "Parent phone number is not valid.";
        }
        return null;
    }

    private void showForm(HttpServletRequest req, HttpServletResponse res, User u, String error)
            throws SQLException, ServletException, IOException {
        req.setAttribute("editUser", u);
        req.setAttribute("isStudent", u instanceof Student);
        req.setAttribute("isTeacher", u instanceof Teacher);
        req.setAttribute("classes", masterDAO.findClasses());
        req.setAttribute("departments", masterDAO.findDepartments());
        if (error != null) req.setAttribute("error", error);
        render(req, res, "admin/user-form");
    }

    private static Role parseRole(String s, Role fallback) {
        try { return s == null || s.isBlank() ? fallback : Role.valueOf(s); }
        catch (IllegalArgumentException e) { return fallback; }
    }

    private static User blankUser(Role role) {
        switch (role) {
            case TEACHER: return new Teacher();
            case ADMIN:   return new Administrator();
            default:      return new Student();
        }
    }

    private static Student copyToStudent(Student src) {
        Student s = new Student();
        s.setUserId(src.getUserId());
        s.setName(src.getName());
        s.setEmail(src.getEmail());
        s.setPhone(src.getPhone());
        s.setActive(src.isActive());
        s.setRollNumber(src.getRollNumber());
        s.setClassId(src.getClassId());
        s.setCr(src.isCr());
        s.setParentName(src.getParentName());
        s.setParentPhone(src.getParentPhone());
        return s;
    }
}
