package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.NoteDAO;
import com.scs.model.Student;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/** MODULE 2 - Student: view / download approved notes of own class (optional subject filter). */
@WebServlet("/student/notes")
public class StudentNotesServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final NoteDAO noteDAO = new NoteDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Student s = (Student) currentUser(req);
        Integer subjectId = intParam(req, "subjectId");
        try {
            req.setAttribute("subjects", assignmentDAO.findSubjectsForClass(s.getClassId()));
            req.setAttribute("selectedSubject", subjectId);
            req.setAttribute("notes", noteDAO.findApprovedByClass(s.getClassId(), subjectId));
            render(req, res, "student/notes");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
