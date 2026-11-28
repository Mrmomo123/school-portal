package com.scs.model;

import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** UML: Grievance.  Submitted by a student (optionally anonymous), handled by the administrator. */
public class Grievance {

    public static final Map<String, String> CATEGORIES = new LinkedHashMap<>();
    public static final Map<String, String> STATUSES = new LinkedHashMap<>();
    /** Authorities the administrator can route a grievance to. */
    public static final List<String> AUTHORITIES = List.of(
            "Principal", "Academic Coordinator", "Examination Cell", "Maintenance Department",
            "Transport In-charge", "Canteen Committee", "Discipline Committee", "Class Teacher");
    static {
        CATEGORIES.put("ACADEMIC", "Academic");
        CATEGORIES.put("INFRASTRUCTURE", "Infrastructure");
        CATEGORIES.put("TRANSPORT", "Transport");
        CATEGORIES.put("CANTEEN", "Canteen / Drinking water");
        CATEGORIES.put("SAFETY", "Safety / Behaviour");
        CATEGORIES.put("OTHER", "Other");

        STATUSES.put("SUBMITTED", "Submitted");
        STATUSES.put("UNDER_REVIEW", "Under Review");
        STATUSES.put("FORWARDED", "Forwarded");
        STATUSES.put("RESOLVED", "Resolved");
        STATUSES.put("REJECTED", "Rejected");
        STATUSES.put("WITHDRAWN", "Withdrawn");
    }

    private int grievanceId;
    private int studentId;           // never shown in any view
    private String studentName;      // null when anonymous (masked for the viewer)
    private String className;        // null when anonymous
    private String title;
    private String description;
    private String category;
    private boolean anonymous;
    private String status = "SUBMITTED";
    private String priority = "MEDIUM";
    private String routedTo;
    private String fileName;
    private String storedName;
    private long fileSize;
    private Timestamp submissionDate;
    private Timestamp updatedAt;
    private Timestamp closedAt;

    public boolean isClosed() { return "RESOLVED".equals(status) || "REJECTED".equals(status) || "WITHDRAWN".equals(status); }
    public String getCategoryLabel() { return CATEGORIES.getOrDefault(category, category); }
    public String getStatusLabel() { return STATUSES.getOrDefault(status, status); }
    /** CSS badge colour for the status. */
    public String getStatusColor() {
        switch (status) {
            case "RESOLVED": return "green";
            case "REJECTED": case "WITHDRAWN": return "red";
            case "SUBMITTED": return "orange";
            default: return "";
        }
    }
    public String getSubmittedByLabel() {
        return studentName == null ? "Anonymous student" : studentName + (className == null ? "" : " (" + className + ")");
    }
    /** Ticket number shown to users, e.g. GRV-0007. */
    public String getReference() { return String.format("GRV-%04d", grievanceId); }
    public boolean isHasFile() { return storedName != null; }
    public String getFileSizeLabel() {
        if (fileSize < 1024) return fileSize + " B";
        if (fileSize < 1024 * 1024) return String.format("%.1f KB", fileSize / 1024.0);
        return String.format("%.1f MB", fileSize / (1024.0 * 1024));
    }

    public int getGrievanceId() { return grievanceId; }
    public void setGrievanceId(int grievanceId) { this.grievanceId = grievanceId; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public boolean isAnonymous() { return anonymous; }
    public void setAnonymous(boolean anonymous) { this.anonymous = anonymous; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getRoutedTo() { return routedTo; }
    public void setRoutedTo(String routedTo) { this.routedTo = routedTo; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public Timestamp getSubmissionDate() { return submissionDate; }
    public void setSubmissionDate(Timestamp submissionDate) { this.submissionDate = submissionDate; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
    public Timestamp getClosedAt() { return closedAt; }
    public void setClosedAt(Timestamp closedAt) { this.closedAt = closedAt; }
}
