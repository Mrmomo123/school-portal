package com.scs.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** UT-MO: behaviour of model classes. */
class ModelTest {

    @Test @DisplayName("UT-MO-01 Role labels and home pages (inheritance / polymorphism)")
    void roles() {
        Student s = new Student();
        assertEquals("Student", s.getRoleLabel());
        assertEquals("Class Representative", new ClassRepresentative().getRoleLabel());
        assertEquals(Role.STUDENT, new ClassRepresentative().getRole());
        assertEquals("/admin/dashboard", new Administrator().getRole().home());
        assertEquals("/teacher/dashboard", new Teacher().getRole().home());
    }

    @Test @DisplayName("UT-MO-02 Note file size label")
    void noteSize() {
        Note n = new Note();
        n.setFileSize(512); assertEquals("512 B", n.getFileSizeLabel());
        n.setFileSize(2048); assertEquals("2.0 KB", n.getFileSizeLabel());
        n.setFileSize(3 * 1024 * 1024); assertEquals("3.0 MB", n.getFileSizeLabel());
    }

    @Test @DisplayName("UT-MO-03 Grievance reference, closed states and anonymous label")
    void grievance() {
        Grievance g = new Grievance();
        g.setGrievanceId(7);
        assertEquals("GRV-0007", g.getReference());
        g.setStatus("FORWARDED"); assertFalse(g.isClosed());
        g.setStatus("RESOLVED"); assertTrue(g.isClosed());
        g.setStudentName(null);
        assertEquals("Anonymous student", g.getSubmittedByLabel());
        g.setStudentName("Diya Shah"); g.setClassName("10-A");
        assertEquals("Diya Shah (10-A)", g.getSubmittedByLabel());
    }

    @Test @DisplayName("UT-MO-04 Result percentage, pass and labels")
    void result() {
        Result r = new Result();
        r.setMaxMarks(new BigDecimal("25.0"));
        r.setMarks(new BigDecimal("11.0"));
        assertEquals(44.0, r.getPercentage());
        assertTrue(r.isPassed());
        assertEquals("11", r.getMarksLabel());
        r.setMarks(new BigDecimal("8")); assertFalse(r.isPassed());
        r.setAbsent(true); assertNull(r.getPercentage());
    }

    @Test @DisplayName("UT-MO-05 Timetable slot overlap check")
    void overlap() {
        TimetableSlot s = new TimetableSlot();
        s.setStartTime(LocalTime.of(8, 0)); s.setEndTime(LocalTime.of(8, 45));
        assertTrue(s.overlaps(LocalTime.of(8, 30), LocalTime.of(9, 0)));
        assertTrue(s.overlaps(LocalTime.of(7, 0), LocalTime.of(9, 0)));
        assertFalse(s.overlaps(LocalTime.of(8, 45), LocalTime.of(9, 30)));   // back-to-back is fine
        assertFalse(s.overlaps(LocalTime.of(7, 15), LocalTime.of(8, 0)));
    }

    @Test @DisplayName("UT-MO-06 One-day change applied to a slot (substitution / room change)")
    void change() {
        TimetableSlot s = new TimetableSlot();
        s.setSlotId(5); s.setDayOfWeek(1); s.setTeacherName("Mrs. Sharma"); s.setRoom("Room 101");
        s.setStartTime(LocalTime.of(8, 0)); s.setEndTime(LocalTime.of(8, 45));
        TimetableSlot ch = new TimetableSlot();
        ch.setChangeType(TimetableSlot.SUBSTITUTION); ch.setSubstituteName("Ms. Mehta");
        TimetableSlot d = s.onDate(LocalDate.of(2026, 11, 30), ch);
        assertTrue(d.isSubstituted());
        assertEquals("Ms. Mehta", d.getEffectiveTeacherName());
        assertEquals("Substitute: Ms. Mehta", d.getChangeLabel());
        TimetableSlot room = new TimetableSlot();
        room.setChangeType(TimetableSlot.ROOM_CHANGE); room.setNewRoom("Lab");
        assertEquals("Lab", s.onDate(LocalDate.of(2026, 11, 30), room).getEffectiveRoom());
        assertEquals("Room 101", s.onDate(LocalDate.of(2026, 11, 30), null).getEffectiveRoom());
    }

    @Test @DisplayName("UT-MO-07 Week grid groups slots by time and marks today")
    void grid() {
        LocalDate mon = LocalDate.of(2026, 11, 30);
        TimetableSlot a = slot(9, 45), b = slot(8, 0);
        TimetableGrid g = new TimetableGrid(mon,
                List.of(List.of(a.onDate(mon, null), b.onDate(mon, null)), List.of(), List.of(), List.of(), List.of(), List.of()),
                mon.plusDays(2));
        assertEquals(2, g.getRows().size());
        assertEquals("08:00 - 08:45", g.getRows().get(0).getTimeLabel());   // sorted by time
        assertEquals(2, g.getTodayIndex());
        assertEquals("2026-11-23", g.getPrevWeek());
    }

    private static TimetableSlot slot(int h, int m) {
        TimetableSlot s = new TimetableSlot();
        s.setDayOfWeek(1);
        s.setStartTime(LocalTime.of(h, m)); s.setEndTime(LocalTime.of(h, m).plusMinutes(45));
        return s;
    }

    @Test @DisplayName("UT-MO-08 Notice audience label")
    void notice() {
        Notice n = new Notice();
        n.setScope(Notice.SCHOOL); assertEquals("School-wide", n.getAudienceLabel());
        n.setScope(Notice.CLASS); n.setClassName("10-A"); n.setSubjectName("Mathematics");
        assertEquals("Class 10-A \u00b7 Mathematics", n.getAudienceLabel());
    }
}
