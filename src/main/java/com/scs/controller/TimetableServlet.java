package com.scs.controller;

import com.scs.dao.MasterDAO;
import com.scs.model.*;
import com.scs.service.TimetableService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * MODULE 3 - Timetable views (output: "Updated timetable view").
 *   GET /timetable?classId=&week=yyyy-mm-dd   class week grid with that week's changes
 *                                             (students always see their own class)
 *   GET /timetable/my?week=                   teacher's personal schedule incl. substitutions
 */
@WebServlet({"/timetable", "/timetable/my"})
public class TimetableServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final TimetableService service = new TimetableService();
    private final MasterDAO masterDAO = new MasterDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        LocalDate week = TimetableService.parseDate(req.getParameter("week"));
        try {
            if (req.getServletPath().equals("/timetable/my")) {
                if (u.getRole() != Role.TEACHER) { res.sendError(403, "Only teachers have a personal schedule."); return; }
                req.setAttribute("grid", service.teacherWeek(u.getUserId(), week));
                req.setAttribute("teacherMode", true);
                req.setAttribute("backUrl", "/timetable/my?week=" + week);
                render(req, res, "timetable/week");
                return;
            }

            int classId;
            if (u instanceof Student) {
                classId = ((Student) u).getClassId();
            } else {
                List<SchoolClass> classes = masterDAO.findClasses();
                req.setAttribute("classes", classes);
                Integer requested = intParam(req, "classId");
                if (requested == null && u.getRole() == Role.TEACHER) {
                    List<SchoolClass> mine = masterDAO.findClassesForTeacher(u.getUserId());
                    if (!mine.isEmpty()) requested = mine.get(0).getClassId();
                }
                if (requested == null && !classes.isEmpty()) requested = classes.get(0).getClassId();
                if (requested == null) { render(req, res, "timetable/week"); return; }
                classId = requested;
            }
            SchoolClass cls = masterDAO.findClass(classId);
            if (cls == null) { res.sendError(404, "Class not found."); return; }
            req.setAttribute("schoolClass", cls);
            req.setAttribute("backUrl", "/timetable?classId=" + classId + "&week=" + week);
            req.setAttribute("grid", service.classWeek(classId, week));
            req.setAttribute("upcoming", service.upcomingChanges(classId, 7));
            req.setAttribute("canManage", service.canManageClass(u, classId));
            render(req, res, "timetable/week");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
