package com.scs.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** UT-GR: CBSE 9-point grading (Module 6). */
class GradeUtilTest {

    @ParameterizedTest(name = "UT-GR-01 {0}% -> {1}")
    @DisplayName("UT-GR-01 Grade boundaries")
    @CsvSource({"100,A1", "91,A1", "90.9,A2", "81,A2", "80,B1", "71,B1", "70,B2", "61,B2",
                "60,C1", "51,C1", "50,C2", "41,C2", "40,D", "33,D", "32.9,E", "0,E"})
    void boundaries(double percent, String grade) { assertEquals(grade, GradeUtil.gradeFor(percent)); }

    @Test @DisplayName("UT-GR-02 Percentage rounded to one decimal place")
    void percent() {
        assertEquals(44.0, GradeUtil.percent(11, 25));
        assertEquals(66.7, GradeUtil.percent(2, 3));
        assertEquals(0.0, GradeUtil.percent(5, 0));
    }
}
