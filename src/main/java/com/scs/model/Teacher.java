package com.scs.model;

/** UML: Teacher extends User. */
public class Teacher extends User {

    private static final long serialVersionUID = 1L;

    private Integer deptId;
    private String deptName;

    @Override public Role getRole() { return Role.TEACHER; }

    public Integer getDeptId() { return deptId; }
    public void setDeptId(Integer deptId) { this.deptId = deptId; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
}
