package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.NoteDAO;
import com.scs.model.Note;
import com.scs.model.Teacher;
import com.scs.service.NoteService;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * MODULE 2 - Teacher: upload notes directly (immediately visible), review CR uploads.
 *   GET  /teacher/notes             notes for my classes + upload form
 *   POST /teacher/notes/upload
 *   GET  /teacher/notes/pending     CR uploads awaiting my approval
 *   POST /teacher/notes/review      action=approve|reject, comment
 *   POST /teacher/notes/delete
 */
@WebServlet({"/teacher/notes", "/teacher/notes/upload", "/teacher/notes/pending",
             "/teacher/notes/review", "/teacher/notes/delete"})
@MultipartConfig(maxFileSize = 20 * 1024 * 1024, maxRequestSize = 21 * 1024 * 1024) // 10 MB limit is checked in FileStorage with a friendly message
public class TeacherNotesServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final NoteDAO noteDAO = new NoteDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final NoteService noteService = new NoteService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Teacher t = (Teacher) currentUser(req);
        try {
            if (req.getServletPath().endsWith("/pending")) {
                req.setAttribute("pending", noteDAO.findPendingForTeacher(t.getUserId()));
                render(req, res, "teacher/notes-pending");
            } else {
                show(req, res, null);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Teacher t = (Teacher) currentUser(req);
        String path = req.getServletPath();
        try {
            if (path.endsWith("/upload")) {
                NoteService.UploadResult r = noteService.upload(req, t);
                if (r.error != null) {
                    req.setAttribute("error", r.error);
                    show(req, res, r.note);
                    return;
                }
                flash(req, "success", "Notes uploaded and published to the class.");
                redirect(req, res, "/teacher/notes");

            } else if (path.endsWith("/review")) {
                Integer id = intParam(req, "id");
                boolean approve = "approve".equals(req.getParameter("action"));
                String err = id == null ? "Note not found."
                        : noteService.review(id, t, approve, Validator.trim(req.getParameter("comment")));
                if (err != null) flash(req, "error", err);
                else flash(req, "success", approve ? "Notes approved and published to the class." : "Notes rejected. The CR has been notified.");
                redirect(req, res, "/teacher/notes/pending");

            } else if (path.endsWith("/delete")) {
                Integer id = intParam(req, "id");
                Note n = id == null ? null : noteDAO.findById(id);
                if (n == null) { res.sendError(404); return; }
                if (!noteDAO.isInTeacherScope(t.getUserId(), n.getNoteId()) && n.getUploadedBy() != t.getUserId()) {
                    res.sendError(403, "You cannot delete this note.");
                    return;
                }
                noteService.delete(n);
                flash(req, "success", "Note deleted.");
                redirect(req, res, "/teacher/notes");
            } else {
                res.sendError(405);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse res, Note form)
            throws SQLException, ServletException, IOException {
        Teacher t = (Teacher) currentUser(req);
        req.setAttribute("assignments", assignmentDAO.findByTeacher(t.getUserId()));
        req.setAttribute("notes", noteDAO.findApprovedForTeacher(t.getUserId()));
        req.setAttribute("pendingCount", noteDAO.countPendingForTeacher(t.getUserId()));
        req.setAttribute("form", form);
        render(req, res, "teacher/notes");
    }
}
