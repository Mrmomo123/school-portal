package com.scs.service;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.NoticeDAO;
import com.scs.dao.NotificationDAO;
import com.scs.model.*;
import com.scs.util.AppClock;
import com.scs.util.FileStorage;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * MODULE 3 - Notice rules.
 *  - Administrator: school-wide or class-level notices for any class.
 *  - Teacher: class-level (optionally subject-related) notices for classes they teach.
 *  - Students only see school-wide notices and notices of their own class, until expiry.
 *  - Authors (and the administrator) can edit / delete.
 */
public class NoticeService {

    private final NoticeDAO dao = new NoticeDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public static final class SaveResult {
        public final String error;
        public final Notice notice;
        SaveResult(String error, Notice notice) { this.error = error; this.notice = notice; }
    }

    /** Notices relevant to the user (category may be null; limit 0 = all). */
    public List<Notice> listFor(User u, String category, int limit) throws SQLException {
        if (category != null && !Notice.CATEGORIES.containsKey(category)) category = null;
        switch (u.getRole()) {
            case ADMIN:   return dao.findAll(category, limit);
            case TEACHER: return dao.findForTeacher(u.getUserId(), category, limit);
            default:      return dao.findForStudent(((Student) u).getClassId(), category, limit);
        }
    }

    public boolean canView(User u, Notice n) throws SQLException {
        if (u.getRole() == Role.ADMIN || n.getPostedBy() == u.getUserId() || n.isSchoolWide()) return true;
        if (u.getRole() == Role.TEACHER) return dao.teacherHasClass(u.getUserId(), n.getClassId());
        return n.getClassId() != null && n.getClassId() == ((Student) u).getClassId();
    }

    public boolean canEdit(User u, Notice n) {
        return u.getRole() == Role.ADMIN || (u.getRole() == Role.TEACHER && n.getPostedBy() == u.getUserId());
    }

    public SaveResult save(HttpServletRequest req, User u) throws SQLException, IOException, ServletException {
        if (u.getRole() == Role.STUDENT) return new SaveResult("Students cannot post notices.", null);

        Integer id = Validator.toInt(req.getParameter("id"));
        Notice existing = null;
        if (id != null) {
            existing = dao.findById(id);
            if (existing == null || !canEdit(u, existing)) return new SaveResult("You cannot edit this notice.", null);
        }

        Notice n = new Notice();
        if (existing != null) {
            n.setNoticeId(existing.getNoticeId());
            n.setPostedBy(existing.getPostedBy());
            n.setFileName(existing.getFileName());
            n.setStoredName(existing.getStoredName());
            n.setFileSize(existing.getFileSize());
        } else {
            n.setPostedBy(u.getUserId());
        }
        n.setTitle(Validator.trim(req.getParameter("title")));
        n.setContent(Validator.trim(req.getParameter("content")));
        n.setCategory(req.getParameter("category"));
        n.setScope(u.getRole() == Role.ADMIN ? req.getParameter("scope") : Notice.CLASS);
        n.setPinned("on".equals(req.getParameter("pinned")));
        if (Notice.CLASS.equals(n.getScope())) {
            n.setClassId(Validator.toInt(req.getParameter("classId")));
            n.setSubjectId(Validator.toInt(req.getParameter("subjectId")));
        }
        String expiry = Validator.trim(req.getParameter("expiryDate"));

        // ---- validation
        if (Validator.isBlank(n.getTitle())) return new SaveResult("Title is required.", n);
        if (n.getTitle().length() > 200) return new SaveResult("Title is too long (max 200 characters).", n);
        if (Validator.isBlank(n.getContent())) return new SaveResult("Notice text is required.", n);
        if (!Notice.CATEGORIES.containsKey(n.getCategory())) return new SaveResult("Please choose a category.", n);
        if (!Notice.SCHOOL.equals(n.getScope()) && !Notice.CLASS.equals(n.getScope()))
            return new SaveResult("Please choose who the notice is for.", n);
        if (Notice.CLASS.equals(n.getScope())) {
            if (n.getClassId() == null) return new SaveResult("Please choose the class.", n);
            if (u.getRole() == Role.TEACHER && !dao.teacherHasClass(u.getUserId(), n.getClassId()))
                return new SaveResult("You can only post notices for classes you teach.", n);
            if (n.getSubjectId() != null && assignmentDAO.findTeacherFor(n.getClassId(), n.getSubjectId()) == null)
                return new SaveResult("That subject is not taught in the selected class.", n);
        }
        if (!Validator.isBlank(expiry)) {
            try {
                LocalDate d = LocalDate.parse(expiry);
                if (d.isBefore(AppClock.today())) return new SaveResult("Expiry date cannot be in the past.", n);
                n.setExpiryDate(Date.valueOf(d));
            } catch (DateTimeParseException e) {
                return new SaveResult("Expiry date is not valid.", n);
            }
        }

        // ---- attachment (optional): new file replaces old; checkbox removes it
        Part file = req.getPart("file");
        String fileError = FileStorage.validate(file);
        if (fileError != null) return new SaveResult(fileError, n);
        String oldStored = n.getStoredName();
        boolean removeOld = false;
        if (FileStorage.originalName(file) != null) {
            n.setFileName(FileStorage.originalName(file));
            n.setFileSize(file.getSize());
            n.setStoredName(FileStorage.save(file));
            removeOld = oldStored != null;
        } else if ("on".equals(req.getParameter("removeFile")) && oldStored != null) {
            n.setFileName(null);
            n.setStoredName(null);
            n.setFileSize(0);
            removeOld = true;
        }

        try {
            if (existing == null) n.setNoticeId(dao.create(n));
            else dao.update(n);
        } catch (SQLException e) {
            if (n.getStoredName() != null && !n.getStoredName().equals(oldStored)) FileStorage.delete(n.getStoredName());
            throw e;
        }
        if (removeOld) FileStorage.delete(oldStored);

        if (existing == null) {
            String msg = "New notice" + (n.isSchoolWide() ? "" : " for your class") + ": " + n.getTitle();
            String link = "/notices/view?id=" + n.getNoticeId();
            if (n.isSchoolWide()) notificationDAO.notifyAllStudentsAndTeachers(msg, link, u.getUserId());
            else notificationDAO.notifyClassStudents(n.getClassId(), msg, link, u.getUserId());
        }
        return new SaveResult(null, n);
    }

    public String delete(User u, int id) throws SQLException {
        Notice n = dao.findById(id);
        if (n == null) return "Notice not found.";
        if (!canEdit(u, n)) return "You cannot delete this notice.";
        dao.delete(id);
        FileStorage.delete(n.getStoredName());
        return null;
    }

    public Notice find(int id) throws SQLException { return dao.findById(id); }
}
