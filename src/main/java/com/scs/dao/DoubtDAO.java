package com.scs.dao;

import com.scs.model.Doubt;
import com.scs.model.DoubtReply;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.*;

/** MODULE 4 - doubts, replies and "me too" votes. */
public class DoubtDAO {

    /** Search / filter options for the doubt list. */
    public static class Filter {
        public Integer classId;        // students: always their own class
        public Integer teacherScope;   // teacher id -> only classes this teacher teaches
        public Integer subjectId;
        public String status;          // OPEN / RESOLVED / null
        public boolean unansweredByTeacher;
        public Integer studentId;      // "my doubts"
        public String keyword;
    }

    private static final String SELECT =
        "SELECT d.*, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name, u.name AS student_name, " +
        "  (SELECT COUNT(*) FROM doubt_replies r WHERE r.doubt_id = d.doubt_id) AS reply_count, " +
        "  (SELECT COUNT(*) FROM doubt_upvotes v WHERE v.doubt_id = d.doubt_id) AS metoo_count, " +
        "  EXISTS (SELECT 1 FROM doubt_replies r JOIN users ru ON ru.user_id = r.user_id " +
        "          WHERE r.doubt_id = d.doubt_id AND ru.role = 'TEACHER') AS teacher_replied, " +
        "  EXISTS (SELECT 1 FROM doubt_upvotes v WHERE v.doubt_id = d.doubt_id AND v.user_id = ?) AS metoo_by_me " +
        "FROM doubts d " +
        "JOIN classes c  ON c.class_id = d.class_id " +
        "JOIN subjects s ON s.subject_id = d.subject_id " +
        "JOIN users u    ON u.user_id = d.student_id ";

    private static final String TEACHER_CLASSES =
        "(SELECT class_id FROM teacher_assignments WHERE teacher_id = ? UNION SELECT class_id FROM classes WHERE teacher_id = ?)";

