package com.scs.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;

/** A test / examination of one subject in one class. */
public class Assessment {

    public static final Map<String, String> TYPES = new LinkedHashMap<>();
    static {
        TYPES.put("CLASS_TEST", "Class Test");
        TYPES.put("UNIT_TEST", "Unit Test");
        TYPES.put("MID_TERM", "Mid-Term Examination");
        TYPES.put("FINAL", "Final Examination");
    }

    private int assessmentId;
    private int classId;
    private String className;
    private int subjectId;
    private String subjectName;
    private String title;
    private String examType = "UNIT_TEST";
    private Date examDate;
    private BigDecimal maxMarks;
    private boolean published;
    private Timestamp publishedAt;
    private int createdBy;
    private String createdByName;

    // statistics (filled by the DAO)
    private int studentCount;
    private int enteredCount;
    private int absentCount;
    private int passCount;
    private Double average;
    private BigDecimal highest;
    private BigDecimal lowest;

    public String getTypeLabel() { return TYPES.getOrDefault(examType, examType); }
    public String getMaxMarksLabel() { return maxMarks == null ? "" : maxMarks.stripTrailingZeros().toPlainString(); }
    public boolean isComplete() { return studentCount > 0 && enteredCount >= studentCount; }

    public int getAssessmentId() { return assessmentId; }
    public void setAssessmentId(int assessmentId) { this.assessmentId = assessmentId; }
    public int getClassId() { return classId; }
    public void setClassId(int classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public int getSubjectId() { return subjectId; }
    public void setSubjectId(int subjectId) { this.subjectId = subjectId; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }
    public Date getExamDate() { return examDate; }
    public void setExamDate(Date examDate) { this.examDate = examDate; }
    public BigDecimal getMaxMarks() { return maxMarks; }
    public void setMaxMarks(BigDecimal maxMarks) { this.maxMarks = maxMarks; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public Timestamp getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Timestamp publishedAt) { this.publishedAt = publishedAt; }
    public int getCreatedBy() { return createdBy; }
    public void setCreatedBy(int createdBy) { this.createdBy = createdBy; }
    public String getCreatedByName() { return createdByName; }
    public void setCreatedByName(String createdByName) { this.createdByName = createdByName; }
    public int getStudentCount() { return studentCount; }
    public void setStudentCount(int studentCount) { this.studentCount = studentCount; }
    public int getEnteredCount() { return enteredCount; }
    public void setEnteredCount(int enteredCount) { this.enteredCount = enteredCount; }
    public int getAbsentCount() { return absentCount; }
    public void setAbsentCount(int absentCount) { this.absentCount = absentCount; }
    public int getPassCount() { return passCount; }
    public void setPassCount(int passCount) { this.passCount = passCount; }
    public Double getAverage() { return average; }
    public void setAverage(Double average) { this.average = average; }
    public BigDecimal getHighest() { return highest; }
    public void setHighest(BigDecimal highest) { this.highest = highest; }
    public BigDecimal getLowest() { return lowest; }
    public void setLowest(BigDecimal lowest) { this.lowest = lowest; }
}
