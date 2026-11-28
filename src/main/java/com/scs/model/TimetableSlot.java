package com.scs.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * UML/ER: Timetable.  One period of a class's weekly timetable.
 * When shown for a specific date, the change fields hold that day's change (if any).
 */
public class TimetableSlot {

    public static final String SUBSTITUTION = "SUBSTITUTION";
    public static final String CANCELLED = "CANCELLED";
    public static final String ROOM_CHANGE = "ROOM_CHANGE";

    public static final String[] DAY_NAMES = {"", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");

    // weekly slot
    private int slotId;
    private int classId;
    private String className;
    private int dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private int subjectId;
    private String subjectName;
    private int teacherId;
    private String teacherName;
    private String room;

    // change on a specific date (optional)
    private LocalDate date;
    private Integer changeId;
    private String changeType;
    private Integer substituteTeacherId;
    private String substituteName;
    private String newRoom;
    private String changeNote;
    private String changedByName;

    /** True when shown in a teacher's schedule because they are covering someone else's period. */
    private boolean covering;

    /** Copy of the weekly slot for a given date, with that date's change applied (change may be null). */
    public TimetableSlot onDate(LocalDate d, TimetableSlot change) {
        TimetableSlot s = new TimetableSlot();
        s.slotId = slotId; s.classId = classId; s.className = className; s.dayOfWeek = dayOfWeek;
        s.startTime = startTime; s.endTime = endTime; s.subjectId = subjectId; s.subjectName = subjectName;
        s.teacherId = teacherId; s.teacherName = teacherName; s.room = room;
        s.date = d;
        if (change != null) {
            s.changeId = change.changeId; s.changeType = change.changeType;
            s.substituteTeacherId = change.substituteTeacherId; s.substituteName = change.substituteName;
            s.newRoom = change.newRoom; s.changeNote = change.changeNote; s.changedByName = change.changedByName;
        }
        return s;
    }

    public boolean overlaps(LocalTime start, LocalTime end) {
        return startTime.isBefore(end) && endTime.isAfter(start);
    }

    // ---------------------------------------------------------------- derived values for JSP
    public boolean isChanged()     { return changeType != null; }
    public boolean isCancelled()   { return CANCELLED.equals(changeType); }
    public boolean isSubstituted() { return SUBSTITUTION.equals(changeType); }
    public boolean isRoomChanged() { return ROOM_CHANGE.equals(changeType); }

    /** Teacher actually taking the period on this date. */
    public String getEffectiveTeacherName() { return isSubstituted() ? substituteName : teacherName; }
    public String getEffectiveRoom() { return isRoomChanged() && newRoom != null ? newRoom : room; }

    public String getTimeLabel() { return startTime.format(HM) + " - " + endTime.format(HM); }
    public String getStartLabel() { return startTime.format(HM); }
    public String getEndLabel() { return endTime.format(HM); }
    public String getDayName() { return DAY_NAMES[dayOfWeek]; }
    public String getDateLabel() { return date == null ? "" : date.format(DATE); }
    public String getDateIso() { return date == null ? "" : date.toString(); }

    public String getChangeLabel() {
        if (changeType == null) return "";
        switch (changeType) {
            case CANCELLED:    return "Cancelled";
            case SUBSTITUTION: return "Substitute: " + substituteName;
            default:           return "Room changed to " + newRoom;
        }
    }

    // ---------------------------------------------------------------- getters / setters
    public int getSlotId() { return slotId; }
    public void setSlotId(int slotId) { this.slotId = slotId; }
    public int getClassId() { return classId; }
    public void setClassId(int classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public int getSubjectId() { return subjectId; }
    public void setSubjectId(int subjectId) { this.subjectId = subjectId; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public int getTeacherId() { return teacherId; }
    public void setTeacherId(int teacherId) { this.teacherId = teacherId; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public Integer getChangeId() { return changeId; }
    public void setChangeId(Integer changeId) { this.changeId = changeId; }
    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }
    public Integer getSubstituteTeacherId() { return substituteTeacherId; }
    public void setSubstituteTeacherId(Integer substituteTeacherId) { this.substituteTeacherId = substituteTeacherId; }
    public String getSubstituteName() { return substituteName; }
    public void setSubstituteName(String substituteName) { this.substituteName = substituteName; }
    public String getNewRoom() { return newRoom; }
    public void setNewRoom(String newRoom) { this.newRoom = newRoom; }
    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }
    public String getChangedByName() { return changedByName; }
    public void setChangedByName(String changedByName) { this.changedByName = changedByName; }
    public boolean isCovering() { return covering; }
    public void setCovering(boolean covering) { this.covering = covering; }
}
