package com.scs.service;

import com.scs.dao.*;
import com.scs.model.*;
import com.scs.sms.SmsConfig;
import com.scs.sms.SmsDispatcher;
import com.scs.util.Validator;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * MODULE 7 - Remarks and Notification (synopsis 11.7).
 *  - Teachers record remarks for students of classes they teach (one student or several at once).
 *  - Remarks are stored against the student record and are visible to the student.
 *  - If "notify parent" is ticked, an SMS for the parent is queued in the outbox and sent in the
 *    background through the configured channel (parents do not need a login).
 */
public class RemarkService {

    public static final int MAX_LENGTH = 500;

    private final RemarkDAO remarkDAO = new RemarkDAO();
    private final ParentNotificationDAO outboxDAO = new ParentNotificationDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final UserDAO userDAO = new UserDAO();
    private final MasterDAO masterDAO = new MasterDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final String schoolName = new SmsConfig().schoolName();

    public static final class SaveResult {
        public String error;
        public int saved;
        public int queued;
        public int skipped;
    }

    public SaveResult create(User teacher, Integer classId, String[] studentIds, String type, Integer subjectId,
                             String content, boolean notifyParent) throws SQLException {
        SaveResult out = new SaveResult();
        if (teacher.getRole() != Role.TEACHER) { out.error = "Only teachers can record remarks."; return out; }
        if (classId == null || !assignmentDAO.hasClass(teacher.getUserId(), classId)) {
            out.error = "You can only write remarks for classes you teach."; return out;
        }
        if (studentIds == null || studentIds.length == 0) { out.error = "Please select at least one student."; return out; }
        if (!Remark.TYPES.containsKey(type)) { out.error = "Please choose the type of remark."; return out; }
        content = Validator.trim(content);
        if (Validator.isBlank(content)) { out.error = "Please write the remark."; return out; }
        if (content.length() > MAX_LENGTH) { out.error = "Remark is too long (max " + MAX_LENGTH + " characters)."; return out; }
        String subjectName = null;
        if (subjectId != null) {
            if (!assignmentDAO.teaches(teacher.getUserId(), classId, subjectId)) {
                out.error = "Please choose a subject you teach in this class."; return out;
            }
            for (Subject s : masterDAO.findSubjects()) if (s.getSubjectId() == subjectId) subjectName = s.getName();
        }

        List<Student> classStudents = userDAO.findStudentsByClass(classId);
        List<Remark> remarks = new ArrayList<>();
        List<ParentNotification> notes = new ArrayList<>();
        for (String sid : studentIds) {
            Integer id = Validator.toInt(sid);
            Student st = classStudents.stream().filter(s -> id != null && s.getUserId() == id).findFirst().orElse(null);
            if (st == null) { out.error = "One of the selected students is not in this class."; return out; }
            if (remarks.stream().anyMatch(r -> r.getStudentId() == st.getUserId())) continue;

            Remark r = new Remark();
            r.setStudentId(st.getUserId());
            r.setTeacherId(teacher.getUserId());
            r.setSubjectId(subjectId);
            r.setRemarkType(type);
            r.setContent(content);
            r.setNotifyParent(notifyParent);
            remarks.add(r);

            ParentNotification n = null;
            if (notifyParent) {
                n = new ParentNotification();
                n.setPhone(normalizePhone(st.getParentPhone()));
                n.setMessage(composeMessage(st, teacher, type, subjectName, content));
                if (n.getPhone() == null) {
                    n.setStatus("SKIPPED");
                    n.setProviderResponse("No valid parent phone number on record");
                    out.skipped++;
                } else {
                    n.setStatus("PENDING");
                    out.queued++;
                }
            }
            notes.add(n);
        }

        remarkDAO.saveAll(remarks, notes);
        out.saved = remarks.size();
        for (Remark r : remarks) {
            notificationDAO.create(r.getStudentId(), "New " + Remark.TYPES.get(type).toLowerCase() + " remark from "
                    + teacher.getName() + " in your diary.", "/remarks");
        }
        if (out.queued > 0) SmsDispatcher.triggerNow();
        return out;
    }

    /** Teachers may delete their own remark within 24 hours; the administrator any remark. */
    public String delete(User u, int remarkId) throws SQLException {
        Remark r = remarkDAO.findById(remarkId);
        if (r == null) return "Remark not found.";
        boolean own = u.getRole() == Role.TEACHER && r.getTeacherId() == u.getUserId() && r.isDeletable();
        if (!own && u.getRole() != Role.ADMIN) return "You can only delete your own remarks within 24 hours.";
        outboxDAO.skipPendingForRemark(remarkId);
        remarkDAO.delete(remarkId);
        return null;
    }

    // ------------------------------------------------------------------ helpers

    /** Indian mobile numbers -> +91XXXXXXXXXX; other international numbers kept with '+'; else null. */
    public static String normalizePhone(String raw) {
        if (raw == null) return null;
        boolean plus = raw.trim().startsWith("+");
        String d = raw.replaceAll("\\D", "");
        if (d.length() == 11 && d.startsWith("0")) d = d.substring(1);
        if (d.length() == 10 && d.matches("[6-9]\\d{9}")) return "+91" + d;
        if (d.length() == 12 && d.startsWith("91") && d.substring(2).matches("[6-9]\\d{9}")) return "+" + d;
        if (plus && d.length() >= 11 && d.length() <= 15) return "+" + d;
        return null;
    }

    private String composeMessage(Student st, User teacher, String type, String subjectName, String content) {
        String kind = "APPRECIATION".equals(type) ? "appreciation" : Remark.TYPES.get(type).toLowerCase() + " remark";
        String head = "Dear Parent, " + kind + " for " + st.getName() + " (" + st.getClassName() + ") from "
                + teacher.getName() + (subjectName == null ? "" : " [" + subjectName + "]") + ": ";
        String tail = " - " + schoolName;
        int room = 480 - head.length() - tail.length();
        String body = content.length() > room ? content.substring(0, Math.max(0, room - 3)) + "..." : content;
        return head + body + tail;
    }
}
