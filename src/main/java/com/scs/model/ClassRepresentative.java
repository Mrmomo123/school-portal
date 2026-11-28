package com.scs.model;

/**
 * UML: ClassRepresentative extends Student.
 * A CR can do everything a student can, plus upload notes that need teacher approval.
 */
public class ClassRepresentative extends Student {

    private static final long serialVersionUID = 1L;

    public ClassRepresentative() { setCr(true); }
}
