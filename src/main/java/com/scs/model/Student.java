package com.scs.model;

/** UML: Student extends User. */
public class Student extends User {

    private static final long serialVersionUID = 1L;

    private String rollNumber;
    private int classId;
    private String className;     // display only, e.g. "10-A"
    private boolean cr;
    private String parentName;
    private String parentPhone;

    @Override public Role getRole() { return Role.STUDENT; }

    @Override public String getRoleLabel() { return cr ? "Class Representative" : "Student"; }

    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }
    public int getClassId() { return classId; }
    public void setClassId(int classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public boolean isCr() { return cr; }
    public void setCr(boolean cr) { this.cr = cr; }
    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }
    public String getParentPhone() { return parentPhone; }
    public void setParentPhone(String parentPhone) { this.parentPhone = parentPhone; }
}
