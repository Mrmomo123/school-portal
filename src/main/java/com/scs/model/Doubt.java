package com.scs.model;

import java.sql.Timestamp;

/** MODULE 4 - an academic doubt raised by a student, tagged by class and subject. */
public class Doubt {

    public static final String OPEN = "OPEN";
    public static final String RESOLVED = "RESOLVED";

    private int doubtId;
    private int classId;
    private String className;
    private int subjectId;
    private String subjectName;
    private int studentId;
    private String studentName;
    private String title;
    private String description;
    private String status = OPEN;
    private String fileName;
    private String storedName;
    private long fileSize;
    private Timestamp createdAt;
    private Timestamp resolvedAt;

    // aggregates for lists
    private int replyCount;
    private int meTooCount;
    private boolean teacherReplied;
    private boolean meTooByMe;

    public boolean isResolved() { return RESOLVED.equals(status); }
    public boolean isHasFile() { return storedName != null; }
    public String getFileSizeLabel() {
        if (fileSize < 1024) return fileSize + " B";
        if (fileSize < 1024 * 1024) return String.format("%.1f KB", fileSize / 1024.0);
        return String.format("%.1f MB", fileSize / (1024.0 * 1024));
    }

    public int getDoubtId() { return doubtId; }
    public void setDoubtId(int doubtId) { this.doubtId = doubtId; }
    public int getClassId() { return classId; }
    public void setClassId(int classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public int getSubjectId() { return subjectId; }
    public void setSubjectId(int subjectId) { this.subjectId = subjectId; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Timestamp resolvedAt) { this.resolvedAt = resolvedAt; }
    public int getReplyCount() { return replyCount; }
    public void setReplyCount(int replyCount) { this.replyCount = replyCount; }
    public int getMeTooCount() { return meTooCount; }
    public void setMeTooCount(int meTooCount) { this.meTooCount = meTooCount; }
    public boolean isTeacherReplied() { return teacherReplied; }
    public void setTeacherReplied(boolean teacherReplied) { this.teacherReplied = teacherReplied; }
    public boolean isMeTooByMe() { return meTooByMe; }
    public void setMeTooByMe(boolean meTooByMe) { this.meTooByMe = meTooByMe; }
}
