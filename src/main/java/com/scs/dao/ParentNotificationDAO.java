package com.scs.dao;

import com.scs.model.ParentNotification;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** MODULE 7 - outbox of SMS messages to parents. */
public class ParentNotificationDAO {

    public static final int MAX_ATTEMPTS = 3;

    private static final String SELECT =
        "SELECT pn.*, u.name AS student_name, CONCAT(c.class_name,'-',c.section) AS class_display " +
        "FROM parent_notifications pn JOIN users u ON u.user_id = pn.student_id " +
        "JOIN students s ON s.student_id = pn.student_id JOIN classes c ON c.class_id = s.class_id ";

    public List<ParentNotification> findAll(String status, int limit) throws SQLException {
        String sql = SELECT + (status == null ? "" : "WHERE pn.status = ? ") + "ORDER BY pn.notification_id DESC LIMIT ?";
        return status == null ? query(sql, limit) : query(sql, status, limit);
    }

    public ParentNotification findById(int id) throws SQLException {
        List<ParentNotification> l = query(SELECT + "WHERE pn.notification_id = ?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    /**
     * Claims up to `limit` messages that are due: PENDING -> SENDING (attempts + 1).
     * The conditional UPDATE makes sure a message is never sent twice.
     */
    public List<ParentNotification> claimDue(int limit) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT notification_id FROM parent_notifications WHERE status = 'PENDING' AND next_attempt_at <= CURRENT_TIMESTAMP " +
                    "ORDER BY notification_id LIMIT ?")) {
                ps.setInt(1, limit);
                try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt(1)); }
            }
            List<Integer> claimed = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE parent_notifications SET status = 'SENDING', attempts = attempts + 1 WHERE notification_id = ? AND status = 'PENDING'")) {
                for (int id : ids) {
                    ps.setInt(1, id);
                    if (ps.executeUpdate() == 1) claimed.add(id);
                }
            }
            List<ParentNotification> out = new ArrayList<>();
            for (int id : claimed) out.add(findById(id));
            return out;
        }
    }

    public void markSent(int id, boolean simulated, String response) throws SQLException {
        update("UPDATE parent_notifications SET status='SENT', simulated=?, provider_response=?, sent_at=CURRENT_TIMESTAMP " +
               "WHERE notification_id=?", simulated, response, id);
    }

    /** After a failed attempt: retry later (1 min, then 5 min) or give up after MAX_ATTEMPTS. */
    public void markFailedAttempt(int id, int attempts, String response) throws SQLException {
        if (attempts >= MAX_ATTEMPTS) {
            update("UPDATE parent_notifications SET status='FAILED', provider_response=? WHERE notification_id=?", response, id);
        } else {
            int minutes = attempts == 1 ? 1 : 5;
            update("UPDATE parent_notifications SET status='PENDING', provider_response=?, " +
                   "next_attempt_at = TIMESTAMPADD(MINUTE, ?, CURRENT_TIMESTAMP) WHERE notification_id=?", response, minutes, id);
        }
    }

    /** Administrator: put a failed message back in the queue. */
    public boolean retry(int id) throws SQLException {
        return update("UPDATE parent_notifications SET status='PENDING', attempts=0, next_attempt_at=CURRENT_TIMESTAMP " +
                      "WHERE notification_id=? AND status='FAILED'", id) == 1;
    }

    public int retryAllFailed() throws SQLException {
        return update("UPDATE parent_notifications SET status='PENDING', attempts=0, next_attempt_at=CURRENT_TIMESTAMP WHERE status='FAILED'");
    }

    /** On start-up: messages left in SENDING by a crash/restart go back to the queue. */
    public int resetStuck() throws SQLException {
        return update("UPDATE parent_notifications SET status='PENDING' WHERE status='SENDING'");
    }

    /** When a remark is deleted, don't send its pending SMS. */
    public void skipPendingForRemark(int remarkId) throws SQLException {
        update("UPDATE parent_notifications SET status='SKIPPED', provider_response='Remark deleted before sending' " +
               "WHERE remark_id=? AND status='PENDING'", remarkId);
    }

    public int countByStatus(String status) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM parent_notifications WHERE status = ?")) {
            ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    private List<ParentNotification> query(String sql, Object... params) throws SQLException {
        List<ParentNotification> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ParentNotification n = new ParentNotification();
                    n.setNotificationId(rs.getInt("notification_id"));
                    int rid = rs.getInt("remark_id");
                    n.setRemarkId(rs.wasNull() ? null : rid);
                    n.setStudentId(rs.getInt("student_id"));
                    n.setStudentName(rs.getString("student_name"));
                    n.setClassName(rs.getString("class_display"));
                    n.setPhone(rs.getString("phone"));
                    n.setMessage(rs.getString("message"));
                    n.setStatus(rs.getString("status"));
                    n.setSimulated(rs.getBoolean("simulated"));
                    n.setAttempts(rs.getInt("attempts"));
                    n.setProviderResponse(rs.getString("provider_response"));
                    n.setCreatedAt(rs.getTimestamp("created_at"));
                    n.setSentAt(rs.getTimestamp("sent_at"));
                    list.add(n);
                }
            }
        }
        return list;
    }

    private int update(String sql, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            return ps.executeUpdate();
        }
    }
}
