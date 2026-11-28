package com.scs.dao;

import com.scs.model.Subject;
import com.scs.model.TeachingAssignment;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Teacher <-> class <-> subject assignments. */
public class AssignmentDAO {

    private static final String SELECT =
        "SELECT ta.*, u.name AS teacher_name, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name " +
        "FROM teacher_assignments ta " +
        "JOIN users u    ON u.user_id = ta.teacher_id " +
        "JOIN classes c  ON c.class_id = ta.class_id " +
        "JOIN subjects s ON s.subject_id = ta.subject_id ";
    private static final String ORDER = " ORDER BY CAST(c.class_name AS UNSIGNED), c.section, s.name";

    public List<TeachingAssignment> findAll() throws SQLException {
        return query(SELECT + ORDER);
    }

    public List<TeachingAssignment> findByTeacher(int teacherId) throws SQLException {
        return query(SELECT + "WHERE ta.teacher_id = ?" + ORDER, teacherId);
    }

    /** True if the teacher teaches this subject in this class. */
    public boolean teaches(int teacherId, int classId, int subjectId) throws SQLException {
        return exists("SELECT 1 FROM teacher_assignments WHERE teacher_id=? AND class_id=? AND subject_id=?",
                teacherId, classId, subjectId);
    }

    /** Subject teacher of a class-subject, or null if none is assigned. */
    public Integer findTeacherFor(int classId, int subjectId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT teacher_id FROM teacher_assignments WHERE class_id=? AND subject_id=?")) {
            ps.setInt(1, classId);
            ps.setInt(2, subjectId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : null; }
        }
    }

    /** True if the teacher teaches any subject in the class or is its class teacher. */
    public boolean hasClass(int teacherId, int classId) throws SQLException {
        return exists("SELECT 1 FROM teacher_assignments WHERE teacher_id=? AND class_id=? " +
                      "UNION SELECT 1 FROM classes WHERE teacher_id=? AND class_id=?",
                teacherId, classId, teacherId, classId);
    }

    /** Subjects taught in a class (used for the CR upload form and student filters). */
    public List<Subject> findSubjectsForClass(int classId) throws SQLException {
        List<Subject> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT s.subject_id, s.name FROM subjects s " +
                     "JOIN teacher_assignments ta ON ta.subject_id = s.subject_id " +
                     "WHERE ta.class_id = ? ORDER BY s.name")) {
            ps.setInt(1, classId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Subject s = new Subject();
                    s.setSubjectId(rs.getInt(1));
                    s.setName(rs.getString(2));
                    list.add(s);
                }
            }
        }
        return list;
    }

    public void create(int teacherId, int classId, int subjectId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO teacher_assignments(teacher_id,class_id,subject_id) VALUES(?,?,?) " +
                     "ON DUPLICATE KEY UPDATE teacher_id = VALUES(teacher_id)")) {
            ps.setInt(1, teacherId);
            ps.setInt(2, classId);
            ps.setInt(3, subjectId);
            ps.executeUpdate();
        }
    }

    public void delete(int assignmentId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM teacher_assignments WHERE assignment_id=?")) {
            ps.setInt(1, assignmentId);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------

    private List<TeachingAssignment> query(String sql, Object... params) throws SQLException {
        List<TeachingAssignment> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TeachingAssignment a = new TeachingAssignment();
                    a.setAssignmentId(rs.getInt("assignment_id"));
                    a.setTeacherId(rs.getInt("teacher_id"));
                    a.setTeacherName(rs.getString("teacher_name"));
                    a.setClassId(rs.getInt("class_id"));
                    a.setClassName(rs.getString("class_display"));
                    a.setSubjectId(rs.getInt("subject_id"));
                    a.setSubjectName(rs.getString("subject_name"));
                    list.add(a);
                }
            }
        }
        return list;
    }

    private boolean exists(String sql, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}
