package com.scs.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** UT-VA: server-side input validation. */
class ValidatorTest {

    @Test @DisplayName("UT-VA-01 Valid e-mail addresses accepted")
    void validEmail() {
        assertTrue(Validator.isEmail("admin@school.edu"));
        assertTrue(Validator.isEmail("first.last+tag@mail.co.in"));
    }

    @Test @DisplayName("UT-VA-02 Invalid e-mail addresses rejected")
    void invalidEmail() {
        assertFalse(Validator.isEmail("admin@"));
        assertFalse(Validator.isEmail("admin school.edu"));
        assertFalse(Validator.isEmail(null));
    }

    @Test @DisplayName("UT-VA-03 Strong password needs 8+ chars with a letter and a digit")
    void strongPassword() {
        assertTrue(Validator.isStrongPassword("Passw0rd1"));
        assertFalse(Validator.isStrongPassword("short1"));
        assertFalse(Validator.isStrongPassword("onlyletters"));
        assertFalse(Validator.isStrongPassword("12345678"));
    }

    @Test @DisplayName("UT-VA-04 Phone: empty allowed, 7-15 digits allowed, letters rejected")
    void phone() {
        assertTrue(Validator.isPhoneOrEmpty(""));
        assertTrue(Validator.isPhoneOrEmpty("9876543210"));
        assertTrue(Validator.isPhoneOrEmpty("+91 98765-43210"));
        assertFalse(Validator.isPhoneOrEmpty("98ab76"));
    }

    @Test @DisplayName("UT-VA-05 toInt parses numbers and returns null for bad input")
    void toInt() {
        assertEquals(42, Validator.toInt(" 42 "));
        assertNull(Validator.toInt("4x2"));
        assertNull(Validator.toInt(""));
        assertNull(Validator.toInt(null));
    }

    @Test @DisplayName("UT-VA-06 isBlank treats null and whitespace as blank")
    void blank() {
        assertTrue(Validator.isBlank(null));
        assertTrue(Validator.isBlank("   "));
        assertFalse(Validator.isBlank(" a "));
    }
}
