package com.scs.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** UT-PW: password hashing (PBKDF2). */
class PasswordUtilTest {

    @Test @DisplayName("UT-PW-01 Hash has format iterations:salt:hash and is not the plain password")
    void hashFormat() {
        String h = PasswordUtil.hash("Secret123");
        assertEquals(3, h.split(":").length);
        assertTrue(h.startsWith("65536:"));
        assertFalse(h.contains("Secret123"));
    }

    @Test @DisplayName("UT-PW-02 Correct password verifies")
    void verifyCorrect() { assertTrue(PasswordUtil.verify("Secret123", PasswordUtil.hash("Secret123"))); }

    @Test @DisplayName("UT-PW-03 Wrong password is rejected")
    void verifyWrong() { assertFalse(PasswordUtil.verify("secret123", PasswordUtil.hash("Secret123"))); }

    @Test @DisplayName("UT-PW-04 Same password gives different hashes (random salt)")
    void saltIsRandom() { assertNotEquals(PasswordUtil.hash("Secret123"), PasswordUtil.hash("Secret123")); }

    @Test @DisplayName("UT-PW-05 Null or malformed stored value is rejected safely")
    void malformed() {
        assertFalse(PasswordUtil.verify("x", null));
        assertFalse(PasswordUtil.verify(null, PasswordUtil.hash("x")));
        assertFalse(PasswordUtil.verify("x", "not-a-hash"));
    }

    @Test @DisplayName("UT-PW-06 Seed-data hash for Admin@123 verifies")
    void seedHash() {
        assertTrue(PasswordUtil.verify("Admin@123",
                "65536:sh5MB+y1QSiVAOAuFfJj5A==:new66NOoE3fEtGk+xxmcughcAsVwSjqglYh/tilmQUs="));
    }
}
