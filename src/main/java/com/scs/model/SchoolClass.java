package com.scs.model;

/** UML: Class  (named SchoolClass because "Class" is reserved in Java). */
public class SchoolClass {
    private int classId;
    private String className;
    private String section;
    private Integer teacherId;
    private String teacherName;

    public String getDisplayName() { return className + "-" + section; }

    public int getClassId() { return classId; }
    public void setClassId(int classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public Integer getTeacherId() { return teacherId; }
    public void setTeacherId(Integer teacherId) { this.teacherId = teacherId; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
}
