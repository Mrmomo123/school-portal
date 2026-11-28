package com.scs.dao;

import com.scs.model.Note;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** MODULE 2 - data access for academic notes. */
public class NoteDAO {

    private static final String SELECT =
        "SELECT n.*, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name, " +
        "       up.name AS uploader_name, up.role AS uploader_role, rv.name AS reviewer_name " +
        "FROM notes n " +
        "JOIN classes c   ON c.class_id = n.class_id " +
        "JOIN subjects s  ON s.subject_id = n.subject_id " +
        "JOIN users up    ON up.user_id = n.uploaded_by " +
        "LEFT JOIN users rv ON rv.user_id = n.reviewed_by ";
    private static final String NEWEST = " ORDER BY n.upload_date DESC, n.note_id DESC";

    /** Condition: teacher (?) is the subject teacher of the note, or the class teacher. */
    private static final String TEACHER_SCOPE =
        "(EXISTS (SELECT 1 FROM teacher_assignments ta WHERE ta.teacher_id = ? " +
        "         AND ta.class_id = n.class_id AND ta.subject_id = n.subject_id) " +
        " OR c.teacher_id = ?)";

    public int create(Note n) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO notes(class_id,subject_id,title,content,file_name,stored_name,file_size,content_type," +
                     "uploaded_by,status,reviewed_by,reviewed_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, n.getClassId());
            ps.setInt(2, n.getSubjectId());
            ps.setString(3, n.getTitle());
            ps.setString(4, n.getContent());
            ps.setString(5, n.getFileName());
            ps.setString(6, n.getStoredName());
            if (n.getStoredName() == null) ps.setNull(7, Types.BIGINT); else ps.setLong(7, n.getFileSize());
            ps.setString(8, n.getContentType());
            ps.setInt(9, n.getUploadedBy());
            ps.setString(10, n.getStatus());
            UserDAO.setNullableInt(ps, 11, n.getReviewedBy());
            if (n.getReviewedBy() == null) ps.setNull(12, Types.TIMESTAMP);
            else ps.setTimestamp(12, new Timestamp(System.currentTimeMillis()));
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    public Note findById(int id) throws SQLException {
        List<Note> l = query(SELECT + "WHERE n.note_id = ?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Student view: approved notes of one class, optional subject filter. */
    public List<Note> findApprovedByClass(int classId, Integer subjectId) throws SQLException {
        if (subjectId == null)
            return query(SELECT + "WHERE n.class_id = ? AND n.status = 'APPROVED'" + NEWEST, classId);
        return query(SELECT + "WHERE n.class_id = ? AND n.subject_id = ? AND n.status = 'APPROVED'" + NEWEST,
                classId, subjectId);
    }

    /** CR view: everything this user uploaded, any status. */
    public List<Note> findByUploader(int userId) throws SQLException {
        return query(SELECT + "WHERE n.uploaded_by = ?" + NEWEST, userId);
    }

    /** Teacher view: approved notes in the teacher's classes/subjects. */
    public List<Note> findApprovedForTeacher(int teacherId) throws SQLException {
        return query(SELECT + "WHERE n.status = 'APPROVED' AND " + TEACHER_SCOPE + NEWEST, teacherId, teacherId);
    }

    /** Teacher view: CR uploads waiting for this teacher's decision. */
    public List<Note> findPendingForTeacher(int teacherId) throws SQLException {
        return query(SELECT + "WHERE n.status = 'PENDING' AND " + TEACHER_SCOPE +
                " ORDER BY n.upload_date ASC", teacherId, teacherId);
    }

    public int countPendingForTeacher(int teacherId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT COUNT(*) FROM notes n JOIN classes c ON c.class_id = n.class_id " +
                     "WHERE n.status = 'PENDING' AND " + TEACHER_SCOPE)) {
            ps.setInt(1, teacherId);
            ps.setInt(2, teacherId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    /** True if the teacher is allowed to approve/reject (and manage) this note. */
    public boolean isInTeacherScope(int teacherId, int noteId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM notes n JOIN classes c ON c.class_id = n.class_id " +
                     "WHERE n.note_id = ? AND " + TEACHER_SCOPE)) {
            ps.setInt(1, noteId);
            ps.setInt(2, teacherId);
            ps.setInt(3, teacherId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Admin view: all notes, optional class and status filters. */
    public List<Note> findAll(Integer classId, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (classId != null) { sql.append(" AND n.class_id = ?"); params.add(classId); }
        if (status != null)  { sql.append(" AND n.status = ?");   params.add(status); }
        sql.append(NEWEST);
        return query(sql.toString(), params.toArray());
    }

    /**
     * Approve or reject a PENDING note. Returns false if the note was not
     * pending any more (e.g. another teacher reviewed it first).
     */
    public boolean review(int noteId, String newStatus, int reviewerId, String comment) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE notes SET status=?, reviewed_by=?, reviewed_at=CURRENT_TIMESTAMP, review_comment=? " +
                     "WHERE note_id=? AND status='PENDING'")) {
            ps.setString(1, newStatus);
            ps.setInt(2, reviewerId);
            ps.setString(3, comment);
            ps.setInt(4, noteId);
            return ps.executeUpdate() == 1;
        }
    }

    public void delete(int noteId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM notes WHERE note_id=?")) {
            ps.setInt(1, noteId);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------

    private List<Note> query(String sql, Object... params) throws SQLException {
        List<Note> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    private Note map(ResultSet rs) throws SQLException {
        Note n = new Note();
        n.setNoteId(rs.getInt("note_id"));
        n.setClassId(rs.getInt("class_id"));
        n.setClassName(rs.getString("class_display"));
        n.setSubjectId(rs.getInt("subject_id"));
        n.setSubjectName(rs.getString("subject_name"));
        n.setTitle(rs.getString("title"));
        n.setContent(rs.getString("content"));
        n.setFileName(rs.getString("file_name"));
        n.setStoredName(rs.getString("stored_name"));
        n.setFileSize(rs.getLong("file_size"));
        n.setContentType(rs.getString("content_type"));
        n.setUploadedBy(rs.getInt("uploaded_by"));
        n.setUploaderName(rs.getString("uploader_name"));
        n.setUploaderRole(rs.getString("uploader_role"));
        n.setUploadDate(rs.getTimestamp("upload_date"));
        n.setStatus(rs.getString("status"));
        int rv = rs.getInt("reviewed_by");
        n.setReviewedBy(rs.wasNull() ? null : rv);
        n.setReviewerName(rs.getString("reviewer_name"));
        n.setReviewedAt(rs.getTimestamp("reviewed_at"));
        n.setReviewComment(rs.getString("review_comment"));
        return n;
    }
}
