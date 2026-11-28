package com.scs.dao;

import com.scs.model.ParentNotification;
import com.scs.model.Remark;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** MODULE 7 - remarks (digital school diary). */
public class RemarkDAO {

    private static final String SELECT =
        "SELECT r.*, su.name AS student_name, st.roll_number, CONCAT(c.class_name,'-',c.section) AS class_display, " +
        "  tu.name AS teacher_name, s.name AS subject_name, " +
        "  (SELECT pn.status FROM parent_notifications pn WHERE pn.remark_id = r.remark_id ORDER BY pn.notification_id DESC LIMIT 1) AS sms_status, " +
        "  (SELECT pn.simulated FROM parent_notifications pn WHERE pn.remark_id = r.remark_id ORDER BY pn.notification_id DESC LIMIT 1) AS sms_simulated " +
        "FROM remarks r " +
        "JOIN users su    ON su.user_id = r.student_id " +
        "JOIN students st ON st.student_id = r.student_id " +
        "JOIN classes c   ON c.class_id = st.class_id " +
        "JOIN users tu    ON tu.user_id = r.teacher_id " +
        "LEFT JOIN subjects s ON s.subject_id = r.subject_id ";
    private static final String NEWEST = " ORDER BY r.created_at DESC, r.remark_id DESC";

    /**
     * Saves remarks and their parent notifications in ONE transaction.
     * notes.get(i) belongs to remarks.get(i) and may be null (parent not notified).
     */
    public void saveAll(List<Remark> remarks, List<ParentNotification> notes) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement pr = con.prepareStatement(
                         "INSERT INTO remarks(student_id,teacher_id,subject_id,remark_type,content,notify_parent) VALUES(?,?,?,?,?,?)",
                         Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement pn = con.prepareStatement(
                         "INSERT INTO parent_notifications(remark_id,student_id,phone,message,status,provider_response) VALUES(?,?,?,?,?,?)")) {
                for (int i = 0; i < remarks.size(); i++) {
                    Remark r = remarks.get(i);
                    pr.setInt(1, r.getStudentId());
                    pr.setInt(2, r.getTeacherId());
                    UserDAO.setNullableInt(pr, 3, r.getSubjectId());
                    pr.setString(4, r.getRemarkType());
                    pr.setString(5, r.getContent());
                    pr.setBoolean(6, r.isNotifyParent());
                    pr.executeUpdate();
                    try (ResultSet k = pr.getGeneratedKeys()) { k.next(); r.setRemarkId(k.getInt(1)); }
                    ParentNotification n = notes.get(i);
                    if (n != null) {
                        pn.setInt(1, r.getRemarkId());
                        pn.setInt(2, r.getStudentId());
                        pn.setString(3, n.getPhone());
                        pn.setString(4, n.getMessage());
                        pn.setString(5, n.getStatus());
                        pn.setString(6, n.getProviderResponse());
                        pn.executeUpdate();
                    }
                }
                con.commit();
            } catch (SQLException e) { con.rollback(); throw e; }
        }
    }

    public Remark findById(int id) throws SQLException {
        List<Remark> l = query(SELECT + "WHERE r.remark_id = ?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    public List<Remark> findForStudent(int studentId) throws SQLException {
        return query(SELECT + "WHERE r.student_id = ?" + NEWEST, studentId);
    }

    /** Teacher: remarks they wrote + remarks on students of classes where they are class teacher. */
    public List<Remark> findForTeacher(int teacherId, Integer classId) throws SQLException {
        String sql = SELECT + "WHERE (r.teacher_id = ? OR c.teacher_id = ?)" + (classId == null ? "" : " AND st.class_id = ?") + NEWEST + " LIMIT 300";
        return classId == null ? query(sql, teacherId, teacherId) : query(sql, teacherId, teacherId, classId);
    }

    /** Administrator: all remarks with optional class / type filters. */
    public List<Remark> findAll(Integer classId, String type) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1");
        List<Object> p = new ArrayList<>();
        if (classId != null) { sql.append(" AND st.class_id = ?"); p.add(classId); }
        if (type != null)    { sql.append(" AND r.remark_type = ?"); p.add(type); }
        sql.append(NEWEST).append(" LIMIT 300");
        return query(sql.toString(), p.toArray());
    }

    public int countUnseen(int studentId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM remarks WHERE student_id = ? AND seen_at IS NULL")) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public void markSeen(int studentId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE remarks SET seen_at = CURRENT_TIMESTAMP WHERE student_id = ? AND seen_at IS NULL")) {
            ps.setInt(1, studentId);
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM remarks WHERE remark_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private List<Remark> query(String sql, Object... params) throws SQLException {
        List<Remark> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Remark r = new Remark();
                    r.setRemarkId(rs.getInt("remark_id"));
                    r.setStudentId(rs.getInt("student_id"));
                    r.setStudentName(rs.getString("student_name"));
                    r.setRollNumber(rs.getString("roll_number"));
                    r.setClassName(rs.getString("class_display"));
                    r.setTeacherId(rs.getInt("teacher_id"));
                    r.setTeacherName(rs.getString("teacher_name"));
                    int sub = rs.getInt("subject_id");
                    r.setSubjectId(rs.wasNull() ? null : sub);
                    r.setSubjectName(rs.getString("subject_name"));
                    r.setRemarkType(rs.getString("remark_type"));
                    r.setContent(rs.getString("content"));
                    r.setNotifyParent(rs.getBoolean("notify_parent"));
                    r.setCreatedAt(rs.getTimestamp("created_at"));
                    r.setSeenAt(rs.getTimestamp("seen_at"));
                    r.setSmsStatus(rs.getString("sms_status"));
                    r.setSmsSimulated(rs.getBoolean("sms_simulated"));
                    list.add(r);
                }
            }
        }
        return list;
    }
}
