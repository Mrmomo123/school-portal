package com.scs.dao;

import com.scs.model.TimetableSlot;
import com.scs.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** MODULE 3 - weekly timetable slots and their date-specific changes. */
public class TimetableDAO {

    private static final String SLOT_SELECT =
        "SELECT t.*, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name, u.name AS teacher_name " +
        "FROM timetable t " +
        "JOIN classes c  ON c.class_id = t.class_id " +
        "JOIN subjects s ON s.subject_id = t.subject_id " +
        "JOIN users u    ON u.user_id = t.teacher_id ";
    private static final String SLOT_ORDER = " ORDER BY t.day_of_week, t.start_time";

    /** A change row joined with its slot: slot fields + change fields + date. */
    private static final String CHANGE_SELECT =
        "SELECT t.*, CONCAT(c.class_name,'-',c.section) AS class_display, s.name AS subject_name, u.name AS teacher_name, " +
        "       ch.change_id, ch.change_date, ch.change_type, ch.substitute_teacher_id, ch.new_room, ch.note, " +
        "       su.name AS substitute_name, cb.name AS changed_by_name " +
        "FROM timetable_changes ch " +
        "JOIN timetable t ON t.timetable_id = ch.timetable_id " +
        "JOIN classes c   ON c.class_id = t.class_id " +
        "JOIN subjects s  ON s.subject_id = t.subject_id " +
        "JOIN users u     ON u.user_id = t.teacher_id " +
        "LEFT JOIN users su ON su.user_id = ch.substitute_teacher_id " +
        "JOIN users cb    ON cb.user_id = ch.created_by ";

    // ------------------------------------------------------------------ weekly slots

    public List<TimetableSlot> findSlotsByClass(int classId) throws SQLException {
        return slots(SLOT_SELECT + "WHERE t.class_id = ?" + SLOT_ORDER, classId);
    }

    public List<TimetableSlot> findSlotsByTeacher(int teacherId) throws SQLException {
        return slots(SLOT_SELECT + "WHERE t.teacher_id = ?" + SLOT_ORDER, teacherId);
    }

