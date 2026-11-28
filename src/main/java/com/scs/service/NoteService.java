package com.scs.service;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.NoteDAO;
import com.scs.dao.NotificationDAO;
import com.scs.model.*;
import com.scs.util.FileStorage;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * MODULE 2 business rules (DFD Level-2: 2.1 Submit, 2.2 Upload pending, 2.3 Approve/Reject).
 *  - Teacher upload  -> APPROVED immediately (only for class/subjects the teacher teaches)
 *  - CR upload       -> PENDING, only for the CR's own class; approvers are notified
 *  - Teacher review  -> APPROVED / REJECTED, CR is notified
 */
public class NoteService {

    private final NoteDAO noteDAO = new NoteDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** Result of an upload: either an error message or the saved note. */
    public static final class UploadResult {
        public final String error;
        public final Note note;
        UploadResult(String error, Note note) { this.error = error; this.note = note; }
    }

    public UploadResult upload(HttpServletRequest req, User uploader)
            throws SQLException, IOException, ServletException {
        Note n = new Note();
        n.setTitle(Validator.trim(req.getParameter("title")));
        n.setContent(Validator.trim(req.getParameter("content")));
        n.setUploadedBy(uploader.getUserId());

        Integer subjectId = Validator.toInt(req.getParameter("subjectId"));
        Integer classId;
        if (uploader instanceof Student) {
            classId = ((Student) uploader).getClassId();     // a CR can only upload for own class
        } else {
            classId = Validator.toInt(req.getParameter("classId"));
            // Teacher picks "classId:subjectId" from a single drop-down
            String combo = req.getParameter("assignment");
            if (combo != null && combo.contains(":")) {
                classId = Validator.toInt(combo.split(":")[0]);
                subjectId = Validator.toInt(combo.split(":")[1]);
            }
        }

        if (Validator.isBlank(n.getTitle())) return new UploadResult("Title is required.", n);
        if (n.getTitle().length() > 200)     return new UploadResult("Title is too long (max 200 characters).", n);
        if (classId == null || subjectId == null) return new UploadResult("Please select the class and subject.", n);
        n.setClassId(classId);
        n.setSubjectId(subjectId);

        if (uploader instanceof Teacher) {
            if (!assignmentDAO.teaches(uploader.getUserId(), classId, subjectId))
                return new UploadResult("You can only upload notes for subjects you teach.", n);
            n.setStatus(Note.APPROVED);
            n.setReviewedBy(uploader.getUserId());
        } else if (uploader instanceof Student && ((Student) uploader).isCr()) {
            final int sid = subjectId;
            boolean subjectInClass = assignmentDAO.findSubjectsForClass(classId).stream()
                    .anyMatch(s -> s.getSubjectId() == sid);
            if (!subjectInClass) return new UploadResult("Please select a subject taught in your class.", n);
            n.setStatus(Note.PENDING);
        } else {
            return new UploadResult("You are not allowed to upload notes.", n);
        }

        Part file = req.getPart("file");
        String fileError = FileStorage.validate(file);
        if (fileError != null) return new UploadResult(fileError, n);
        String original = FileStorage.originalName(file);
        if (original == null && Validator.isBlank(n.getContent()))
            return new UploadResult("Please attach a file or type the note content.", n);

        if (original != null) {
            n.setFileName(original);
            n.setFileSize(file.getSize());
            n.setContentType(file.getContentType());
            n.setStoredName(FileStorage.save(file));
        }
        try {
            n.setNoteId(noteDAO.create(n));
        } catch (SQLException e) {
            FileStorage.delete(n.getStoredName());   // don't leave orphan files
            throw e;
        }

        if (Note.PENDING.equals(n.getStatus())) {
            Note saved = noteDAO.findById(n.getNoteId());
            for (int approver : approversFor(saved)) {
                notificationDAO.create(approver,
                        uploader.getName() + " (CR, " + saved.getClassName() + ") submitted notes \"" +
                        saved.getTitle() + "\" in " + saved.getSubjectName() + " for approval.",
                        "/teacher/notes/pending");
            }
        }
        return new UploadResult(null, n);
    }

    /** Approve or reject a pending note and notify the uploader. Returns an error or null. */
    public String review(int noteId, Teacher teacher, boolean approve, String comment) throws SQLException {
        Note n = noteDAO.findById(noteId);
        if (n == null) return "Note not found.";
        if (!noteDAO.isInTeacherScope(teacher.getUserId(), noteId)) return "You cannot review notes for this class/subject.";
        if (!approve && Validator.isBlank(comment)) return "Please give a reason when rejecting notes.";
        if (comment != null && comment.length() > 500) comment = comment.substring(0, 500);

        if (!noteDAO.review(noteId, approve ? Note.APPROVED : Note.REJECTED, teacher.getUserId(),
                Validator.isBlank(comment) ? null : comment.trim())) {
            return "This note has already been reviewed.";
        }
        String msg = "Your notes \"" + n.getTitle() + "\" (" + n.getSubjectName() + ") were "
                + (approve ? "approved" : "rejected") + " by " + teacher.getName()
                + (Validator.isBlank(comment) ? "." : ": " + comment.trim());
        notificationDAO.create(n.getUploadedBy(), msg, "/cr/notes");
        return null;
    }

    /** Who may open / download a note. */
    public boolean canView(User u, Note n) throws SQLException {
        if (u.getRole() == Role.ADMIN) return true;
        if (n.getUploadedBy() == u.getUserId()) return true;
        if (u.getRole() == Role.TEACHER) return noteDAO.isInTeacherScope(u.getUserId(), n.getNoteId());
        Student s = (Student) u;
        return Note.APPROVED.equals(n.getStatus()) && n.getClassId() == s.getClassId();
    }

    /** Removes the DB row and the stored file. */
    public void delete(Note n) throws SQLException {
        noteDAO.delete(n.getNoteId());
        FileStorage.delete(n.getStoredName());
    }

    /** Subject teacher for the note's class+subject; falls back to the class teacher. */
    private List<Integer> approversFor(Note n) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection con = com.scs.util.DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT teacher_id FROM teacher_assignments WHERE class_id=? AND subject_id=? " +
                     "UNION SELECT teacher_id FROM classes WHERE class_id=? AND teacher_id IS NOT NULL")) {
            ps.setInt(1, n.getClassId());
            ps.setInt(2, n.getSubjectId());
            ps.setInt(3, n.getClassId());
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt(1)); }
        }
        return ids;
    }
}
