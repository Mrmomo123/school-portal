package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.NoteDAO;
import com.scs.model.Note;
import com.scs.model.Student;
import com.scs.service.NoteService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * MODULE 2 - Class Representative: upload notes on behalf of the class (status PENDING
 * until a teacher approves), and track own uploads with their approval status.
 *   GET /cr/notes    POST /cr/notes/upload    POST /cr/notes/delete
 */
@WebServlet({"/cr/notes", "/cr/notes/upload", "/cr/notes/delete"})
@MultipartConfig(maxFileSize = 20 * 1024 * 1024, maxRequestSize = 21 * 1024 * 1024) // 10 MB limit is checked in FileStorage with a friendly message
public class CrNotesServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final NoteDAO noteDAO = new NoteDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final NoteService noteService = new NoteService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        try {
            show(req, res, null);
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Student cr = (Student) currentUser(req);
        try {
            if (req.getServletPath().endsWith("/delete")) {
                Integer id = intParam(req, "id");
                Note n = id == null ? null : noteDAO.findById(id);
                if (n == null || n.getUploadedBy() != cr.getUserId()) { res.sendError(404); return; }
                if (Note.APPROVED.equals(n.getStatus())) {
                    flash(req, "error", "Approved notes can only be removed by a teacher.");
                } else {
                    noteService.delete(n);
                    flash(req, "success", "Upload withdrawn.");
                }
                redirect(req, res, "/cr/notes");
                return;
            }
            NoteService.UploadResult r = noteService.upload(req, cr);
            if (r.error != null) {
                req.setAttribute("error", r.error);
                show(req, res, r.note);
                return;
            }
            flash(req, "success", "Notes submitted. They will be visible to the class after teacher approval.");
            redirect(req, res, "/cr/notes");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse res, Note form)
            throws SQLException, ServletException, IOException {
        Student cr = (Student) currentUser(req);
        req.setAttribute("subjects", assignmentDAO.findSubjectsForClass(cr.getClassId()));
        req.setAttribute("uploads", noteDAO.findByUploader(cr.getUserId()));
        req.setAttribute("form", form);
        render(req, res, "student/cr-notes");
    }
}
