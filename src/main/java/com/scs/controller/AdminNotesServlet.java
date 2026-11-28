package com.scs.controller;

import com.scs.dao.MasterDAO;
import com.scs.dao.NoteDAO;
import com.scs.model.Note;
import com.scs.service.NoteService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;

/** MODULE 2 - Administrator: monitor all notes (filter by class / status) and remove inappropriate ones. */
@WebServlet({"/admin/notes", "/admin/notes/delete"})
public class AdminNotesServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private static final Set<String> STATUSES = Set.of(Note.PENDING, Note.APPROVED, Note.REJECTED);

    private final NoteDAO noteDAO = new NoteDAO();
    private final MasterDAO masterDAO = new MasterDAO();
    private final NoteService noteService = new NoteService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Integer classId = intParam(req, "classId");
        String status = req.getParameter("status");
        if (status == null || !STATUSES.contains(status)) status = null;
        try {
            req.setAttribute("classes", masterDAO.findClasses());
            req.setAttribute("notes", noteDAO.findAll(classId, status));
            req.setAttribute("selectedClass", classId);
            req.setAttribute("selectedStatus", status);
            render(req, res, "admin/notes");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Integer id = intParam(req, "id");
        try {
            Note n = id == null ? null : noteDAO.findById(id);
            if (n == null) { res.sendError(404); return; }
            noteService.delete(n);
            flash(req, "success", "Note \"" + n.getTitle() + "\" deleted.");
            redirect(req, res, "/admin/notes");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
