package com.scs.service;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.DoubtDAO;
import com.scs.dao.NotificationDAO;
import com.scs.model.*;
import com.scs.util.FileStorage;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;

/**
 * MODULE 4 - Doubt Discussion rules (synopsis 11.4).
 *  - Doubts are tagged by class and subject; only students and teachers of that class can view and respond.
 *  - The administrator can view and remove content (monitoring) but does not take part.
 *  - All responses are stored for future reference; a reply can be marked as the accepted answer.
 */
public class DoubtService {

    private static final int MAX_TEXT = 5000;

    private final DoubtDAO dao = new DoubtDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public static final class Result {
        public final String error;
        public final Doubt doubt;
        Result(String error, Doubt doubt) { this.error = error; this.doubt = doubt; }
    }

    // ================================================================== permissions

    private boolean isClassmate(User u, Doubt d) {
        return u instanceof Student && ((Student) u).getClassId() == d.getClassId();
    }

    private boolean isClassTeacher(User u, Doubt d) throws SQLException {
        return u.getRole() == Role.TEACHER && assignmentDAO.hasClass(u.getUserId(), d.getClassId());
    }

    public boolean canView(User u, Doubt d) throws SQLException {
        return u.getRole() == Role.ADMIN || isClassmate(u, d) || isClassTeacher(u, d);
    }

    /** Reply: students and teachers of the same class. */
    public boolean canParticipate(User u, Doubt d) throws SQLException {
        return isClassmate(u, d) || isClassTeacher(u, d);
    }

    /** Remove any doubt / reply: teachers of the class and the administrator. */
    public boolean canModerate(User u, Doubt d) throws SQLException {
        return u.getRole() == Role.ADMIN || isClassTeacher(u, d);
    }

    /** Mark resolved / accept an answer: the student who asked, or a teacher of the class. */
    public boolean canResolve(User u, Doubt d) throws SQLException {
        return d.getStudentId() == u.getUserId() || isClassTeacher(u, d);
    }

    public boolean canMeToo(User u, Doubt d) {
        return isClassmate(u, d) && d.getStudentId() != u.getUserId();
    }

    // ================================================================== actions

    public Result create(HttpServletRequest req, Student s) throws SQLException, IOException, ServletException {
        Doubt d = new Doubt();
        d.setClassId(s.getClassId());
        d.setStudentId(s.getUserId());
        d.setTitle(Validator.trim(req.getParameter("title")));
        d.setDescription(Validator.trim(req.getParameter("description")));
        Integer subjectId = Validator.toInt(req.getParameter("subjectId"));
        if (subjectId != null) d.setSubjectId(subjectId);

        if (subjectId == null) return new Result("Please choose the subject.", d);
        final int sid = subjectId;
        if (assignmentDAO.findSubjectsForClass(s.getClassId()).stream().noneMatch(x -> x.getSubjectId() == sid))
            return new Result("Please choose a subject taught in your class.", d);
        if (Validator.isBlank(d.getTitle())) return new Result("Please write your question in the title.", d);
        if (d.getTitle().length() > 200) return new Result("Title is too long (max 200 characters).", d);
        if (Validator.isBlank(d.getDescription())) return new Result("Please describe your doubt.", d);
        if (d.getDescription().length() > MAX_TEXT) return new Result("Description is too long (max 5000 characters).", d);

        Part file = req.getPart("file");
        String fileError = FileStorage.validate(file);
        if (fileError != null) return new Result(fileError, d);
        if (FileStorage.originalName(file) != null) {
            d.setFileName(FileStorage.originalName(file));
            d.setFileSize(file.getSize());
            d.setStoredName(FileStorage.save(file));
        }
        try {
            d.setDoubtId(dao.create(d));
        } catch (SQLException e) {
            FileStorage.delete(d.getStoredName());
            throw e;
        }

        // Tell the subject teacher (or the class teacher if no subject teacher is assigned)
        Doubt saved = dao.findById(d.getDoubtId(), s.getUserId());
        Integer teacher = assignmentDAO.findTeacherFor(saved.getClassId(), saved.getSubjectId());
        if (teacher != null) {
            notificationDAO.create(teacher, "New doubt in " + saved.getSubjectName() + " (" + saved.getClassName() + ") from "
                    + s.getName() + ": " + saved.getTitle(), "/doubts/view?id=" + saved.getDoubtId());
        }
        return new Result(null, saved);
    }

