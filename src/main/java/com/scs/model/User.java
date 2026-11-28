package com.scs.model;

import java.io.Serializable;
import java.sql.Timestamp;

/** Base class for every system user (UML: User). */
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private int userId;
    private String name;
    private String email;
    private String passwordHash;
    private String phone;
    private boolean active = true;
    private Timestamp lastLogin;

    public abstract Role getRole();

    /** Label shown in the UI, e.g. "Class Representative". */
    public String getRoleLabel() {
        switch (getRole()) {
            case ADMIN:   return "Administrator";
            case TEACHER: return "Teacher";
            default:      return "Student";
        }
    }

    /** Words of the name without titles such as Mr., Mrs., Ms., Dr. */
    private String[] nameWords() {
        if (name == null) return new String[0];
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .filter(w -> !w.matches("(?i)(mr|mrs|ms|miss|dr|prof)\\.?"))
                .toArray(String[]::new);
    }

    /** First name, used in greetings ("Good morning, Rohan"). */
    public String getFirstName() {
        String[] w = nameWords();
        return w.length == 0 ? "" : w[0];
    }

    /** Up to two initials for the avatar, e.g. "Sunita Sharma" -> "SS". */
    public String getInitials() {
        String[] w = nameWords();
        if (w.length == 0) return "?";
        String i = w[0].substring(0, 1);
        if (w.length > 1) i += w[w.length - 1].substring(0, 1);
        return i.toUpperCase();
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Timestamp getLastLogin() { return lastLogin; }
    public void setLastLogin(Timestamp lastLogin) { this.lastLogin = lastLogin; }
}
