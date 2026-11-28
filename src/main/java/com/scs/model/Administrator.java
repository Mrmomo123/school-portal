package com.scs.model;

/** UML: Administrator extends User. */
public class Administrator extends User {

    private static final long serialVersionUID = 1L;

    @Override public Role getRole() { return Role.ADMIN; }
}
