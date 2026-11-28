package com.scs.dao;

import com.scs.model.Assessment;
import com.scs.model.Result;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** MODULE 6 - assessments and results. */
public class ResultDAO {

    private static final String ASSESS_SELECT =
        "SELECT a.*, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name, cu.name AS creator_name, " +
        "  (SELECT COUNT(*) FROM students st JOIN users u ON u.user_id = st.student_id " +
        "     WHERE st.class_id = a.class_id AND u.active = TRUE) AS student_count, " +
        "  (SELECT COUNT(*) FROM results r WHERE r.assessment_id = a.assessment_id) AS entered_count, " +
        "  (SELECT COUNT(*) FROM results r WHERE r.assessment_id = a.assessment_id AND r.is_absent) AS absent_count, " +
        "  (SELECT COUNT(*) FROM results r WHERE r.assessment_id = a.assessment_id AND r.marks * 100 / a.max_marks >= 33) AS pass_count, " +
        "  (SELECT AVG(r.marks) FROM results r WHERE r.assessment_id = a.assessment_id AND NOT r.is_absent) AS avg_marks, " +
        "  (SELECT MAX(r.marks) FROM results r WHERE r.assessment_id = a.assessment_id AND NOT r.is_absent) AS max_scored, " +
        "  (SELECT MIN(r.marks) FROM results r WHERE r.assessment_id = a.assessment_id AND NOT r.is_absent) AS min_scored " +
        "FROM assessments a " +
        "JOIN classes c  ON c.class_id = a.class_id " +
        "JOIN subjects s ON s.subject_id = a.subject_id " +
        "JOIN users cu   ON cu.user_id = a.created_by ";

    // ------------------------------------------------------------------ assessments

