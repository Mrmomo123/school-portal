package com.scs.service;

import com.scs.dao.*;
import com.scs.model.*;
import com.scs.util.AppClock;
import com.scs.util.Validator;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * MODULE 3 - Timetable rules.
 *  - Weekly timetable is stored class-wise and subject-wise; the teacher of a period is the
 *    subject teacher assigned to that class (Teaching Assignments).
 *  - No two periods of a class, and no two periods of a teacher, may overlap.
 *  - One-day changes: SUBSTITUTION (substitute must be free), CANCELLED, ROOM_CHANGE.
 *  - Who may edit: administrator (all classes), class teacher (own class);
 *    a teacher may also record a change for their own period.
 */
public class TimetableService {

    private final TimetableDAO dao = new TimetableDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final MasterDAO masterDAO = new MasterDAO();
    private final UserDAO userDAO = new UserDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    // ================================================================== views

    /** Monday of the week containing the date. */
    public static LocalDate weekStart(LocalDate any) {
        return any.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** Parses "yyyy-mm-dd", falling back to today. */
    public static LocalDate parseDate(String s) {
        try { return Validator.isBlank(s) ? AppClock.today() : LocalDate.parse(s.trim()); }
        catch (DateTimeParseException e) { return AppClock.today(); }
    }

    public TimetableGrid classWeek(int classId, LocalDate anyDay) throws SQLException {
        LocalDate mon = weekStart(anyDay);
        List<TimetableSlot> weekly = dao.findSlotsByClass(classId);
        Map<String, TimetableSlot> changes = index(dao.findChanges(mon, mon.plusDays(5), classId));
        List<List<TimetableSlot>> days = new ArrayList<>();
        for (int i = 0; i < 6; i++) days.add(resolveDay(weekly, changes, mon.plusDays(i)));
        return new TimetableGrid(mon, days, AppClock.today());
    }

    public TimetableGrid teacherWeek(int teacherId, LocalDate anyDay) throws SQLException {
        LocalDate mon = weekStart(anyDay);
        List<TimetableSlot> weekly = dao.findSlotsByTeacher(teacherId);
        List<TimetableSlot> weekChanges = dao.findChanges(mon, mon.plusDays(5), null);
        Map<String, TimetableSlot> changes = index(weekChanges);
        List<List<TimetableSlot>> days = new ArrayList<>();
        for (int i = 0; i < 6; i++) days.add(teacherDay(teacherId, weekly, changes, weekChanges, mon.plusDays(i)));
        return new TimetableGrid(mon, days, AppClock.today());
    }

    /** A class's periods on one date with that date's changes applied. */
    public List<TimetableSlot> classDay(int classId, LocalDate date) throws SQLException {
        return resolveDay(dao.findSlotsByClass(classId), index(dao.findChanges(date, date, classId)), date);
    }

    /** A teacher's periods on one date: own periods (with changes) + periods they are covering. */
    public List<TimetableSlot> teacherDay(int teacherId, LocalDate date) throws SQLException {
        List<TimetableSlot> dayChanges = dao.findChanges(date, date, null);
        return teacherDay(teacherId, dao.findSlotsByTeacher(teacherId), index(dayChanges), dayChanges, date);
    }

    /** Changes from today onwards for the next n days (admin overview / dashboards). */
    public List<TimetableSlot> upcomingChanges(Integer classId, int days) throws SQLException {
        LocalDate today = AppClock.today();
        return dao.findChanges(today, today.plusDays(days), classId);
    }

    // ================================================================== permissions

    /** Administrator, or class teacher of the class. */
    public boolean canManageClass(User u, int classId) throws SQLException {
        if (u.getRole() == Role.ADMIN) return true;
        if (u.getRole() != Role.TEACHER) return false;
        SchoolClass c = masterDAO.findClass(classId);
        return c != null && c.getTeacherId() != null && c.getTeacherId() == u.getUserId();
    }

    /** Administrator, class teacher, or the teacher who takes the period. */
    public boolean canChangeSlot(User u, TimetableSlot slot) throws SQLException {
        if (u.getRole() == Role.TEACHER && slot.getTeacherId() == u.getUserId()) return true;
        return canManageClass(u, slot.getClassId());
    }

    /** Classes whose weekly timetable this user may edit. */
    public List<SchoolClass> manageableClasses(User u) throws SQLException {
        List<SchoolClass> list = new ArrayList<>();
        for (SchoolClass c : masterDAO.findClasses()) if (canManageClass(u, c.getClassId())) list.add(c);
        return list;
    }

    // ================================================================== weekly timetable editing

    /** Adds a weekly period. Returns an error message, or null on success. */
    public String addSlot(User u, Integer classId, Integer day, String start, String end,
                          Integer subjectId, String room) throws SQLException {
        if (classId == null || !canManageClass(u, classId)) return "You cannot edit this class's timetable.";
        if (day == null || day < 1 || day > 6) return "Please choose a day (Monday to Saturday).";
        if (subjectId == null) return "Please choose a subject.";
        LocalTime s, e;
        try { s = LocalTime.parse(start); e = LocalTime.parse(end); }
        catch (DateTimeParseException | NullPointerException ex) { return "Please enter valid start and end times."; }
        if (!s.isBefore(e)) return "End time must be after start time.";
        room = Validator.trim(room);
        if (room != null && room.length() > 30) return "Room name is too long.";

        Integer teacherId = assignmentDAO.findTeacherFor(classId, subjectId);
        if (teacherId == null)
            return "No teacher is assigned to this subject for the class. Add it under Teaching Assignments first.";

        TimetableSlot clash = dao.findClassOverlap(classId, day, s, e, 0);
        if (clash != null)
            return "Clash: the class already has " + clash.getSubjectName() + " at " + clash.getTimeLabel() + " on " + clash.getDayName() + ".";
        clash = dao.findTeacherOverlap(teacherId, day, s, e, 0);
        if (clash != null)
            return "Clash: " + clash.getTeacherName() + " already teaches " + clash.getClassName() + " at "
                    + clash.getTimeLabel() + " on " + clash.getDayName() + ".";

        TimetableSlot slot = new TimetableSlot();
        slot.setClassId(classId);
        slot.setDayOfWeek(day);
        slot.setStartTime(s);
        slot.setEndTime(e);
        slot.setSubjectId(subjectId);
        slot.setTeacherId(teacherId);
        slot.setRoom(Validator.isBlank(room) ? null : room);
        dao.insertSlot(slot);
        return null;
    }

    public String deleteSlot(User u, int slotId) throws SQLException {
        TimetableSlot slot = dao.findSlot(slotId);
        if (slot == null) return "Period not found.";
        if (!canManageClass(u, slot.getClassId())) return "You cannot edit this class's timetable.";
        dao.deleteSlot(slotId);
        return null;
    }

    // ================================================================== one-day changes

    /** Records (or replaces) a change for one period on one date. Returns an error, or null. */
    public String saveChange(User u, int slotId, LocalDate date, String type, Integer substituteId,
                             String newRoom, String note) throws SQLException {
        TimetableSlot slot = dao.findSlot(slotId);
        if (slot == null) return "Period not found.";
        if (!canChangeSlot(u, slot)) return "You cannot change this period.";
        if (date == null || date.isBefore(AppClock.today())) return "Changes can only be made for today or a future date.";
        if (date.getDayOfWeek().getValue() != slot.getDayOfWeek())
            return "This period is on " + slot.getDayName() + "s; please choose a " + slot.getDayName() + ".";
        note = Validator.trim(note);
        if (note != null && note.length() > 300) return "Note is too long (max 300 characters).";
        newRoom = Validator.trim(newRoom);

        if (TimetableSlot.SUBSTITUTION.equals(type)) {
            if (substituteId == null) return "Please choose the substitute teacher.";
            if (substituteId == slot.getTeacherId()) return "The substitute must be a different teacher.";
            User sub = userDAO.findById(substituteId);
            if (!(sub instanceof Teacher) || !sub.isActive()) return "Please choose an active teacher as substitute.";
            for (TimetableSlot busy : teacherDay(substituteId, date)) {
                // a period that is cancelled, or handed to someone else that day, does not keep them busy
                boolean freed = busy.isCancelled() || (busy.isSubstituted() && !busy.isCovering());
                if (busy.getSlotId() != slotId && !freed
                        && busy.overlaps(slot.getStartTime(), slot.getEndTime())) {
                    return sub.getName() + " is not free: they have " + busy.getClassName() + " "
                            + busy.getSubjectName() + " at " + busy.getTimeLabel() + " that day.";
                }
            }
            newRoom = null;
        } else if (TimetableSlot.ROOM_CHANGE.equals(type)) {
            if (Validator.isBlank(newRoom)) return "Please enter the new room.";
            if (newRoom.length() > 30) return "Room name is too long.";
            substituteId = null;
        } else if (TimetableSlot.CANCELLED.equals(type)) {
            substituteId = null;
            newRoom = null;
        } else {
            return "Please choose the type of change.";
        }

        dao.saveChange(slotId, date, type, substituteId, Validator.isBlank(newRoom) ? null : newRoom,
                Validator.isBlank(note) ? null : note, u.getUserId());

        // Inform everyone affected
        TimetableSlot changed = dao.findChange(slotId, date);
        String msg = "Timetable change on " + changed.getDateLabel() + ", " + changed.getTimeLabel() + " ("
                + slot.getSubjectName() + ", " + slot.getClassName() + "): " + changed.getChangeLabel()
                + (changed.getChangeNote() == null ? "" : " - " + changed.getChangeNote());
        String week = "?week=" + date;
        notificationDAO.notifyClassStudents(slot.getClassId(), msg, "/timetable" + week, u.getUserId());
        if (slot.getTeacherId() != u.getUserId())
            notificationDAO.create(slot.getTeacherId(), msg, "/timetable/my" + week);
        if (substituteId != null && substituteId != u.getUserId())
            notificationDAO.create(substituteId, "You are substituting: " + msg, "/timetable/my" + week);
        return null;
    }

    /** Removes a change so the regular period applies again. */
    public String deleteChange(User u, int changeId) throws SQLException {
        TimetableSlot ch = dao.findChangeById(changeId);
        if (ch == null) return "Change not found.";
        if (!canChangeSlot(u, ch)) return "You cannot change this period.";
        dao.deleteChange(changeId);
        String msg = "Timetable change withdrawn: " + ch.getSubjectName() + " (" + ch.getClassName() + ") on "
                + ch.getDateLabel() + ", " + ch.getTimeLabel() + " will run as usual with " + ch.getTeacherName() + ".";
        notificationDAO.notifyClassStudents(ch.getClassId(), msg, "/timetable?week=" + ch.getDate(), u.getUserId());
        if (ch.getSubstituteTeacherId() != null && ch.getSubstituteTeacherId() != u.getUserId())
            notificationDAO.create(ch.getSubstituteTeacherId(), msg, "/timetable/my?week=" + ch.getDate());
        return null;
    }

    public TimetableSlot findSlot(int id) throws SQLException { return dao.findSlot(id); }
    public TimetableSlot findChange(int slotId, LocalDate date) throws SQLException { return dao.findChange(slotId, date); }
    public List<TimetableSlot> weeklySlots(int classId) throws SQLException { return dao.findSlotsByClass(classId); }

    // ================================================================== helpers

    private static String key(int slotId, LocalDate d) { return slotId + "|" + d; }

    private static Map<String, TimetableSlot> index(List<TimetableSlot> changes) {
        Map<String, TimetableSlot> m = new HashMap<>();
        for (TimetableSlot c : changes) m.put(key(c.getSlotId(), c.getDate()), c);
        return m;
    }

    private static List<TimetableSlot> resolveDay(List<TimetableSlot> weekly, Map<String, TimetableSlot> changes, LocalDate d) {
        int dow = d.getDayOfWeek().getValue();
        List<TimetableSlot> out = new ArrayList<>();
        for (TimetableSlot s : weekly)
            if (s.getDayOfWeek() == dow) out.add(s.onDate(d, changes.get(key(s.getSlotId(), d))));
        return out;
    }

    private static List<TimetableSlot> teacherDay(int teacherId, List<TimetableSlot> weekly,
                                                  Map<String, TimetableSlot> changes,
                                                  List<TimetableSlot> allChanges, LocalDate d) {
        List<TimetableSlot> out = resolveDay(weekly, changes, d);
        for (TimetableSlot c : allChanges) {
            if (c.getDate().equals(d) && c.isSubstituted()
                    && c.getSubstituteTeacherId() != null && c.getSubstituteTeacherId() == teacherId) {
                TimetableSlot cover = c.onDate(d, c);
                cover.setCovering(true);
                out.add(cover);
            }
        }
        out.sort(Comparator.comparing(TimetableSlot::getStartTime));
        return out;
    }
}
