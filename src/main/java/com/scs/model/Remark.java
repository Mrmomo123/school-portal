package com.scs.model;

import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;

/** MODULE 7 - a teacher's remark on a student (digital school diary entry). */
public class Remark {

    public static final Map<String, String> TYPES = new LinkedHashMap<>();
    static {
        TYPES.put("APPRECIATION", "Appreciation");
        TYPES.put("ACADEMIC", "Academic");
        TYPES.put("HOMEWORK", "Homework");
        TYPES.put("BEHAVIOUR", "Behaviour");
        TYPES.put("ATTENDANCE", "Attendance");
        TYPES.put("GENERAL", "General");
    }

    private int remarkId;
    private int studentId;
    private String studentName;
    private String rollNumber;
    private String className;
    private int teacherId;
    private String teacherName;
    private Integer subjectId;
    private String subjectName;
    private String remarkType;
    private String content;
    private boolean notifyParent;
    private Timestamp createdAt;
    private Timestamp seenAt;
    private String smsStatus;        // latest parent-notification status
    private boolean smsSimulated;

    public String getTypeLabel() { return TYPES.getOrDefault(remarkType, remarkType); }
    public String getTypeColor() {
        switch (remarkType) {
            case "APPRECIATION": return "green";
            case "BEHAVIOUR": case "HOMEWORK": case "ATTENDANCE": return "orange";
            default: return "";
        }
    }
    public boolean isSeen() { return seenAt != null; }
    /** Teachers may delete their own remark within 24 hours. */
    public boolean isDeletable() { return createdAt != null && System.currentTimeMillis() - createdAt.getTime() < 24L * 3600 * 1000; }

    public int getRemarkId() { return remarkId; }
    public void setRemarkId(int remarkId) { this.remarkId = remarkId; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public int getTeacherId() { return teacherId; }
    public void setTeacherId(int teacherId) { this.teacherId = teacherId; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public Integer getSubjectId() { return subjectId; }
    public void setSubjectId(Integer subjectId) { this.subjectId = subjectId; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public String getRemarkType() { return remarkType; }
    public void setRemarkType(String remarkType) { this.remarkType = remarkType; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isNotifyParent() { return notifyParent; }
    public void setNotifyParent(boolean notifyParent) { this.notifyParent = notifyParent; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
    public Timestamp getSeenAt() { return seenAt; }
    public void setSeenAt(Timestamp seenAt) { this.seenAt = seenAt; }
    public String getSmsStatus() { return smsStatus; }
    public void setSmsStatus(String smsStatus) { this.smsStatus = smsStatus; }
    public boolean isSmsSimulated() { return smsSimulated; }
    public void setSmsSimulated(boolean smsSimulated) { this.smsSimulated = smsSimulated; }
}
