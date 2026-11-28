package com.scs.filter;

import com.scs.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** UT-RB: role-based URL access rules (Module 1). */
class AuthFilterTest {

    private final User admin = new Administrator();
    private final User teacher = new Teacher();
    private final User student = new Student();
    private final User cr = new ClassRepresentative();

    @Test @DisplayName("UT-RB-01 /admin/* only for administrator")
    void adminArea() {
        assertTrue(AuthFilter.isAllowed("/admin/users", admin));
        assertFalse(AuthFilter.isAllowed("/admin/users", teacher));
        assertFalse(AuthFilter.isAllowed("/admin/users", student));
    }

    @Test @DisplayName("UT-RB-02 /teacher/* only for teachers")
    void teacherArea() {
        assertTrue(AuthFilter.isAllowed("/teacher/notes", teacher));
        assertFalse(AuthFilter.isAllowed("/teacher/notes", admin));
        assertFalse(AuthFilter.isAllowed("/teacher/notes", cr));
    }

    @Test @DisplayName("UT-RB-03 /student/* for students including CRs")
    void studentArea() {
        assertTrue(AuthFilter.isAllowed("/student/notes", student));
        assertTrue(AuthFilter.isAllowed("/student/notes", cr));
        assertFalse(AuthFilter.isAllowed("/student/notes", teacher));
    }

    @Test @DisplayName("UT-RB-04 /cr/* only for Class Representatives")
    void crArea() {
        assertTrue(AuthFilter.isAllowed("/cr/notes", cr));
        assertFalse(AuthFilter.isAllowed("/cr/notes", student));
        assertFalse(AuthFilter.isAllowed("/cr/notes", admin));
    }

    @Test @DisplayName("UT-RB-05 Shared pages open to every logged-in role")
    void shared() {
        for (User u : new User[]{admin, teacher, student, cr}) {
            assertTrue(AuthFilter.isAllowed("/notices", u));
            assertTrue(AuthFilter.isAllowed("/profile", u));
        }
    }
}
