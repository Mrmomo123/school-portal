package com.scs.controller;

import com.scs.dao.NoteDAO;
import com.scs.model.Note;
import com.scs.service.NoteService;
import com.scs.util.FileStorage;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * MODULE 2 - view a note's details and download its file.
 * Every request is checked with NoteService.canView (students: approved notes of own class only).
 *   GET /notes/view?id=      GET /notes/download?id=
 */
@WebServlet({"/notes/view", "/notes/download"})
public class NoteFileServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final NoteDAO noteDAO = new NoteDAO();
    private final NoteService noteService = new NoteService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Integer id = intParam(req, "id");
        try {
            Note n = id == null ? null : noteDAO.findById(id);
            if (n == null) { res.sendError(404, "Note not found."); return; }
            if (!noteService.canView(currentUser(req), n)) {
                res.sendError(403, "You do not have access to this note.");
                return;
            }
            if (req.getServletPath().endsWith("/view")) {
                req.setAttribute("note", n);
                render(req, res, "notes/view");
                return;
            }
            if (!n.isHasFile()) { res.sendError(404, "This note has no attached file."); return; }
            Path file = FileStorage.resolve(n.getStoredName());
            if (!Files.exists(file)) { res.sendError(404, "The file is no longer available."); return; }

            res.setContentType("application/octet-stream");
            res.setContentLengthLong(Files.size(file));
            String encoded = URLEncoder.encode(n.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
            res.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
            Files.copy(file, res.getOutputStream());
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
