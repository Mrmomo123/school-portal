package com.scs.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** UT-SV: pure logic inside the service layer. */
class ServiceLogicTest {

    @Test @DisplayName("UT-SV-01 Parent phone normalised to +91 format")
    void phone() {
        assertEquals("+919876543210", RemarkService.normalizePhone("9876543210"));
        assertEquals("+919876543210", RemarkService.normalizePhone("098765 43210"));
        assertEquals("+919876543210", RemarkService.normalizePhone("+91-98765-43210"));
        assertEquals("+919876543210", RemarkService.normalizePhone("919876543210"));
        assertEquals("+447700900123", RemarkService.normalizePhone("+44 7700 900123"));
    }

    @Test @DisplayName("UT-SV-02 Invalid parent phones rejected (SMS skipped)")
    void badPhone() {
        assertNull(RemarkService.normalizePhone(null));
        assertNull(RemarkService.normalizePhone("12345"));
        assertNull(RemarkService.normalizePhone("1234567890"));    // Indian mobiles start with 6-9
    }

    @Test @DisplayName("UT-SV-03 Week start is the Monday of the week")
    void weekStart() {
        assertEquals(LocalDate.of(2026, 11, 23), TimetableService.weekStart(LocalDate.of(2026, 11, 28)));
        assertEquals(LocalDate.of(2026, 11, 30), TimetableService.weekStart(LocalDate.of(2026, 11, 30)));
    }

    @Test @DisplayName("UT-SV-04 Bad date parameter falls back to today")
    void parseDate() {
        assertEquals(LocalDate.of(2026, 1, 5), TimetableService.parseDate("2026-01-05"));
        assertNotNull(TimetableService.parseDate("not-a-date"));
        assertNotNull(TimetableService.parseDate(null));
    }
}
