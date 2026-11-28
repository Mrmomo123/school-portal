package com.scs.model;

/** User roles in the system. A Class Representative is a STUDENT with isCr = true. */
public enum Role {
    STUDENT, TEACHER, ADMIN;

    /** URL area each role's pages live under. */
    public String home() {
        switch (this) {
            case TEACHER: return "/teacher/dashboard";
            case ADMIN:   return "/admin/dashboard";
            default:      return "/student/dashboard";
        }
    }
}