    public TimetableSlot findSlot(int slotId) throws SQLException {
        List<TimetableSlot> l = slots(SLOT_SELECT + "WHERE t.timetable_id = ?", slotId);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Another slot of the same class overlapping this time on this day, or null. */
    public TimetableSlot findClassOverlap(int classId, int day, LocalTime start, LocalTime end, int excludeId) throws SQLException {
        List<TimetableSlot> l = slots(SLOT_SELECT + "WHERE t.class_id = ? AND t.day_of_week = ? " +
                "AND t.start_time < ? AND t.end_time > ? AND t.timetable_id <> ? LIMIT 1",
                classId, day, end, start, excludeId);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Another slot of the same teacher (any class) overlapping this time on this day, or null. */
    public TimetableSlot findTeacherOverlap(int teacherId, int day, LocalTime start, LocalTime end, int excludeId) throws SQLException {
        List<TimetableSlot> l = slots(SLOT_SELECT + "WHERE t.teacher_id = ? AND t.day_of_week = ? " +
                "AND t.start_time < ? AND t.end_time > ? AND t.timetable_id <> ? LIMIT 1",
                teacherId, day, end, start, excludeId);
        return l.isEmpty() ? null : l.get(0);
    }

    public int insertSlot(TimetableSlot s) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO timetable(class_id,day_of_week,start_time,end_time,subject_id,teacher_id,room) VALUES(?,?,?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getClassId());
            ps.setInt(2, s.getDayOfWeek());
            ps.setObject(3, s.getStartTime());
            ps.setObject(4, s.getEndTime());
            ps.setInt(5, s.getSubjectId());
            ps.setInt(6, s.getTeacherId());
            ps.setString(7, s.getRoom());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    public void deleteSlot(int slotId) throws SQLException {
        update("DELETE FROM timetable WHERE timetable_id = ?", slotId);
    }

    // ------------------------------------------------------------------ changes

    /** All changes between two dates (inclusive), optionally for one class. */
    public List<TimetableSlot> findChanges(LocalDate from, LocalDate to, Integer classId) throws SQLException {
        if (classId == null)
            return changes(CHANGE_SELECT + "WHERE ch.change_date BETWEEN ? AND ? ORDER BY ch.change_date, t.start_time", from, to);
        return changes(CHANGE_SELECT + "WHERE ch.change_date BETWEEN ? AND ? AND t.class_id = ? ORDER BY ch.change_date, t.start_time",
                from, to, classId);
    }

    public TimetableSlot findChange(int slotId, LocalDate date) throws SQLException {
        List<TimetableSlot> l = changes(CHANGE_SELECT + "WHERE ch.timetable_id = ? AND ch.change_date = ?", slotId, date);
        return l.isEmpty() ? null : l.get(0);
    }

    public TimetableSlot findChangeById(int changeId) throws SQLException {
        List<TimetableSlot> l = changes(CHANGE_SELECT + "WHERE ch.change_id = ?", changeId);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Insert, or replace the existing change for the same slot and date. */
    public void saveChange(int slotId, LocalDate date, String type, Integer substituteId,
                           String newRoom, String note, int createdBy) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO timetable_changes(timetable_id,change_date,change_type,substitute_teacher_id,new_room,note,created_by) " +
                     "VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE change_type=VALUES(change_type), " +
                     "substitute_teacher_id=VALUES(substitute_teacher_id), new_room=VALUES(new_room), note=VALUES(note), " +
                     "created_by=VALUES(created_by), created_at=CURRENT_TIMESTAMP")) {
            ps.setInt(1, slotId);
            ps.setObject(2, date);
            ps.setString(3, type);
            UserDAO.setNullableInt(ps, 4, substituteId);
            ps.setString(5, newRoom);
            ps.setString(6, note);
            ps.setInt(7, createdBy);
            ps.executeUpdate();
        }
    }

    public void deleteChange(int changeId) throws SQLException {
        update("DELETE FROM timetable_changes WHERE change_id = ?", changeId);
    }

    // ------------------------------------------------------------------ helpers

    private List<TimetableSlot> slots(String sql, Object... params) throws SQLException {
        List<TimetableSlot> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapSlot(rs));
            }
        }
        return list;
    }

    private List<TimetableSlot> changes(String sql, Object... params) throws SQLException {
        List<TimetableSlot> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TimetableSlot s = mapSlot(rs);
                    s.setDate(rs.getObject("change_date", LocalDate.class));
                    s.setChangeId(rs.getInt("change_id"));
                    s.setChangeType(rs.getString("change_type"));
                    int sub = rs.getInt("substitute_teacher_id");
                    s.setSubstituteTeacherId(rs.wasNull() ? null : sub);
                    s.setSubstituteName(rs.getString("substitute_name"));
                    s.setNewRoom(rs.getString("new_room"));
                    s.setChangeNote(rs.getString("note"));
                    s.setChangedByName(rs.getString("changed_by_name"));
                    list.add(s);
                }
            }
        }
        return list;
    }

    private TimetableSlot mapSlot(ResultSet rs) throws SQLException {
        TimetableSlot s = new TimetableSlot();
        s.setSlotId(rs.getInt("timetable_id"));
        s.setClassId(rs.getInt("class_id"));
        s.setClassName(rs.getString("class_display"));
        s.setDayOfWeek(rs.getInt("day_of_week"));
        s.setStartTime(rs.getObject("start_time", LocalTime.class));
        s.setEndTime(rs.getObject("end_time", LocalTime.class));
        s.setSubjectId(rs.getInt("subject_id"));
        s.setSubjectName(rs.getString("subject_name"));
        s.setTeacherId(rs.getInt("teacher_id"));
        s.setTeacherName(rs.getString("teacher_name"));
        s.setRoom(rs.getString("room"));
        return s;
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
    }

    private void update(String sql, Object... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            ps.executeUpdate();
        }
    }
}
