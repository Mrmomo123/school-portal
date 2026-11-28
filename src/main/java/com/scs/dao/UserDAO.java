package com.scs.dao;

import com.scs.model.*;
import com.scs.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Data access for users, students, teachers (Module 1). */
public class UserDAO {

    private static final String SELECT_USER =
        "SELECT u.*, s.roll_number, s.class_id, s.is_cr, s.parent_name, s.parent_phone, " +
        "       CONCAT(c.class_name,'-',c.section) AS class_display, " +
        "       t.dept_id, d.dept_name " +
        "FROM users u " +
        "LEFT JOIN students s    ON s.student_id = u.user_id " +
        "LEFT JOIN classes c     ON c.class_id   = s.class_id " +
        "LEFT JOIN teachers t    ON t.teacher_id = u.user_id " +
        "LEFT JOIN departments d ON d.dept_id    = t.dept_id ";

    public User findByEmail(String email) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_USER + "WHERE u.email = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public User findById(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_USER + "WHERE u.user_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** List users, optionally filtered by role (null = all). */
    public List<User> findAll(Role role) throws SQLException {
        String sql = SELECT_USER + (role == null ? "" : "WHERE u.role = ? ") + "ORDER BY u.role, u.name";
        List<User> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (role != null) ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    /** Students of one class (used by teachers in later modules). */
    public List<Student> findStudentsByClass(int classId) throws SQLException {
        List<Student> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_USER +
                     "WHERE s.class_id = ? AND u.active = TRUE ORDER BY s.roll_number")) {
            ps.setInt(1, classId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add((Student) map(rs));
            }
        }
        return list;
    }

    public boolean emailExists(String email, int excludeUserId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT 1 FROM users WHERE email = ? AND user_id <> ?")) {
            ps.setString(1, email);
            ps.setInt(2, excludeUserId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Insert a new user and its role-specific row in one transaction. Returns new id. */
    public int create(User u) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO users(name,email,password_hash,phone,role,active) VALUES(?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, u.getName());
                    ps.setString(2, u.getEmail());
                    ps.setString(3, u.getPasswordHash());
                    ps.setString(4, u.getPhone());
                    ps.setString(5, u.getRole().name());
                    ps.setBoolean(6, u.isActive());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); id = keys.getInt(1); }
                }
                u.setUserId(id);
                insertRoleRow(con, u);
                con.commit();
                return id;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Update profile fields (not password, not role). */
    public void update(User u) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE users SET name=?, email=?, phone=?, active=? WHERE user_id=?")) {
                    ps.setString(1, u.getName());
                    ps.setString(2, u.getEmail());
                    ps.setString(3, u.getPhone());
                    ps.setBoolean(4, u.isActive());
                    ps.setInt(5, u.getUserId());
                    ps.executeUpdate();
                }
                if (u instanceof Student) {
                    Student s = (Student) u;
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE students SET roll_number=?, class_id=?, is_cr=?, parent_name=?, parent_phone=? WHERE student_id=?")) {
                        ps.setString(1, s.getRollNumber());
                        ps.setInt(2, s.getClassId());
                        ps.setBoolean(3, s.isCr());
                        ps.setString(4, s.getParentName());
                        ps.setString(5, s.getParentPhone());
                        ps.setInt(6, s.getUserId());
                        ps.executeUpdate();
                    }
                } else if (u instanceof Teacher) {
                    Teacher t = (Teacher) u;
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE teachers SET dept_id=? WHERE teacher_id=?")) {
                        setNullableInt(ps, 1, t.getDeptId());
                        ps.setInt(2, t.getUserId());
                        ps.executeUpdate();
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void updatePassword(int userId, String newHash) throws SQLException {
        execute("UPDATE users SET password_hash=? WHERE user_id=?", newHash, userId);
    }

    public void setActive(int userId, boolean active) throws SQLException {
        execute("UPDATE users SET active=? WHERE user_id=?", active, userId);
    }

    public void touchLastLogin(int userId) throws SQLException {
        execute("UPDATE users SET last_login=CURRENT_TIMESTAMP WHERE user_id=?", userId);
    }

    public int[] countByRole() throws SQLException {
        int[] c = new int[3]; // students, teachers, admins
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT role, COUNT(*) FROM users GROUP BY role");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) c[Role.valueOf(rs.getString(1)).ordinal()] = rs.getInt(2);
        }
        return c;
    }

    // ------------------------------------------------------------------ helpers

    private void insertRoleRow(Connection con, User u) throws SQLException {
        if (u instanceof Student) {
            Student s = (Student) u;
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO students(student_id,roll_number,class_id,is_cr,parent_name,parent_phone) VALUES(?,?,?,?,?,?)")) {
                ps.setInt(1, s.getUserId());
                ps.setString(2, s.getRollNumber());
                ps.setInt(3, s.getClassId());
                ps.setBoolean(4, s.isCr());
                ps.setString(5, s.getParentName());
                ps.setString(6, s.getParentPhone());
                ps.executeUpdate();
            }
        } else if (u instanceof Teacher) {
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO teachers(teacher_id,dept_id) VALUES(?,?)")) {
                ps.setInt(1, u.getUserId());
                setNullableInt(ps, 2, ((Teacher) u).getDeptId());
                ps.executeUpdate();
            }
        }
    }

    private User map(ResultSet rs) throws SQLException {
        Role role = Role.valueOf(rs.getString("role"));
        User u;
        if (role == Role.STUDENT) {
            Student s = rs.getBoolean("is_cr") ? new ClassRepresentative() : new Student();
            s.setRollNumber(rs.getString("roll_number"));
            s.setClassId(rs.getInt("class_id"));
            s.setClassName(rs.getString("class_display"));
            s.setCr(rs.getBoolean("is_cr"));
            s.setParentName(rs.getString("parent_name"));
            s.setParentPhone(rs.getString("parent_phone"));
            u = s;
        } else if (role == Role.TEACHER) {
            Teacher t = new Teacher();
            int dept = rs.getInt("dept_id");
            t.setDeptId(rs.wasNull() ? null : dept);
            t.setDeptName(rs.getString("dept_name"));
            u = t;
        } else {
            u = new Administrator();
        }
        u.setUserId(rs.getInt("user_id"));
        u.setName(rs.getString("name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setPhone(rs.getString("phone"));
        u.setActive(rs.getBoolean("active"));
        u.setLastLogin(rs.getTimestamp("last_login"));
        return u;
    }

    static void setNullableInt(PreparedStatement ps, int idx, Integer v) throws SQLException {
        if (v == null) ps.setNull(idx, Types.INTEGER); else ps.setInt(idx, v);
    }

    private void execute(String sql, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }
}
