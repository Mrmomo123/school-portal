package com.scs.controller;

import com.scs.dao.*;
import com.scs.model.*;
import com.scs.service.RemarkService;
import com.scs.sms.SmsConfig;
import com.scs.sms.SmsDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * MODULE 7 - Remarks (digital school diary) and parent notification.
 *   GET  /remarks                 student: own diary | teacher: remarks written / of own class | admin: all
 *   GET  /remarks/new?classId=    POST /remarks/save      POST /remarks/delete            (teacher)
 *   GET  /remarks/sms?status=     POST /remarks/sms/retry  POST /remarks/sms/retry-failed (admin: delivery log)
 */
@WebServlet({"/remarks", "/remarks/new", "/remarks/save", "/remarks/delete",
             "/remarks/sms", "/remarks/sms/retry", "/remarks/sms/retry-failed"})
public class RemarkServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final Set<String> SMS_STATUSES = Set.of("PENDING", "SENDING", "SENT", "FAILED", "SKIPPED");

    private final RemarkService service = new RemarkService();
    private final RemarkDAO remarkDAO = new RemarkDAO();
    private final ParentNotificationDAO outboxDAO = new ParentNotificationDAO();
    private final MasterDAO masterDAO = new MasterDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        try {
            switch (path) {
                case "/remarks":
                    if (u instanceof Student) {
                        req.setAttribute("remarks", remarkDAO.findForStudent(u.getUserId()));
                        remarkDAO.markSeen(u.getUserId());      // after loading, so new ones are highlighted this time
                        render(req, res, "remarks/student");
                        return;
                    }
                    Integer classId = intParam(req, "classId");
                    String type = req.getParameter("type");
                    if (!Remark.TYPES.containsKey(type)) type = null;
                    if (u.getRole() == Role.TEACHER) {
                        req.setAttribute("remarks", remarkDAO.findForTeacher(u.getUserId(), classId));
                        req.setAttribute("classes", masterDAO.findClassesForTeacher(u.getUserId()));
                    } else {
                        req.setAttribute("remarks", remarkDAO.findAll(classId, type));
                        req.setAttribute("classes", masterDAO.findClasses());
                    }
                    req.setAttribute("types", Remark.TYPES);
                    req.setAttribute("classFilter", classId);
                    req.setAttribute("typeFilter", type);
                    render(req, res, "remarks/list");
                    return;
                case "/remarks/new": {
                    if (u.getRole() != Role.TEACHER) { res.sendError(403, "Only teachers can write remarks."); return; }
                    List<SchoolClass> classes = masterDAO.findClassesForTeacher(u.getUserId());
                    req.setAttribute("classes", classes);
                    Integer cid = intParam(req, "classId");
                    if (cid == null && classes.size() == 1) cid = classes.get(0).getClassId();
                    if (cid != null) {
                        if (!assignmentDAO.hasClass(u.getUserId(), cid)) { res.sendError(403, "You do not teach this class."); return; }
                        final int c = cid;
                        req.setAttribute("selectedClass", masterDAO.findClass(cid));
                        req.setAttribute("students", userDAO.findStudentsByClass(cid));
                        req.setAttribute("subjects", assignmentDAO.findByTeacher(u.getUserId()).stream()
                                .filter(a -> a.getClassId() == c).collect(Collectors.toList()));
                    }
                    req.setAttribute("types", Remark.TYPES);
                    render(req, res, "remarks/form");
                    return;
                }
                case "/remarks/sms": {
                    if (u.getRole() != Role.ADMIN) { res.sendError(403, "Only the administrator can see the delivery log."); return; }
                    String status = req.getParameter("status");
                    if (status == null || !SMS_STATUSES.contains(status)) status = null;
                    req.setAttribute("messages", outboxDAO.findAll(status, 300));
                    req.setAttribute("statusFilter", status);
                    req.setAttribute("provider", new SmsConfig().provider());
                    req.setAttribute("failedCount", outboxDAO.countByStatus("FAILED"));
                    req.setAttribute("pendingCount", outboxDAO.countByStatus("PENDING"));
                    render(req, res, "remarks/sms");
                    return;
                }
                default: res.sendError(404);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        try {
            switch (path) {
                case "/remarks/save": {
                    Integer classId = intParam(req, "classId");
                    RemarkService.SaveResult r = service.create(u, classId, req.getParameterValues("studentId"),
                            req.getParameter("type"), intParam(req, "subjectId"), req.getParameter("content"),
                            "on".equals(req.getParameter("notifyParent")));
                    if (r.error != null) {
                        flash(req, "error", r.error);
                        redirect(req, res, "/remarks/new" + (classId == null ? "" : "?classId=" + classId));
                        return;
                    }
                    String msg = "Remark saved for " + r.saved + " student(s).";
                    if (r.queued > 0) msg += " SMS to " + r.queued + " parent(s) is being sent.";
                    if (r.skipped > 0) msg += " " + r.skipped + " parent(s) could not be notified: no valid phone number on record.";
                    flash(req, r.skipped > 0 ? "info" : "success", msg);
                    redirect(req, res, "/remarks");
                    return;
                }
                case "/remarks/delete": {
                    Integer id = intParam(req, "id");
                    String err = id == null ? "Remark not found." : service.delete(u, id);
                    flash(req, err == null ? "success" : "error", err == null ? "Remark deleted." : err);
                    redirect(req, res, "/remarks");
                    return;
                }
                case "/remarks/sms/retry":
                case "/remarks/sms/retry-failed": {
                    if (u.getRole() != Role.ADMIN) { res.sendError(403); return; }
                    int n;
                    if (path.endsWith("retry-failed")) n = outboxDAO.retryAllFailed();
                    else { Integer id = intParam(req, "id"); n = id != null && outboxDAO.retry(id) ? 1 : 0; }
                    SmsDispatcher.triggerNow();
                    flash(req, "success", n + " message(s) queued for sending again.");
                    redirect(req, res, "/remarks/sms");
                    return;
                }
                default: res.sendError(405);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
