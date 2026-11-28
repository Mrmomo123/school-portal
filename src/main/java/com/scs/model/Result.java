package com.scs.model;

import com.scs.util.GradeUtil;

import java.math.BigDecimal;
import java.sql.Date;

/** UML: Result.  One student's marks in one assessment (read-only for students). */
public class Result {

    private int resultId;
    private int assessmentId;
    private int studentId;
    private String studentName;
    private String rollNumber;
    private BigDecimal marks;
    private boolean absent;
    private String grade;
    private String remarks;
    private boolean entered;          // false = no marks entered yet (marks-entry grid)

    // assessment details (student view)
    private String assessmentTitle;
    private String examType;
    private Date examDate;
    private String subjectName;
    private BigDecimal maxMarks;
    private Double classAverage;
    private BigDecimal classHighest;

    public Double getPercentage() {
        if (absent || marks == null || maxMarks == null) return null;
        return GradeUtil.percent(marks.doubleValue(), maxMarks.doubleValue());
    }
    public boolean isPassed() { Double p = getPercentage(); return p != null && p >= GradeUtil.PASS_PERCENT; }
    public String getMarksLabel() { return marks == null ? "" : marks.stripTrailingZeros().toPlainString(); }
    public String getMaxMarksLabel() { return maxMarks == null ? "" : maxMarks.stripTrailingZeros().toPlainString(); }
    public String getTypeLabel() { return Assessment.TYPES.getOrDefault(examType, examType); }

    public int getResultId() { return resultId; }
    public void setResultId(int resultId) { this.resultId = resultId; }
    public int getAssessmentId() { return assessmentId; }
    public void setAssessmentId(int assessmentId) { this.assessmentId = assessmentId; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public BigDecimal getMarks() { return marks; }
    public void setMarks(BigDecimal marks) { this.marks = marks; }
    public boolean isAbsent() { return absent; }
    public void setAbsent(boolean absent) { this.absent = absent; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public boolean isEntered() { return entered; }
    public void setEntered(boolean entered) { this.entered = entered; }
    public String getAssessmentTitle() { return assessmentTitle; }
    public void setAssessmentTitle(String assessmentTitle) { this.assessmentTitle = assessmentTitle; }
    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }
    public Date getExamDate() { return examDate; }
    public void setExamDate(Date examDate) { this.examDate = examDate; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public BigDecimal getMaxMarks() { return maxMarks; }
    public void setMaxMarks(BigDecimal maxMarks) { this.maxMarks = maxMarks; }
    public Double getClassAverage() { return classAverage; }
    public void setClassAverage(Double classAverage) { this.classAverage = classAverage; }
    public BigDecimal getClassHighest() { return classHighest; }
    public void setClassHighest(BigDecimal classHighest) { this.classHighest = classHighest; }
}
