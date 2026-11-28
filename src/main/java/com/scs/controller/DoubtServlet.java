package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.DoubtDAO;
import com.scs.dao.MasterDAO;
import com.scs.model.*;
import com.scs.service.DoubtService;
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
 * MODULE 4 - Doubt Discussion.
 *   GET  /doubts                 list (filters: classId, subjectId, status, q, mine, unanswered)
 *   GET  /doubts/view?id=        doubt + all replies
 *   GET  /doubts/new             ask a doubt (students)       POST /doubts/save
 *   GET  /doubts/download?id=    attachment
 *   POST /doubts/reply  /doubts/accept  /doubts/status  /doubts/metoo  /doubts/delete  /doubts/reply/delete
 */
@WebServlet({"/doubts", "/doubts/view", "/doubts/new", "/doubts/save", "/doubts/download", "/doubts/reply",
             "/doubts/accept", "/doubts/status", "/doubts/metoo", "/doubts/delete", "/doubts/reply/delete"})
@MultipartConfig(maxFileSize = 20 * 1024 * 1024, maxRequestSize = 21 * 1024 * 1024) // 10 MB limit checked in FileStorage
public class DoubtServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DoubtService service = new DoubtService();
    private final DoubtDAO dao = new DoubtDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final MasterDAO masterDAO = new MasterDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        try {
            switch (path) {
                case "/doubts":      list(req, res, u); return;
                case "/doubts/new":
                    if (!(u instanceof Student)) { res.sendError(403, "Only students can ask doubts."); return; }
                    showForm(req, res, new Doubt());
                    return;
                default: break;
            }
            Integer id = intParam(req, "id");
            Doubt d = id == null ? null : service.find(id, u);
            if (d == null) { res.sendError(404, "Doubt not found."); return; }
            if (!service.canView(u, d)) { res.sendError(403, "Only students and teachers of this class can see this doubt."); return; }

            if (path.equals("/doubts/view")) {
                req.setAttribute("doubt", d);
                req.setAttribute("replies", service.replies(d.getDoubtId()));
                req.setAttribute("canReply", service.canParticipate(u, d));
                req.setAttribute("canResolve", service.canResolve(u, d));
                req.setAttribute("canModerate", service.canModerate(u, d));
                req.setAttribute("canMeToo", service.canMeToo(u, d));
                render(req, res, "doubts/view");
                return;
            }
            // download
            if (!d.isHasFile()) { res.sendError(404, "No attachment."); return; }
            Path file = FileStorage.resolve(d.getStoredName());
            if (!Files.exists(file)) { res.sendError(404, "The file is no longer available."); return; }
            res.setContentType("application/octet-stream");
            res.setContentLengthLong(Files.size(file));
            res.setHeader("Content-Disposition", "attachment; filename*=UTF-8''"
                    + URLEncoder.encode(d.getFileName(), StandardCharsets.UTF_8).replace("+", "%20"));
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
            String err;
            String back = id == null ? "/doubts" : "/doubts/view?id=" + id;
            switch (path) {
                case "/doubts/save": {
                    if (!(u instanceof Student)) { res.sendError(403, "Only students can ask doubts."); return; }
                    DoubtService.Result r = service.create(req, (Student) u);
                    if (r.error != null) {
                        req.setAttribute("error", r.error);
                        showForm(req, res, r.doubt);
                        return;
                    }
                    flash(req, "success", "Your doubt has been posted to your class and subject teacher.");
                    redirect(req, res, "/doubts/view?id=" + r.doubt.getDoubtId());
                    return;
                }
                case "/doubts/reply":
                    err = id == null ? "Doubt not found." : service.reply(u, id, req.getParameter("content"));
                    if (err == null) flash(req, "success", "Reply posted.");
                    break;
                case "/doubts/accept": {
                    Integer replyId = intParam(req, "replyId");
                    err = replyId == null ? "Reply not found." : service.accept(u, replyId);
                    if (err == null) flash(req, "success", "Answer accepted and doubt marked as resolved.");
                    break;
                }
                case "/doubts/status": {
                    boolean resolve = "resolve".equals(req.getParameter("action"));
                    err = id == null ? "Doubt not found." : service.setResolved(u, id, resolve);
                    if (err == null) flash(req, "success", resolve ? "Doubt marked as resolved." : "Doubt reopened.");
                    break;
                }
                case "/doubts/metoo":
                    err = id == null ? "Doubt not found." : service.toggleMeToo(u, id);
                    break;
                case "/doubts/delete":
                    err = id == null ? "Doubt not found." : service.deleteDoubt(u, id);
                    if (err == null) { flash(req, "success", "Doubt deleted."); back = "/doubts"; }
                    break;
                case "/doubts/reply/delete": {
                    Integer replyId = intParam(req, "replyId");
                    int[] doubtId = {0};
                    err = replyId == null ? "Reply not found." : service.deleteReply(u, replyId, doubtId);
                    if (doubtId[0] > 0) back = "/doubts/view?id=" + doubtId[0];
                    if (err == null) flash(req, "success", "Reply deleted.");
                    break;
                }
                default:
                    res.sendError(405);
                    return;
            }
            if (err != null) flash(req, "error", err);
            redirect(req, res, back);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse res, User u)
            throws SQLException, ServletException, IOException {
        DoubtDAO.Filter f = new DoubtDAO.Filter();
        f.subjectId = intParam(req, "subjectId");
        String status = req.getParameter("status");
        f.status = Doubt.OPEN.equals(status) || Doubt.RESOLVED.equals(status) ? status : null;
        f.keyword = Validator.trim(req.getParameter("q"));
        if (f.keyword != null && f.keyword.length() > 100) f.keyword = f.keyword.substring(0, 100);
        f.unansweredByTeacher = "1".equals(req.getParameter("unanswered"));

        if (u instanceof Student) {
            Student s = (Student) u;
            f.classId = s.getClassId();
            if ("1".equals(req.getParameter("mine"))) f.studentId = s.getUserId();
            req.setAttribute("subjects", assignmentDAO.findSubjectsForClass(s.getClassId()));
        } else {
            f.classId = intParam(req, "classId");
            if (u.getRole() == Role.TEACHER) {
                f.teacherScope = u.getUserId();
                req.setAttribute("classes", masterDAO.findClassesForTeacher(u.getUserId()));
            } else {
                req.setAttribute("classes", masterDAO.findClasses());
            }
            req.setAttribute("subjects", masterDAO.findSubjects());
        }
        req.setAttribute("doubts", dao.search(f, u.getUserId(), 200));
        // current filter values for the form (EL needs plain attributes)
        req.setAttribute("statusFilter", f.status);
        req.setAttribute("q", f.keyword);
        req.setAttribute("subjectFilter", f.subjectId);
        req.setAttribute("classFilter", f.classId);
        req.setAttribute("mineFilter", f.studentId != null);
        req.setAttribute("unansweredFilter", f.unansweredByTeacher);
        render(req, res, "doubts/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse res, Doubt d)
            throws SQLException, ServletException, IOException {
        Student s = (Student) currentUser(req);
        req.setAttribute("form", d);
        req.setAttribute("subjects", assignmentDAO.findSubjectsForClass(s.getClassId()));
        render(req, res, "doubts/form");
    }
}
