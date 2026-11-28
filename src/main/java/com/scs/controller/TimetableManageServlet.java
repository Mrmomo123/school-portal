package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.MasterDAO;
import com.scs.model.*;
import com.scs.service.TimetableService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * MODULE 3 - Edit a class's regular weekly timetable (administrator or class teacher).
 *   GET  /timetable/manage?classId=
 *   POST /timetable/slot/add      POST /timetable/slot/delete
 */
@WebServlet({"/timetable/manage", "/timetable/slot/add", "/timetable/slot/delete"})
public class TimetableManageServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final TimetableService service = new TimetableService();
    private final MasterDAO masterDAO = new MasterDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        if (u.getRole() == Role.STUDENT) { res.sendError(403); return; }
        try {
            List<SchoolClass> classes = service.manageableClasses(u);
            req.setAttribute("classes", classes);
            Integer classId = intParam(req, "classId");
            if (classId == null && !classes.isEmpty()) classId = classes.get(0).getClassId();
            if (classId != null) {
                if (!service.canManageClass(u, classId)) {
                    res.sendError(403, "Only the administrator or the class teacher can edit this timetable.");
                    return;
                }
                final int cid = classId;
                req.setAttribute("schoolClass", masterDAO.findClass(classId));
                req.setAttribute("slots", service.weeklySlots(classId));
                req.setAttribute("assignments", assignmentDAO.findAll().stream()
                        .filter(a -> a.getClassId() == cid).collect(Collectors.toList()));
            }
            render(req, res, "timetable/manage");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        Integer classId = intParam(req, "classId");
        try {
            String err;
            if (req.getServletPath().endsWith("/delete")) {
                Integer id = intParam(req, "id");
                err = id == null ? "Period not found." : service.deleteSlot(u, id);
                if (err == null) flash(req, "success", "Period removed from the weekly timetable.");
            } else {
                err = service.addSlot(u, classId, intParam(req, "day"), req.getParameter("startTime"),
                        req.getParameter("endTime"), intParam(req, "subjectId"), req.getParameter("room"));
                if (err == null) flash(req, "success", "Period added to the weekly timetable.");
            }
            if (err != null) flash(req, "error", err);
            redirect(req, res, "/timetable/manage" + (classId == null ? "" : "?classId=" + classId));
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
