package com.scs.dao;

import com.scs.model.Grievance;
import com.scs.model.GrievanceUpdate;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.*;

/**
 * MODULE 5 - grievances and their timeline.
 * Anonymity is enforced in SQL: for anonymous grievances the student's name and class
 * are replaced by NULL in every query, so they never reach any page.
 */
public class GrievanceDAO {

    private static final String SELECT =
        "SELECT g.*, " +
        "  CASE WHEN g.is_anonymous THEN NULL ELSE u.name END AS student_name, " +
        "  CASE WHEN g.is_anonymous THEN NULL ELSE CONCAT(c.class_name,'-',c.section) END AS class_display " +
        "FROM grievances g " +
        "JOIN users u    ON u.user_id = g.student_id " +
        "JOIN students s ON s.student_id = g.student_id " +
        "JOIN classes c  ON c.class_id = s.class_id ";

    public int create(Grievance g) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO grievances(student_id,title,description,category,is_anonymous,file_name,stored_name,file_size) " +
                    "VALUES(?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, g.getStudentId());
                ps.setString(2, g.getTitle());
                ps.setString(3, g.getDescription());
                ps.setString(4, g.getCategory());
                ps.setBoolean(5, g.isAnonymous());
                ps.setString(6, g.getFileName());
                ps.setString(7, g.getStoredName());
                if (g.getStoredName() == null) ps.setNull(8, Types.BIGINT); else ps.setLong(8, g.getFileSize());
                ps.executeUpdate();
                int id;
                try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getInt(1); }
                insertUpdate(con, id, g.getStudentId(), null, "SUBMITTED", "Grievance submitted.");
                con.commit();
                return id;
            } catch (SQLException e) { con.rollback(); throw e; }
        }
    }

    public Grievance findById(int id) throws SQLException {
        List<Grievance> l = query(SELECT + "WHERE g.grievance_id = ?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    public List<Grievance> findByStudent(int studentId) throws SQLException {
        return query(SELECT + "WHERE g.student_id = ? ORDER BY g.submission_date DESC, g.grievance_id DESC", studentId);
    }

    /** Administrator list. Any filter may be null. Open grievances first, high priority first. */
    public List<Grievance> findAll(String status, String category, String priority, String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1");
        List<Object> p = new ArrayList<>();
        if ("OPEN".equals(status)) sql.append(" AND g.status IN ('SUBMITTED','UNDER_REVIEW','FORWARDED')");
        else if (status != null) { sql.append(" AND g.status = ?"); p.add(status); }
        if (category != null) { sql.append(" AND g.category = ?"); p.add(category); }
        if (priority != null) { sql.append(" AND g.priority = ?"); p.add(priority); }
        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append(" AND (g.title LIKE ? OR g.description LIKE ?)");
            p.add(like); p.add(like);
        }
        sql.append(" ORDER BY g.status IN ('RESOLVED','REJECTED','WITHDRAWN'), FIELD(g.priority,'HIGH','MEDIUM','LOW'), " +
                   "g.submission_date DESC");
        return query(sql.toString(), p.toArray());
    }

    public int countSubmittedSince(int studentId, Timestamp since) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COUNT(*) FROM grievances WHERE student_id = ? AND submission_date >= ?")) {
            ps.setInt(1, studentId);
            ps.setTimestamp(2, since);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public int countOpen() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COUNT(*) FROM grievances WHERE status IN ('SUBMITTED','UNDER_REVIEW','FORWARDED')");
             ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
    }

    /**
     * Administrator action: change status / priority / routing and record it in the timeline.
     * Returns the previous status.
     */
    public String adminUpdate(int id, String newStatus, String priority, String routedTo, String remark, int adminId)
            throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String old;
                try (PreparedStatement ps = con.prepareStatement("SELECT status FROM grievances WHERE grievance_id = ? FOR UPDATE")) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) { rs.next(); old = rs.getString(1); }
                }
                boolean closing = newStatus.equals("RESOLVED") || newStatus.equals("REJECTED");
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE grievances SET status=?, priority=?, routed_to=?, updated_at=CURRENT_TIMESTAMP, " +
                        "closed_at = " + (closing ? "COALESCE(closed_at, CURRENT_TIMESTAMP)" : "NULL") + " WHERE grievance_id=?")) {
                    ps.setString(1, newStatus);
                    ps.setString(2, priority);
                    ps.setString(3, routedTo);
                    ps.setInt(4, id);
                    ps.executeUpdate();
                }
                insertUpdate(con, id, adminId, old, newStatus, remark);
                con.commit();
                return old;
            } catch (SQLException e) { con.rollback(); throw e; }
        }
    }

    /** Student withdraws a grievance that is still waiting. */
    public boolean withdraw(int id, int studentId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            String old = null;
            try (PreparedStatement lock = con.prepareStatement(
                    "SELECT status FROM grievances WHERE grievance_id = ? AND student_id = ? FOR UPDATE")) {
                lock.setInt(1, id);
                lock.setInt(2, studentId);
                try (ResultSet rs = lock.executeQuery()) { if (rs.next()) old = rs.getString(1); }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE grievances SET status='WITHDRAWN', updated_at=CURRENT_TIMESTAMP, closed_at=CURRENT_TIMESTAMP " +
                    "WHERE grievance_id=? AND student_id=? AND status IN ('SUBMITTED','UNDER_REVIEW')")) {
                ps.setInt(1, id);
                ps.setInt(2, studentId);
                if (ps.executeUpdate() == 0) { con.rollback(); return false; }
                // record the real previous status (SUBMITTED or UNDER_REVIEW) in the timeline
                insertUpdate(con, id, studentId, old, "WITHDRAWN", "Withdrawn by the student.");
                con.commit();
                return true;
            } catch (SQLException e) { con.rollback(); throw e; }
        }
    }

    /** A comment without a status change (student follow-up or administrator note to the student). */
    public void addComment(int id, int userId, String remark) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            insertUpdate(con, id, userId, null, null, remark);
            try (PreparedStatement ps = con.prepareStatement("UPDATE grievances SET updated_at=CURRENT_TIMESTAMP WHERE grievance_id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
    }

    /** Timeline, oldest first. Student authors of anonymous grievances are shown as "Anonymous student". */
    public List<GrievanceUpdate> findUpdates(int grievanceId) throws SQLException {
        List<GrievanceUpdate> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT gu.*, u.role, " +
                     "  CASE WHEN g.is_anonymous AND u.role = 'STUDENT' THEN 'Anonymous student' " +
                     "       WHEN u.role = 'ADMIN' THEN CONCAT(u.name, ' (Administrator)') ELSE u.name END AS author " +
                     "FROM grievance_updates gu JOIN grievances g ON g.grievance_id = gu.grievance_id " +
                     "JOIN users u ON u.user_id = gu.user_id WHERE gu.grievance_id = ? ORDER BY gu.created_at, gu.update_id")) {
            ps.setInt(1, grievanceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GrievanceUpdate u = new GrievanceUpdate();
                    u.setUpdateId(rs.getInt("update_id"));
                    u.setGrievanceId(rs.getInt("grievance_id"));
                    u.setUserId(rs.getInt("user_id"));
                    u.setAuthorLabel(rs.getString("author"));
                    u.setByAdmin("ADMIN".equals(rs.getString("role")));
                    u.setOldStatus(rs.getString("old_status"));
                    u.setNewStatus(rs.getString("new_status"));
                    u.setRemark(rs.getString("remark"));
                    u.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(u);
                }
            }
        }
        return list;
    }

    // ------------------------------------------------------------------ report

    /** Rows: category -> (status -> count). */
    public Map<String, Map<String, Integer>> countByCategoryAndStatus() throws SQLException {
        Map<String, Map<String, Integer>> m = new LinkedHashMap<>();
        for (String cat : Grievance.CATEGORIES.keySet()) {
            Map<String, Integer> row = new LinkedHashMap<>();
            for (String st : Grievance.STATUSES.keySet()) row.put(st, 0);
            m.put(cat, row);
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT category, status, COUNT(*) FROM grievances GROUP BY category, status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.get(rs.getString(1)).put(rs.getString(2), rs.getInt(3));
        }
        return m;
    }

    /** Average days from submission to resolution (resolved grievances only), or null. */
    public Double averageResolutionDays() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT AVG(TIMESTAMPDIFF(HOUR, submission_date, closed_at)) / 24 FROM grievances WHERE status = 'RESOLVED'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            double v = rs.getDouble(1);
            return rs.wasNull() ? null : v;
        }
    }

    // ------------------------------------------------------------------ helpers

    private void insertUpdate(Connection con, int id, int userId, String oldStatus, String newStatus, String remark)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO grievance_updates(grievance_id,user_id,old_status,new_status,remark) VALUES(?,?,?,?,?)")) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            ps.setString(3, oldStatus);
            ps.setString(4, newStatus);
            ps.setString(5, remark);
            ps.executeUpdate();
        }
    }

    private List<Grievance> query(String sql, Object... params) throws SQLException {
        List<Grievance> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Grievance g = new Grievance();
                    g.setGrievanceId(rs.getInt("grievance_id"));
                    g.setStudentId(rs.getInt("student_id"));
                    g.setStudentName(rs.getString("student_name"));
                    g.setClassName(rs.getString("class_display"));
                    g.setTitle(rs.getString("title"));
                    g.setDescription(rs.getString("description"));
                    g.setCategory(rs.getString("category"));
                    g.setAnonymous(rs.getBoolean("is_anonymous"));
                    g.setStatus(rs.getString("status"));
                    g.setPriority(rs.getString("priority"));
                    g.setRoutedTo(rs.getString("routed_to"));
                    g.setFileName(rs.getString("file_name"));
                    g.setStoredName(rs.getString("stored_name"));
                    g.setFileSize(rs.getLong("file_size"));
                    g.setSubmissionDate(rs.getTimestamp("submission_date"));
                    g.setUpdatedAt(rs.getTimestamp("updated_at"));
                    g.setClosedAt(rs.getTimestamp("closed_at"));
                    list.add(g);
                }
            }
        }
        return list;
    }
}
