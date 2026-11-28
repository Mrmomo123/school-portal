package com.scs.dao;

import com.scs.model.Notice;
import com.scs.util.AppClock;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** MODULE 3 - notices. Each list method returns only the notices relevant to that user. */
public class NoticeDAO {

    private static final String SELECT =
        "SELECT n.*, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name, " +
        "       u.name AS author_name, u.role AS author_role, " +
        "       (n.expiry_date IS NOT NULL AND n.expiry_date < ?) AS is_expired " +
        "FROM notices n " +
        "LEFT JOIN classes c  ON c.class_id = n.class_id " +
        "LEFT JOIN subjects s ON s.subject_id = n.subject_id " +
        "JOIN users u ON u.user_id = n.posted_by ";
    private static final String ORDER = " ORDER BY n.pinned DESC, n.posted_date DESC, n.notice_id DESC";
    private static final String NOT_EXPIRED = " (n.expiry_date IS NULL OR n.expiry_date >= ?) ";
    private static final String TEACHER_CLASSES =
        "(SELECT class_id FROM teacher_assignments WHERE teacher_id = ? UNION SELECT class_id FROM classes WHERE teacher_id = ?)";

    /** Student: school-wide notices + notices of own class, not expired. */
    public List<Notice> findForStudent(int classId, String category, int limit) throws SQLException {
        Date today = today();
        StringBuilder sql = new StringBuilder(SELECT)
                .append("WHERE (n.scope = 'SCHOOL' OR n.class_id = ?) AND").append(NOT_EXPIRED);
        List<Object> p = new ArrayList<>(List.of(today, classId, today));
        return run(sql, p, category, limit);
    }

    /** Teacher: school-wide + classes the teacher teaches (not expired), plus everything they posted. */
    public List<Notice> findForTeacher(int teacherId, String category, int limit) throws SQLException {
        Date today = today();
        StringBuilder sql = new StringBuilder(SELECT)
                .append("WHERE (n.posted_by = ? OR ((n.scope = 'SCHOOL' OR n.class_id IN ").append(TEACHER_CLASSES)
                .append(") AND").append(NOT_EXPIRED).append("))");
        List<Object> p = new ArrayList<>(List.of(today, teacherId, teacherId, teacherId, today));
        return run(sql, p, category, limit);
    }

    /** Administrator: every notice, including expired ones. */
    public List<Notice> findAll(String category, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1");
        List<Object> p = new ArrayList<>(List.of(today()));
        return run(sql, p, category, limit);
    }

    public Notice findById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE n.notice_id = ?");
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            ps.setDate(1, today());
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    /** True if the teacher teaches in, or is class teacher of, the class. */
    public boolean teacherHasClass(int teacherId, int classId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM DUAL WHERE ? IN " + TEACHER_CLASSES)) {
            ps.setInt(1, classId);
            ps.setInt(2, teacherId);
            ps.setInt(3, teacherId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public int create(Notice n) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO notices(title,content,category,scope,class_id,subject_id,pinned,expiry_date," +
                     "file_name,stored_name,file_size,posted_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, n);
            ps.setInt(12, n.getPostedBy());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    public void update(Notice n) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE notices SET title=?,content=?,category=?,scope=?,class_id=?,subject_id=?,pinned=?,expiry_date=?," +
                     "file_name=?,stored_name=?,file_size=?,updated_at=CURRENT_TIMESTAMP WHERE notice_id=?")) {
            fill(ps, n);
            ps.setInt(12, n.getNoticeId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM notices WHERE notice_id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public int countActive() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COUNT(*) FROM notices n WHERE" + NOT_EXPIRED)) {
            ps.setDate(1, today());
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Date today() { return Date.valueOf(AppClock.today()); }

    private List<Notice> run(StringBuilder sql, List<Object> params, String category, int limit) throws SQLException {
        if (category != null) { sql.append(" AND n.category = ?"); params.add(category); }
        sql.append(ORDER);
        if (limit > 0) { sql.append(" LIMIT ?"); params.add(limit); }
        List<Notice> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    private void fill(PreparedStatement ps, Notice n) throws SQLException {
        ps.setString(1, n.getTitle());
        ps.setString(2, n.getContent());
        ps.setString(3, n.getCategory());
        ps.setString(4, n.getScope());
        UserDAO.setNullableInt(ps, 5, n.getClassId());
        UserDAO.setNullableInt(ps, 6, n.getSubjectId());
        ps.setBoolean(7, n.isPinned());
        ps.setDate(8, n.getExpiryDate());
        ps.setString(9, n.getFileName());
        ps.setString(10, n.getStoredName());
        if (n.getStoredName() == null) ps.setNull(11, Types.BIGINT); else ps.setLong(11, n.getFileSize());
    }

    private Notice map(ResultSet rs) throws SQLException {
        Notice n = new Notice();
        n.setNoticeId(rs.getInt("notice_id"));
        n.setTitle(rs.getString("title"));
        n.setContent(rs.getString("content"));
        n.setCategory(rs.getString("category"));
        n.setScope(rs.getString("scope"));
        int c = rs.getInt("class_id");
        n.setClassId(rs.wasNull() ? null : c);
        n.setClassName(rs.getString("class_display"));
        int s = rs.getInt("subject_id");
        n.setSubjectId(rs.wasNull() ? null : s);
        n.setSubjectName(rs.getString("subject_name"));
        n.setPinned(rs.getBoolean("pinned"));
        n.setExpiryDate(rs.getDate("expiry_date"));
        n.setFileName(rs.getString("file_name"));
        n.setStoredName(rs.getString("stored_name"));
        n.setFileSize(rs.getLong("file_size"));
        n.setPostedBy(rs.getInt("posted_by"));
        n.setPostedByName(rs.getString("author_name"));
        n.setPostedByRole(rs.getString("author_role"));
        n.setPostedDate(rs.getTimestamp("posted_date"));
        n.setUpdatedAt(rs.getTimestamp("updated_at"));
        n.setExpired(rs.getBoolean("is_expired"));
        return n;
    }
}