    public String reply(User u, int doubtId, String content) throws SQLException {
        Doubt d = dao.findById(doubtId, u.getUserId());
        if (d == null) return "Doubt not found.";
        if (!canParticipate(u, d)) return "Only students and teachers of this class can reply.";
        content = Validator.trim(content);
        if (Validator.isBlank(content)) return "Reply cannot be empty.";
        if (content.length() > MAX_TEXT) return "Reply is too long (max 5000 characters).";
        dao.addReply(doubtId, u.getUserId(), content);

        String who = u.getName() + (u.getRole() == Role.TEACHER ? " (Teacher)" : "");
        String link = "/doubts/view?id=" + doubtId;
        for (int id : dao.findFollowers(doubtId)) {
            if (id == u.getUserId()) continue;
            String msg = id == d.getStudentId()
                    ? who + " replied to your doubt: " + d.getTitle()
                    : who + " replied to a doubt you follow: " + d.getTitle();
            notificationDAO.create(id, msg, link);
        }
        return null;
    }

    public String accept(User u, int replyId) throws SQLException {
        DoubtReply r = dao.findReply(replyId);
        if (r == null) return "Reply not found.";
        Doubt d = dao.findById(r.getDoubtId(), u.getUserId());
        if (!canResolve(u, d)) return "Only the student who asked or a teacher of the class can accept an answer.";
        dao.acceptReply(d.getDoubtId(), replyId);
        if (r.getUserId() != u.getUserId())
            notificationDAO.create(r.getUserId(), "Your answer was accepted for the doubt: " + d.getTitle(),
                    "/doubts/view?id=" + d.getDoubtId());
        return null;
    }

    public String setResolved(User u, int doubtId, boolean resolved) throws SQLException {
        Doubt d = dao.findById(doubtId, u.getUserId());
        if (d == null) return "Doubt not found.";
        if (!canResolve(u, d)) return "Only the student who asked or a teacher of the class can change the status.";
        dao.setStatus(doubtId, resolved ? Doubt.RESOLVED : Doubt.OPEN);
        return null;
    }

    public String deleteDoubt(User u, int doubtId) throws SQLException {
        Doubt d = dao.findById(doubtId, u.getUserId());
        if (d == null) return "Doubt not found.";
        boolean ownWithoutAnswers = d.getStudentId() == u.getUserId()
                && dao.findReplies(doubtId).stream().allMatch(r -> r.getUserId() == u.getUserId());
        if (!ownWithoutAnswers && !canModerate(u, d))
            return "You can only delete your own doubt before others have replied.";
        dao.delete(doubtId);
        FileStorage.delete(d.getStoredName());
        return null;
    }

    /** Returns the doubt id on success (for redirect) or a negative value with error in [0]. */
    public String deleteReply(User u, int replyId, int[] doubtIdOut) throws SQLException {
        DoubtReply r = dao.findReply(replyId);
        if (r == null) return "Reply not found.";
        doubtIdOut[0] = r.getDoubtId();
        Doubt d = dao.findById(r.getDoubtId(), u.getUserId());
        if (r.getUserId() != u.getUserId() && !canModerate(u, d)) return "You cannot delete this reply.";
        dao.deleteReply(replyId);
        return null;
    }

    public String toggleMeToo(User u, int doubtId) throws SQLException {
        Doubt d = dao.findById(doubtId, u.getUserId());
        if (d == null) return "Doubt not found.";
        if (!canMeToo(u, d)) return "Only classmates can mark \"me too\" on someone else's doubt.";
        dao.toggleMeToo(doubtId, u.getUserId());
        return null;
    }

    public Doubt find(int id, User viewer) throws SQLException { return dao.findById(id, viewer.getUserId()); }
    public java.util.List<DoubtReply> replies(int doubtId) throws SQLException { return dao.findReplies(doubtId); }
    public Set<Integer> followers(int doubtId) throws SQLException { return dao.findFollowers(doubtId); }
}