    public List<Doubt> search(Filter f, int viewerId, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1");
        List<Object> p = new ArrayList<>();
        p.add(viewerId);
        if (f.classId != null)      { sql.append(" AND d.class_id = ?"); p.add(f.classId); }
        if (f.teacherScope != null) { sql.append(" AND d.class_id IN ").append(TEACHER_CLASSES); p.add(f.teacherScope); p.add(f.teacherScope); }
        if (f.subjectId != null)    { sql.append(" AND d.subject_id = ?"); p.add(f.subjectId); }
        if (f.status != null)       { sql.append(" AND d.status = ?"); p.add(f.status); }
        if (f.studentId != null)    { sql.append(" AND d.student_id = ?"); p.add(f.studentId); }
        if (f.unansweredByTeacher) {
            sql.append(" AND d.status = 'OPEN' AND NOT EXISTS (SELECT 1 FROM doubt_replies r JOIN users ru ON ru.user_id = r.user_id " +
                       "WHERE r.doubt_id = d.doubt_id AND ru.role = 'TEACHER')");
        }
        if (f.keyword != null && !f.keyword.isBlank()) {
            String like = "%" + f.keyword.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sql.append(" AND (d.title LIKE ? OR d.description LIKE ?)");
            p.add(like); p.add(like);
        }
        sql.append(" ORDER BY (d.status = 'OPEN') DESC, d.created_at DESC, d.doubt_id DESC LIMIT ?");
        p.add(limit);
        List<Doubt> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < p.size(); i++) ps.setObject(i + 1, p.get(i));
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        }
        return list;
    }

    public Doubt findById(int id, int viewerId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE d.doubt_id = ?")) {
            ps.setInt(1, viewerId);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    /** Count of open doubts in the teacher's classes with no teacher reply yet. */
    public int countUnansweredForTeacher(int teacherId) throws SQLException {
        Filter f = new Filter();
        f.teacherScope = teacherId;
        f.unansweredByTeacher = true;
        return search(f, teacherId, 1000).size();
    }

    public int countOpen() throws SQLException {
        return scalar("SELECT COUNT(*) FROM doubts WHERE status = 'OPEN'");
    }

    public int create(Doubt d) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO doubts(class_id,subject_id,student_id,title,description,file_name,stored_name,file_size) " +
                     "VALUES(?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, d.getClassId());
            ps.setInt(2, d.getSubjectId());
            ps.setInt(3, d.getStudentId());
            ps.setString(4, d.getTitle());
            ps.setString(5, d.getDescription());
            ps.setString(6, d.getFileName());
            ps.setString(7, d.getStoredName());
            if (d.getStoredName() == null) ps.setNull(8, Types.BIGINT); else ps.setLong(8, d.getFileSize());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    public void delete(int doubtId) throws SQLException {
        update("DELETE FROM doubts WHERE doubt_id = ?", doubtId);
    }

    public void setStatus(int doubtId, String status) throws SQLException {
        if (Doubt.RESOLVED.equals(status)) {
            update("UPDATE doubts SET status='RESOLVED', resolved_at=CURRENT_TIMESTAMP WHERE doubt_id=?", doubtId);
        } else {
            // reopening clears the accepted answer
            try (Connection con = DBConnection.getConnection()) {
                con.setAutoCommit(false);
                try (PreparedStatement a = con.prepareStatement("UPDATE doubts SET status='OPEN', resolved_at=NULL WHERE doubt_id=?");
                     PreparedStatement b = con.prepareStatement("UPDATE doubt_replies SET is_accepted=FALSE WHERE doubt_id=?")) {
                    a.setInt(1, doubtId); a.executeUpdate();
                    b.setInt(1, doubtId); b.executeUpdate();
                    con.commit();
                } catch (SQLException e) { con.rollback(); throw e; }
            }
        }
    }

    // ------------------------------------------------------------------ replies

    public List<DoubtReply> findReplies(int doubtId) throws SQLException {
        List<DoubtReply> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT r.*, u.name, u.role, COALESCE(st.is_cr, FALSE) AS is_cr FROM doubt_replies r " +
                     "JOIN users u ON u.user_id = r.user_id LEFT JOIN students st ON st.student_id = u.user_id " +
                     "WHERE r.doubt_id = ? ORDER BY r.is_accepted DESC, r.created_at, r.reply_id")) {
            ps.setInt(1, doubtId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DoubtReply r = new DoubtReply();
                    r.setReplyId(rs.getInt("reply_id"));
                    r.setDoubtId(rs.getInt("doubt_id"));
                    r.setUserId(rs.getInt("user_id"));
                    r.setUserName(rs.getString("name"));
                    r.setUserRole(rs.getString("role"));
                    r.setUserIsCr(rs.getBoolean("is_cr"));
                    r.setContent(rs.getString("content"));
                    r.setAccepted(rs.getBoolean("is_accepted"));
                    r.setCreatedAt(rs.getTimestamp("created_at"));
                    list.add(r);
                }
            }
        }
        return list;
    }

    public DoubtReply findReply(int replyId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT doubt_id FROM doubt_replies WHERE reply_id = ?")) {
            ps.setInt(1, replyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                for (DoubtReply r : findReplies(rs.getInt(1))) if (r.getReplyId() == replyId) return r;
                return null;
            }
        }
    }

    public int addReply(int doubtId, int userId, String content) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO doubt_replies(doubt_id,user_id,content) VALUES(?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, doubtId);
            ps.setInt(2, userId);
            ps.setString(3, content);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    public void deleteReply(int replyId) throws SQLException {
        update("DELETE FROM doubt_replies WHERE reply_id = ?", replyId);
    }

    /** Marks one reply as the accepted answer (only one per doubt) and resolves the doubt. */
    public void acceptReply(int doubtId, int replyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement clear = con.prepareStatement("UPDATE doubt_replies SET is_accepted = (reply_id = ?) WHERE doubt_id = ?");
                 PreparedStatement res = con.prepareStatement(
                         "UPDATE doubts SET status='RESOLVED', resolved_at=COALESCE(resolved_at, CURRENT_TIMESTAMP) WHERE doubt_id=?")) {
                clear.setInt(1, replyId); clear.setInt(2, doubtId); clear.executeUpdate();
                res.setInt(1, doubtId); res.executeUpdate();
                con.commit();
            } catch (SQLException e) { con.rollback(); throw e; }
        }
    }

    /** Users following a doubt: author, everyone who replied, everyone who said "me too". */
    public Set<Integer> findFollowers(int doubtId) throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT student_id FROM doubts WHERE doubt_id = ? " +
                     "UNION SELECT user_id FROM doubt_replies WHERE doubt_id = ? " +
                     "UNION SELECT user_id FROM doubt_upvotes WHERE doubt_id = ?")) {
            ps.setInt(1, doubtId); ps.setInt(2, doubtId); ps.setInt(3, doubtId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt(1)); }
        }
        return ids;
    }

    // ------------------------------------------------------------------ me too

    /** Toggles the user's "me too". Returns true if it is now on. */
    public boolean toggleMeToo(int doubtId, int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement del = con.prepareStatement("DELETE FROM doubt_upvotes WHERE doubt_id=? AND user_id=?")) {
            del.setInt(1, doubtId); del.setInt(2, userId);
            if (del.executeUpdate() > 0) return false;
            try (PreparedStatement ins = con.prepareStatement("INSERT IGNORE INTO doubt_upvotes(doubt_id,user_id) VALUES(?,?)")) {
                ins.setInt(1, doubtId); ins.setInt(2, userId); ins.executeUpdate();
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ helpers

    private Doubt map(ResultSet rs) throws SQLException {
        Doubt d = new Doubt();
        d.setDoubtId(rs.getInt("doubt_id"));
        d.setClassId(rs.getInt("class_id"));
        d.setClassName(rs.getString("class_display"));
        d.setSubjectId(rs.getInt("subject_id"));
        d.setSubjectName(rs.getString("subject_name"));
        d.setStudentId(rs.getInt("student_id"));
        d.setStudentName(rs.getString("student_name"));
        d.setTitle(rs.getString("title"));
        d.setDescription(rs.getString("description"));
        d.setStatus(rs.getString("status"));
        d.setFileName(rs.getString("file_name"));
        d.setStoredName(rs.getString("stored_name"));
        d.setFileSize(rs.getLong("file_size"));
        d.setCreatedAt(rs.getTimestamp("created_at"));
        d.setResolvedAt(rs.getTimestamp("resolved_at"));
        d.setReplyCount(rs.getInt("reply_count"));
        d.setMeTooCount(rs.getInt("metoo_count"));
        d.setTeacherReplied(rs.getBoolean("teacher_replied"));
        d.setMeTooByMe(rs.getBoolean("metoo_by_me"));
        return d;
    }

    private int scalar(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
    }

    private void update(String sql, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }
}
