package com.scs.service;

import com.scs.dao.GrievanceDAO;
import com.scs.dao.NotificationDAO;
import com.scs.model.*;
import com.scs.util.FileStorage;
import com.scs.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Set;

/**
 * MODULE 5 - Grievance Redressal rules (synopsis 11.5).
 *  - Students submit grievances (title, description, category, optional anonymity, optional photo).
 *  - Grievances are routed to the administrator, who reviews, forwards to an authority and updates the status.
 *  - Every update is recorded in a timeline visible to the student; the student is notified.
 *  - Teachers cannot submit or view grievances. Anonymous identities are never displayed.
 */
public class GrievanceService {

    public static final int MAX_PER_DAY = 5;
    private static final Set<String> ADMIN_STATUSES = Set.of("UNDER_REVIEW", "FORWARDED", "RESOLVED", "REJECTED");
    private static final Set<String> PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH");

    private final GrievanceDAO dao = new GrievanceDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public static final class Result {
        public final String error;
        public final Grievance grievance;
        Result(String error, Grievance g) { this.error = error; this.grievance = g; }
    }

    public boolean canView(User u, Grievance g) {
        return u.getRole() == Role.ADMIN || (u.getRole() == Role.STUDENT && g.getStudentId() == u.getUserId());
    }

    public Result submit(HttpServletRequest req, Student s) throws SQLException, IOException, ServletException {
        Grievance g = new Grievance();
        g.setStudentId(s.getUserId());
        g.setTitle(Validator.trim(req.getParameter("title")));
        g.setDescription(Validator.trim(req.getParameter("description")));
        g.setCategory(req.getParameter("category"));
        g.setAnonymous("on".equals(req.getParameter("anonymous")));

        if (Validator.isBlank(g.getTitle())) return new Result("Please give your grievance a title.", g);
        if (g.getTitle().length() > 200) return new Result("Title is too long (max 200 characters).", g);
        if (Validator.isBlank(g.getDescription())) return new Result("Please describe the problem.", g);
        if (g.getDescription().length() > 5000) return new Result("Description is too long (max 5000 characters).", g);
        if (!Grievance.CATEGORIES.containsKey(g.getCategory())) return new Result("Please choose a category.", g);
        Timestamp dayAgo = new Timestamp(System.currentTimeMillis() - 24L * 60 * 60 * 1000);
        if (dao.countSubmittedSince(s.getUserId(), dayAgo) >= MAX_PER_DAY)
            return new Result("You can submit at most " + MAX_PER_DAY + " grievances in 24 hours.", g);

        Part file = req.getPart("file");
        String fileError = FileStorage.validate(file);
        if (fileError != null) return new Result(fileError, g);
        if (FileStorage.originalName(file) != null) {
            g.setFileName(FileStorage.originalName(file));
            g.setFileSize(file.getSize());
            g.setStoredName(FileStorage.save(file));
        }
        try {
            g.setGrievanceId(dao.create(g));
        } catch (SQLException e) {
            FileStorage.delete(g.getStoredName());
            throw e;
        }
        // Route to the administrator(s). The message never contains the student's identity.
        notificationDAO.notifyRole("ADMIN", "New grievance " + g.getReference() + " (" + g.getCategoryLabel() + "): " + g.getTitle(),
                "/grievances/view?id=" + g.getGrievanceId());
        return new Result(null, g);
    }

    /** Administrator: change status / priority / routing with a remark for the student. */
    public String adminUpdate(User admin, int id, String status, String priority, String routedTo, String remark)
            throws SQLException {
        if (admin.getRole() != Role.ADMIN) return "Only the administrator can update grievances.";
        Grievance g = dao.findById(id);
        if (g == null) return "Grievance not found.";
        if ("WITHDRAWN".equals(g.getStatus())) return "This grievance was withdrawn by the student.";
        if (status == null || !ADMIN_STATUSES.contains(status)) return "Please choose a valid status.";
        if (priority == null || !PRIORITIES.contains(priority)) return "Please choose a valid priority.";
        routedTo = Validator.trim(routedTo);
        if (Validator.isBlank(routedTo)) routedTo = null;
        if (routedTo != null && !Grievance.AUTHORITIES.contains(routedTo)) return "Please choose an authority from the list.";
        if ("FORWARDED".equals(status) && routedTo == null) return "Please choose the authority the grievance is forwarded to.";
        remark = Validator.trim(remark);
        if (remark != null && remark.length() > 2000) return "Remark is too long (max 2000 characters).";
        boolean statusChanged = !status.equals(g.getStatus());
        if ((status.equals("RESOLVED") || status.equals("REJECTED") || (status.equals("FORWARDED") && statusChanged))
                && Validator.isBlank(remark))
            return "Please add a remark for the student explaining the action taken.";
        boolean otherChanged = !priority.equals(g.getPriority()) || !java.util.Objects.equals(routedTo, g.getRoutedTo());
        if (!statusChanged && !otherChanged && Validator.isBlank(remark)) return "Nothing to update.";

        dao.adminUpdate(id, status, priority, routedTo, Validator.isBlank(remark) ? null : remark, admin.getUserId());
        if (statusChanged || !Validator.isBlank(remark)) {
            String label = Grievance.STATUSES.get(status);
            String msg = "Your grievance " + g.getReference() + " (" + g.getTitle() + ") is now " + label
                    + ("FORWARDED".equals(status) ? " to " + routedTo : "")
                    + (Validator.isBlank(remark) ? "." : ": " + remark);
            notificationDAO.create(g.getStudentId(), msg, "/grievances/view?id=" + id);
        }
        return null;
    }

    /** Student follow-up, or administrator message to the student. */
    public String comment(User u, int id, String remark) throws SQLException {
        Grievance g = dao.findById(id);
        if (g == null || !canView(u, g)) return "Grievance not found.";
        remark = Validator.trim(remark);
        if (Validator.isBlank(remark)) return "Comment cannot be empty.";
        if (remark.length() > 2000) return "Comment is too long (max 2000 characters).";
        if (u.getRole() == Role.STUDENT && g.isClosed()) return "This grievance is closed; please submit a new one if needed.";
        dao.addComment(id, u.getUserId(), remark);
        String link = "/grievances/view?id=" + id;
        if (u.getRole() == Role.STUDENT) {
            notificationDAO.notifyRole("ADMIN", "Follow-up on grievance " + g.getReference() + ": " + g.getTitle(), link);
        } else {
            notificationDAO.create(g.getStudentId(), "Message from the administrator on your grievance "
                    + g.getReference() + ": " + remark, link);
        }
        return null;
    }

    public String withdraw(User u, int id) throws SQLException {
        if (!(u instanceof Student)) return "Only the student who submitted it can withdraw a grievance.";
        Grievance g = dao.findById(id);
        if (g == null || g.getStudentId() != u.getUserId()) return "Grievance not found.";
        if (!dao.withdraw(id, u.getUserId())) return "Only grievances that are submitted or under review can be withdrawn.";
        return null;
    }
}
