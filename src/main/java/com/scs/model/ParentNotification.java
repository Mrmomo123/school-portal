package com.scs.model;

import java.sql.Timestamp;

/** One message to a parent in the outbox (delivery log). */
public class ParentNotification {
    private int notificationId;
    private Integer remarkId;
    private int studentId;
    private String studentName;
    private String className;
    private String phone;
    private String message;
    private String status;
    private boolean simulated;
    private int attempts;
    private String providerResponse;
    private Timestamp createdAt;
    private Timestamp sentAt;

    public String getStatusColor() {
        switch (status) {
            case "SENT": return "green";
            case "FAILED": return "red";
            case "SKIPPED": return "";
            default: return "orange";
        }
    }

    public int getNotificationId() { return notificationId; }
    public void setNotificationId(int notificationId) { this.notificationId = notificationId; }
    public Integer getRemarkId() { return remarkId; }
    public void setRemarkId(Integer remarkId) { this.remarkId = remarkId; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isSimulated() { return simulated; }
    public void setSimulated(boolean simulated) { this.simulated = simulated; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public String getProviderResponse() { return providerResponse; }
    public void setProviderResponse(String providerResponse) { this.providerResponse = providerResponse; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getSentAt() { return sentAt; }
    public void setSentAt(Timestamp sentAt) { this.sentAt = sentAt; }
}
