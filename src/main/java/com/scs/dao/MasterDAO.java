package com.scs.dao;

import com.scs.model.Department;
import com.scs.model.SchoolClass;
import com.scs.model.Subject;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Read access to master data: departments, classes, subjects. */
public class MasterDAO {

    public List<Department> findDepartments() throws SQLException {
        List<Department> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT dept_id, dept_name FROM departments ORDER BY dept_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(new Department(rs.getInt(1), rs.getString(2)));
        }
        return list;
    }

    public List<SchoolClass> findClasses() throws SQLException {
        List<SchoolClass> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT c.*, u.name AS teacher_name FROM classes c " +
                     "LEFT JOIN users u ON u.user_id = c.teacher_id " +
                     "ORDER BY CAST(c.class_name AS UNSIGNED), c.class_name, c.section");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SchoolClass c = new SchoolClass();
                c.setClassId(rs.getInt("class_id"));
                c.setClassName(rs.getString("class_name"));
                c.setSection(rs.getString("section"));
                int t = rs.getInt("teacher_id");
                c.setTeacherId(rs.wasNull() ? null : t);
                c.setTeacherName(rs.getString("teacher_name"));
                list.add(c);
            }
        }
        return list;
    }

    public SchoolClass findClass(int classId) throws SQLException {
        for (SchoolClass c : findClasses()) if (c.getClassId() == classId) return c;
        return null;
    }

    /** Classes a teacher teaches in or is class teacher of. */
    public List<SchoolClass> findClassesForTeacher(int teacherId) throws SQLException {
        List<SchoolClass> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT DISTINCT class_id FROM (SELECT class_id FROM teacher_assignments WHERE teacher_id = ? " +
                     "UNION SELECT class_id FROM classes WHERE teacher_id = ?) x")) {
            ps.setInt(1, teacherId);
            ps.setInt(2, teacherId);
            java.util.Set<Integer> ids = new java.util.HashSet<>();
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) ids.add(rs.getInt(1)); }
            for (SchoolClass c : findClasses()) if (ids.contains(c.getClassId())) list.add(c);
        }
        return list;
    }

    public List<Subject> findSubjects() throws SQLException {
        List<Subject> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM subjects ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Subject s = new Subject();
                s.setSubjectId(rs.getInt("subject_id"));
                s.setName(rs.getString("name"));
                int d = rs.getInt("dept_id");
                s.setDeptId(rs.wasNull() ? null : d);
                list.add(s);
            }
        }
        return list;
    }
}
