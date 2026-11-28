package com.scs.dao;

import com.scs.model.Notification;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public void create(int userId, String message, String link) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO notifications(user_id,message,link) VALUES(?,?,?)")) {
            ps.setInt(1, userId);
            ps.setString(2, message.length() > 500 ? message.substring(0, 500) : message);
            ps.setString(3, link);
            ps.executeUpdate();
        }
    }

    /** Notify every active student of a class (optionally skipping one user). */
    public void notifyClassStudents(int classId, String message, String link, int excludeUserId) throws SQLException {
        bulk("INSERT INTO notifications(user_id,message,link) " +
             "SELECT u.user_id, ?, ? FROM users u JOIN students s ON s.student_id = u.user_id " +
             "WHERE s.class_id = ? AND u.active = TRUE AND u.user_id <> ?", message, link, classId, excludeUserId);
    }

    /** Notify every active student and teacher (school-wide announcements). */
    public void notifyAllStudentsAndTeachers(String message, String link, int excludeUserId) throws SQLException {
        bulk("INSERT INTO notifications(user_id,message,link) " +
             "SELECT user_id, ?, ? FROM users WHERE role IN ('STUDENT','TEACHER') AND active = TRUE AND user_id <> ?",
             message, link, excludeUserId);
    }

    /** Notify every active user with a role (e.g. all administrators). */
    public void notifyRole(String role, String message, String link) throws SQLException {
        bulk("INSERT INTO notifications(user_id,message,link) SELECT user_id, ?, ? FROM users WHERE role = ? AND active = TRUE",
             message, link, role);
    }

    private void bulk(String sql, String message, String link, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, message.length() > 500 ? message.substring(0, 500) : message);
            ps.setString(2, link);
            for (int i = 0; i < params.length; i++) ps.setObject(i + 3, params[i]);
            ps.executeUpdate();
        }
    }

    public int countUnread(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COUNT(*) FROM notifications WHERE user_id=? AND is_read=FALSE")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public List<Notification> findRecent(int userId, int limit) throws SQLException {
        List<Notification> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC, notification_id DESC LIMIT ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getInt("notification_id"));
                    n.setUserId(rs.getInt("user_id"));
                    n.setMessage(rs.getString("message"));
                    n.setLink(rs.getString("link"));
                    n.setRead(rs.getBoolean("is_read"));
                    n.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(n);
                }
            }
        }
        return list;
    }

    public void markAllRead(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE notifications SET is_read=TRUE WHERE user_id=? AND is_read=FALSE")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