    /** Assessments, optionally filtered; teacherId limits to class-subjects the teacher teaches. */
    public List<Assessment> findAssessments(Integer classId, Integer subjectId, Integer teacherId) throws SQLException {
        StringBuilder sql = new StringBuilder(ASSESS_SELECT).append("WHERE 1=1");
        List<Object> p = new ArrayList<>();
        if (classId != null)   { sql.append(" AND a.class_id = ?"); p.add(classId); }
        if (subjectId != null) { sql.append(" AND a.subject_id = ?"); p.add(subjectId); }
        if (teacherId != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM teacher_assignments ta WHERE ta.teacher_id = ? " +
                       "AND ta.class_id = a.class_id AND ta.subject_id = a.subject_id)");
            p.add(teacherId);
        }
        sql.append(" ORDER BY a.exam_date DESC, a.assessment_id DESC");
        List<Assessment> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < p.size(); i++) ps.setObject(i + 1, p.get(i));
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(mapAssessment(rs)); }
        }
        return list;
    }

    public Assessment findAssessment(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(ASSESS_SELECT + "WHERE a.assessment_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? mapAssessment(rs) : null; }
        }
    }

    public int createAssessment(Assessment a) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO assessments(class_id,subject_id,title,exam_type,exam_date,max_marks,created_by) VALUES(?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getClassId());
            ps.setInt(2, a.getSubjectId());
            ps.setString(3, a.getTitle());
            ps.setString(4, a.getExamType());
            ps.setDate(5, a.getExamDate());
            ps.setBigDecimal(6, a.getMaxMarks());
            ps.setInt(7, a.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    /** Title / type / date can be edited; max marks only while no marks are entered (checked by the service). */
    public void updateAssessment(Assessment a) throws SQLException {
        update("UPDATE assessments SET title=?, exam_type=?, exam_date=?, max_marks=? WHERE assessment_id=?",
                a.getTitle(), a.getExamType(), a.getExamDate(), a.getMaxMarks(), a.getAssessmentId());
    }

    public void deleteAssessment(int id) throws SQLException {
        update("DELETE FROM assessments WHERE assessment_id=?", id);
    }

    public void setPublished(int id, boolean published) throws SQLException {
        update("UPDATE assessments SET published=?, published_at=" + (published ? "CURRENT_TIMESTAMP" : "NULL")
                + " WHERE assessment_id=?", published, id);
    }

    // ------------------------------------------------------------------ marks

    /** Every active student of the assessment's class with their result (entered=false if none yet). */
    public List<Result> findMarksSheet(Assessment a) throws SQLException {
        List<Result> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT st.student_id, st.roll_number, u.name, r.result_id, r.marks, r.is_absent, r.grade, r.remarks " +
                     "FROM students st JOIN users u ON u.user_id = st.student_id " +
                     "LEFT JOIN results r ON r.student_id = st.student_id AND r.assessment_id = ? " +
                     "WHERE st.class_id = ? AND u.active = TRUE " +
                     "ORDER BY LENGTH(st.roll_number), st.roll_number")) {
            ps.setInt(1, a.getAssessmentId());
            ps.setInt(2, a.getClassId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Result r = new Result();
                    r.setAssessmentId(a.getAssessmentId());
                    r.setStudentId(rs.getInt("student_id"));
                    r.setRollNumber(rs.getString("roll_number"));
                    r.setStudentName(rs.getString("name"));
                    r.setResultId(rs.getInt("result_id"));
                    r.setEntered(!rs.wasNull());
                    r.setMarks(rs.getBigDecimal("marks"));
                    r.setAbsent(rs.getBoolean("is_absent"));
                    r.setGrade(rs.getString("grade"));
                    r.setRemarks(rs.getString("remarks"));
                    r.setMaxMarks(a.getMaxMarks());
                    list.add(r);
                }
            }
        }
        return list;
    }

    /** Saves a whole marks sheet in one transaction: upserts entered rows, deletes cleared ones. */
    public void saveMarks(int assessmentId, List<Result> toSave, List<Integer> toClear, int teacherId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement up = con.prepareStatement(
                         "INSERT INTO results(assessment_id,student_id,marks,is_absent,grade,remarks,teacher_id) VALUES(?,?,?,?,?,?,?) " +
                         "ON DUPLICATE KEY UPDATE marks=VALUES(marks), is_absent=VALUES(is_absent), grade=VALUES(grade), " +
                         "remarks=VALUES(remarks), teacher_id=VALUES(teacher_id)");
                 PreparedStatement del = con.prepareStatement("DELETE FROM results WHERE assessment_id=? AND student_id=?")) {
                for (Result r : toSave) {
                    up.setInt(1, assessmentId);
                    up.setInt(2, r.getStudentId());
                    up.setBigDecimal(3, r.isAbsent() ? null : r.getMarks());
                    up.setBoolean(4, r.isAbsent());
                    up.setString(5, r.getGrade());
                    up.setString(6, r.getRemarks());
                    up.setInt(7, teacherId);
                    up.addBatch();
                }
                for (int id : toClear) {
                    del.setInt(1, assessmentId);
                    del.setInt(2, id);
                    del.addBatch();
                }
                up.executeBatch();
                del.executeBatch();
                con.commit();
            } catch (SQLException e) { con.rollback(); throw e; }
        }
    }

    /** Student view: own results of PUBLISHED assessments only, with class average and highest. */
    public List<Result> findPublishedForStudent(int studentId) throws SQLException {
        List<Result> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT r.*, a.title, a.exam_type, a.exam_date, a.max_marks, s.name AS subject_name, " +
                     "  (SELECT AVG(x.marks) FROM results x WHERE x.assessment_id = a.assessment_id AND NOT x.is_absent) AS class_avg, " +
                     "  (SELECT MAX(x.marks) FROM results x WHERE x.assessment_id = a.assessment_id AND NOT x.is_absent) AS class_max " +
                     "FROM results r JOIN assessments a ON a.assessment_id = r.assessment_id " +
                     "JOIN subjects s ON s.subject_id = a.subject_id " +
                     "WHERE r.student_id = ? AND a.published = TRUE " +
                     "ORDER BY s.name, a.exam_date, a.assessment_id")) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Result r = new Result();
                    r.setResultId(rs.getInt("result_id"));
                    r.setAssessmentId(rs.getInt("assessment_id"));
                    r.setStudentId(studentId);
                    r.setMarks(rs.getBigDecimal("marks"));
                    r.setAbsent(rs.getBoolean("is_absent"));
                    r.setGrade(rs.getString("grade"));
                    r.setRemarks(rs.getString("remarks"));
                    r.setEntered(true);
                    r.setAssessmentTitle(rs.getString("title"));
                    r.setExamType(rs.getString("exam_type"));
                    r.setExamDate(rs.getDate("exam_date"));
                    r.setMaxMarks(rs.getBigDecimal("max_marks"));
                    r.setSubjectName(rs.getString("subject_name"));
                    double avg = rs.getDouble("class_avg");
                    r.setClassAverage(rs.wasNull() ? null : Math.round(avg * 10) / 10.0);
                    r.setClassHighest(rs.getBigDecimal("class_max"));
                    list.add(r);
                }
            }
        }
        return list;
    }

    public int countDrafts(Integer teacherId) throws SQLException {
        int n = 0;
        for (Assessment a : findAssessments(null, null, teacherId)) if (!a.isPublished()) n++;
        return n;
    }

    // ------------------------------------------------------------------ helpers

    private Assessment mapAssessment(ResultSet rs) throws SQLException {
        Assessment a = new Assessment();
        a.setAssessmentId(rs.getInt("assessment_id"));
        a.setClassId(rs.getInt("class_id"));
        a.setClassName(rs.getString("class_display"));
        a.setSubjectId(rs.getInt("subject_id"));
        a.setSubjectName(rs.getString("subject_name"));
        a.setTitle(rs.getString("title"));
        a.setExamType(rs.getString("exam_type"));
        a.setExamDate(rs.getDate("exam_date"));
        a.setMaxMarks(rs.getBigDecimal("max_marks"));
        a.setPublished(rs.getBoolean("published"));
        a.setPublishedAt(rs.getTimestamp("published_at"));
        a.setCreatedBy(rs.getInt("created_by"));
        a.setCreatedByName(rs.getString("creator_name"));
        a.setStudentCount(rs.getInt("student_count"));
        a.setEnteredCount(rs.getInt("entered_count"));
        a.setAbsentCount(rs.getInt("absent_count"));
        a.setPassCount(rs.getInt("pass_count"));
        double avg = rs.getDouble("avg_marks");
        a.setAverage(rs.wasNull() ? null : Math.round(avg * 10) / 10.0);
        a.setHighest(rs.getBigDecimal("max_scored"));
        a.setLowest(rs.getBigDecimal("min_scored"));
        return a;
    }

    private void update(String sql, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }
}
