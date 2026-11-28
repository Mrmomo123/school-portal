package com.scs.controller;

import com.scs.dao.GrievanceDAO;
import com.scs.model.*;
import com.scs.service.GrievanceService;
import com.scs.util.FileStorage;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * MODULE 5 - Grievance Redressal. Students and the administrator only (teachers: 403).
 *   GET  /grievances               student: own grievances | admin: all, with filters + summary report
 *   GET  /grievances/new           POST /grievances/save          (student)
 *   GET  /grievances/view?id=      GET  /grievances/download?id=
 *   POST /grievances/update        (admin: status / priority / routing / remark)
 *   POST /grievances/comment       POST /grievances/withdraw     (student)
 */
@WebServlet({"/grievances", "/grievances/new", "/grievances/save", "/grievances/view", "/grievances/download",
             "/grievances/update", "/grievances/comment", "/grievances/withdraw"})
@MultipartConfig(maxFileSize = 20 * 1024 * 1024, maxRequestSize = 21 * 1024 * 1024) // 10 MB limit checked in FileStorage
public class GrievanceServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final GrievanceService service = new GrievanceService();
    private final GrievanceDAO dao = new GrievanceDAO();

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (currentUser(req).getRole() == Role.TEACHER) {
            res.sendError(403, "Grievances are handled between students and the administrator.");
            return;
        }
        super.service(req, res);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        try {
            if (path.equals("/grievances")) {
                req.setAttribute("categories", Grievance.CATEGORIES);
                req.setAttribute("statuses", Grievance.STATUSES);
                if (u.getRole() == Role.ADMIN) {
                    String status = req.getParameter("status");
                    String category = req.getParameter("category");
                    String priority = req.getParameter("priority");
                    if (status != null && !status.equals("OPEN") && !Grievance.STATUSES.containsKey(status)) status = null;
                    if (!Grievance.CATEGORIES.containsKey(category)) category = null;
                    if (!"LOW".equals(priority) && !"MEDIUM".equals(priority) && !"HIGH".equals(priority)) priority = null;
                    String q = Validator.trim(req.getParameter("q"));
                    if (q != null && q.length() > 100) q = q.substring(0, 100);
                    req.setAttribute("grievances", dao.findAll(status, category, priority, q));
                    req.setAttribute("statusFilter", status);
                    req.setAttribute("categoryFilter", category);
                    req.setAttribute("priorityFilter", priority);
                    req.setAttribute("q", q);
                    req.setAttribute("report", dao.countByCategoryAndStatus());
                    req.setAttribute("avgDays", dao.averageResolutionDays());
                    req.setAttribute("openCount", dao.countOpen());
                    render(req, res, "grievances/admin-list");
                } else {
                    req.setAttribute("grievances", dao.findByStudent(u.getUserId()));
                    render(req, res, "grievances/student-list");
                }
                return;
            }
            if (path.equals("/grievances/new")) {
                if (!(u instanceof Student)) { res.sendError(403, "Only students can submit grievances."); return; }
                req.setAttribute("form", new Grievance());
                req.setAttribute("categories", Grievance.CATEGORIES);
                render(req, res, "grievances/form");
                return;
            }
            Integer id = intParam(req, "id");
            Grievance g = id == null ? null : dao.findById(id);
            if (g == null || !service.canView(u, g)) { res.sendError(404, "Grievance not found."); return; }
            if (path.equals("/grievances/view")) {
                req.setAttribute("g", g);
                req.setAttribute("updates", dao.findUpdates(g.getGrievanceId()));
                req.setAttribute("authorities", Grievance.AUTHORITIES);
                req.setAttribute("statuses", Grievance.STATUSES);
                render(req, res, "grievances/view");
                return;
            }
            if (!g.isHasFile()) { res.sendError(404, "No attachment."); return; }
            Path file = FileStorage.resolve(g.getStoredName());
            if (!Files.exists(file)) { res.sendError(404, "The file is no longer available."); return; }
            res.setContentType("application/octet-stream");
            res.setContentLengthLong(Files.size(file));
            res.setHeader("Content-Disposition", "attachment; filename*=UTF-8''"
                    + URLEncoder.encode(g.getFileName(), StandardCharsets.UTF_8).replace("+", "%20"));
            Files.copy(file, res.getOutputStream());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        Integer id = intParam(req, "id");
        try {
            if (path.equals("/grievances/save")) {
                if (!(u instanceof Student)) { res.sendError(403, "Only students can submit grievances."); return; }
                GrievanceService.Result r = service.submit(req, (Student) u);
                if (r.error != null) {
                    req.setAttribute("error", r.error);
                    req.setAttribute("form", r.grievance);
                    req.setAttribute("categories", Grievance.CATEGORIES);
                    render(req, res, "grievances/form");
                    return;
                }
                flash(req, "success", "Grievance submitted. Your reference number is " + r.grievance.getReference()
                        + ". You will be notified when its status changes.");
                redirect(req, res, "/grievances/view?id=" + r.grievance.getGrievanceId());
                return;
            }
            if (id == null) { res.sendError(404); return; }
            String err, ok;
            switch (path) {
                case "/grievances/update":
                    err = service.adminUpdate(u, id, req.getParameter("status"), req.getParameter("priority"),
                            req.getParameter("routedTo"), req.getParameter("remark"));
                    ok = "Grievance updated. The student has been notified.";
                    break;
                case "/grievances/comment":
                    err = service.comment(u, id, req.getParameter("remark"));
                    ok = "Comment added.";
                    break;
                case "/grievances/withdraw":
                    err = service.withdraw(u, id);
                    ok = "Grievance withdrawn.";
                    break;
                default:
                    res.sendError(405);
                    return;
            }
            flash(req, err == null ? "success" : "error", err == null ? ok : err);
            redirect(req, res, "/grievances/view?id=" + id);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
