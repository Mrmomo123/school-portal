package com.scs.controller;

import com.scs.dao.MasterDAO;
import com.scs.model.*;
import com.scs.service.NoticeService;
import com.scs.util.FileStorage;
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
 * MODULE 3 - Notices (output: "Display of relevant notices").
 *   GET  /notices?category=      list of notices relevant to the user
 *   GET  /notices/view?id=       GET /notices/download?id=
 *   GET  /notices/form[?id=]     POST /notices/save      POST /notices/delete   (teacher / admin)
 */
@WebServlet({"/notices", "/notices/view", "/notices/download", "/notices/form", "/notices/save", "/notices/delete"})
@MultipartConfig(maxFileSize = 20 * 1024 * 1024, maxRequestSize = 21 * 1024 * 1024) // 10 MB limit checked in FileStorage
public class NoticeServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final NoticeService service = new NoticeService();
    private final MasterDAO masterDAO = new MasterDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        try {
            if (path.equals("/notices")) {
                String category = req.getParameter("category");
                req.setAttribute("notices", service.listFor(u, category, 0));
                req.setAttribute("categories", Notice.CATEGORIES);
                req.setAttribute("selectedCategory", category);
                render(req, res, "notices/list");
                return;
            }
            if (path.equals("/notices/form")) {
                if (u.getRole() == Role.STUDENT) { res.sendError(403, "Students cannot post notices."); return; }
                Notice n = new Notice();
                Integer id = intParam(req, "id");
                if (id != null) {
                    n = service.find(id);
                    if (n == null) { res.sendError(404, "Notice not found."); return; }
                    if (!service.canEdit(u, n)) { res.sendError(403, "You cannot edit this notice."); return; }
                } else {
                    n.setScope(u.getRole() == Role.ADMIN ? Notice.SCHOOL : Notice.CLASS);
                }
                showForm(req, res, n);
                return;
            }
            // view / download
            Integer id = intParam(req, "id");
            Notice n = id == null ? null : service.find(id);
            if (n == null) { res.sendError(404, "Notice not found."); return; }
            if (!service.canView(u, n)) { res.sendError(403, "This notice is not addressed to you."); return; }
            if (path.equals("/notices/view")) {
                req.setAttribute("notice", n);
                req.setAttribute("canEdit", service.canEdit(u, n));
                render(req, res, "notices/view");
                return;
            }
            if (!n.isHasFile()) { res.sendError(404, "This notice has no attachment."); return; }
            Path file = FileStorage.resolve(n.getStoredName());
            if (!Files.exists(file)) { res.sendError(404, "The file is no longer available."); return; }
            res.setContentType("application/octet-stream");
            res.setContentLengthLong(Files.size(file));
            res.setHeader("Content-Disposition", "attachment; filename*=UTF-8''"
                    + URLEncoder.encode(n.getFileName(), StandardCharsets.UTF_8).replace("+", "%20"));
            Files.copy(file, res.getOutputStream());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        if (u.getRole() == Role.STUDENT) { res.sendError(403, "Students cannot post notices."); return; }
        try {
            if (req.getServletPath().endsWith("/delete")) {
                Integer id = intParam(req, "id");
                String err = id == null ? "Notice not found." : service.delete(u, id);
                flash(req, err == null ? "success" : "error", err == null ? "Notice deleted." : err);
                redirect(req, res, "/notices");
                return;
            }
            NoticeService.SaveResult r = service.save(req, u);
            if (r.error != null) {
                if (r.notice == null) { res.sendError(403, r.error); return; }
                req.setAttribute("error", r.error);
                showForm(req, res, r.notice);
                return;
            }
            flash(req, "success", "Notice published.");
            redirect(req, res, "/notices/view?id=" + r.notice.getNoticeId());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void showForm(HttpServletRequest req, HttpServletResponse res, Notice n)
            throws SQLException, ServletException, IOException {
        User u = currentUser(req);
        req.setAttribute("notice", n);
        req.setAttribute("categories", Notice.CATEGORIES);
        req.setAttribute("classes", u.getRole() == Role.ADMIN ? masterDAO.findClasses()
                : masterDAO.findClassesForTeacher(u.getUserId()));
        req.setAttribute("subjects", masterDAO.findSubjects());
        render(req, res, "notices/form");
    }
}
