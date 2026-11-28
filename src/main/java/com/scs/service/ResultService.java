package com.scs.service;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.NotificationDAO;
import com.scs.dao.ResultDAO;
import com.scs.model.*;
import com.scs.util.GradeUtil;
import com.scs.util.Validator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * MODULE 6 - Result rules (synopsis 11.6).
 *  - Results are uploaded by the subject teacher (or the administrator), stored subject-wise and student-wise.
 *  - Students only see their OWN results, only after the assessment is published, and can never modify them.
 *  - Grade is calculated from the percentage (CBSE 9-point scale).
 */
public class ResultService {

    private static final BigDecimal MAX_ALLOWED = new BigDecimal("1000");

    private final ResultDAO dao = new ResultDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** Outcome of saving marks: list of errors (empty = saved). */
    public static final class MarksResult {
        public final List<String> errors = new ArrayList<>();
        public List<Result> sheet;          // what the user submitted (to redisplay on error)
        public int saved;
    }

    // ================================================================== permissions

    public boolean canManage(User u, int classId, int subjectId) throws SQLException {
        if (u.getRole() == Role.ADMIN) return assignmentDAO.findTeacherFor(classId, subjectId) != null;
        return u.getRole() == Role.TEACHER && assignmentDAO.teaches(u.getUserId(), classId, subjectId);
    }

    public boolean canManage(User u, Assessment a) throws SQLException {
        return u.getRole() == Role.ADMIN || canManage(u, a.getClassId(), a.getSubjectId());
    }

    // ================================================================== assessments

    /** Creates or updates an assessment. Returns an error, or null (a.assessmentId is set on create). */
    public String saveAssessment(User u, Assessment a, Assessment existing, String combo, String date, String max)
            throws SQLException {
        a.setTitle(Validator.trim(a.getTitle()));
        if (existing == null) {
            if (combo == null || !combo.matches("\\d+:\\d+")) return "Please choose the class and subject.";
            a.setClassId(Integer.parseInt(combo.split(":")[0]));
            a.setSubjectId(Integer.parseInt(combo.split(":")[1]));
            if (!canManage(u, a.getClassId(), a.getSubjectId())) return "You can only add results for subjects you teach.";
        } else {
            a.setAssessmentId(existing.getAssessmentId());
            a.setClassId(existing.getClassId());
            a.setSubjectId(existing.getSubjectId());
            if (!canManage(u, existing)) return "You cannot edit this assessment.";
        }
        if (Validator.isBlank(a.getTitle())) return "Please enter a title, e.g. \"Unit Test 1\".";
        if (a.getTitle().length() > 100) return "Title is too long (max 100 characters).";
        if (!Assessment.TYPES.containsKey(a.getExamType())) return "Please choose the type of assessment.";
        try {
            LocalDate d = LocalDate.parse(Validator.trim(date));
            if (d.isAfter(LocalDate.now().plusYears(1))) return "Date is too far in the future.";
            a.setExamDate(Date.valueOf(d));
        } catch (DateTimeParseException | NullPointerException e) {
            return "Please enter a valid date.";
        }
        BigDecimal m = parseMarks(max);
        if (m == null || m.signum() <= 0 || m.compareTo(MAX_ALLOWED) > 0)
            return "Maximum marks must be a number between 1 and 1000.";
        if (existing != null && existing.getEnteredCount() > 0 && m.compareTo(existing.getMaxMarks()) != 0)
            return "Maximum marks cannot be changed after marks have been entered.";
        a.setMaxMarks(m);

        if (existing == null) {
            a.setCreatedBy(u.getUserId());
            a.setAssessmentId(dao.createAssessment(a));
        } else {
            dao.updateAssessment(a);
        }
        return null;
    }

    public String delete(User u, int id) throws SQLException {
        Assessment a = dao.findAssessment(id);
        if (a == null) return "Assessment not found.";
        if (!canManage(u, a)) return "You cannot delete this assessment.";
        dao.deleteAssessment(id);
        return null;
    }

    public String setPublished(User u, int id, boolean publish) throws SQLException {
        Assessment a = dao.findAssessment(id);
        if (a == null) return "Assessment not found.";
        if (!canManage(u, a)) return "You cannot publish this assessment.";
        if (publish && a.getEnteredCount() == 0) return "Enter marks before publishing.";
        if (publish == a.isPublished()) return null;
        dao.setPublished(id, publish);
        if (publish) {
            notificationDAO.notifyClassStudents(a.getClassId(), "Results published: " + a.getTitle() + " - "
                    + a.getSubjectName() + ". View your marks in My Results.", "/results", 0);
        }
        return null;
    }

    // ================================================================== marks entry

    /** Saves the marks-entry grid (fields marks_ID, absent_ID, remarks_ID per student). All-or-nothing. */
    public MarksResult saveMarks(User u, Assessment a, HttpServletRequest req) throws SQLException {
        MarksResult out = new MarksResult();
        if (!canManage(u, a)) { out.errors.add("You cannot enter marks for this assessment."); return out; }
        List<Result> sheet = dao.findMarksSheet(a);
        Map<Integer, Result> before = snapshot(sheet);
        List<Result> toSave = new ArrayList<>();
        List<Integer> toClear = new ArrayList<>();

        for (Result r : sheet) {
            String raw = Validator.trim(req.getParameter("marks_" + r.getStudentId()));
            boolean absent = "on".equals(req.getParameter("absent_" + r.getStudentId()));
            String remarks = Validator.trim(req.getParameter("remarks_" + r.getStudentId()));
            applyEntry(a, r, raw, absent, remarks, "Roll " + r.getRollNumber(), out.errors);
            if (!r.isEntered()) { if (before.get(r.getStudentId()) != null) toClear.add(r.getStudentId()); }
            else toSave.add(r);
        }
        out.sheet = sheet;
        if (!out.errors.isEmpty()) return out;
        dao.saveMarks(a.getAssessmentId(), toSave, toClear, u.getUserId());
        out.saved = toSave.size();
        notifyChanges(a, before, sheet);
        return out;
    }

    /**
     * Imports marks from a CSV file:  roll_number,marks[,remarks]   ("AB" = absent).
     * An optional header line is skipped. Students not in the file are left unchanged.
     */
    public MarksResult importCsv(User u, Assessment a, Part part) throws SQLException, IOException {
        MarksResult out = new MarksResult();
        if (!canManage(u, a)) { out.errors.add("You cannot enter marks for this assessment."); return out; }
        if (part == null || part.getSize() == 0) { out.errors.add("Please choose a CSV file."); return out; }
        if (part.getSize() > 512 * 1024) { out.errors.add("CSV file is too large."); return out; }
        String name = part.getSubmittedFileName() == null ? "" : part.getSubmittedFileName().toLowerCase();
        if (!name.endsWith(".csv") && !name.endsWith(".txt")) { out.errors.add("Please upload a .csv file."); return out; }

        List<Result> sheet = dao.findMarksSheet(a);
        Map<Integer, Result> before = snapshot(sheet);
        Map<String, Result> byRoll = new HashMap<>();
        for (Result r : sheet) byRoll.put(r.getRollNumber().trim().toLowerCase(), r);
        Set<String> seen = new HashSet<>();
        List<Result> toSave = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(part.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int n = 0;
            while ((line = br.readLine()) != null) {
                n++;
                if (n == 1 && line.startsWith("﻿")) line = line.substring(1);    // Excel BOM
                if (line.isBlank()) continue;
                String[] cols = line.split(",", 3);
                String roll = cols[0].trim().replace("\"", "");
                if (n == 1 && roll.toLowerCase().startsWith("roll")) continue;      // header
                if (cols.length < 2) { out.errors.add("Line " + n + ": expected roll_number,marks"); continue; }
                Result r = byRoll.get(roll.toLowerCase());
                if (r == null) { out.errors.add("Line " + n + ": no active student with roll number " + roll + " in " + a.getClassName()); continue; }
                if (!seen.add(roll.toLowerCase())) { out.errors.add("Line " + n + ": roll number " + roll + " appears twice"); continue; }
                String marks = cols[1].trim().replace("\"", "");
                boolean absent = marks.equalsIgnoreCase("AB") || marks.equalsIgnoreCase("ABSENT");
                String remarks = cols.length > 2 ? cols[2].trim().replaceAll("^\"|\"$", "") : r.getRemarks();
                if (!absent && marks.isEmpty()) { out.errors.add("Line " + n + ": marks missing for roll " + roll); continue; }
                applyEntry(a, r, absent ? "" : marks, absent, remarks, "Line " + n + " (roll " + roll + ")", out.errors);
                if (r.isEntered()) toSave.add(r);
            }
        }
        out.sheet = sheet;
        if (toSave.isEmpty() && out.errors.isEmpty()) out.errors.add("The file contains no marks.");
        if (!out.errors.isEmpty()) return out;
        dao.saveMarks(a.getAssessmentId(), toSave, List.of(), u.getUserId());
        out.saved = toSave.size();
        notifyChanges(a, before, sheet);
        return out;
    }

    // ================================================================== helpers

    /** Validates one entry and fills the Result (marks, absent, grade, remarks, entered). */
    private void applyEntry(Assessment a, Result r, String raw, boolean absent, String remarks, String who, List<String> errors) {
        r.setRemarks(Validator.isBlank(remarks) ? null : remarks);
        if (remarks != null && remarks.length() > 200) errors.add(who + ": remark is too long (max 200 characters)");
        if (absent) {
            r.setAbsent(true);
            r.setMarks(null);
            r.setGrade(null);
            r.setEntered(true);
            return;
        }
        r.setAbsent(false);
        if (Validator.isBlank(raw)) {               // nothing entered -> no result for this student
            r.setMarks(null);
            r.setGrade(null);
            r.setEntered(false);
            return;
        }
        BigDecimal m = parseMarks(raw);
        if (m == null) { errors.add(who + ": \"" + raw + "\" is not a valid number"); r.setEntered(false); return; }
        if (m.signum() < 0 || m.compareTo(a.getMaxMarks()) > 0) {
            errors.add(who + ": marks must be between 0 and " + a.getMaxMarksLabel());
        }
        r.setMarks(m);
        r.setGrade(GradeUtil.gradeFor(GradeUtil.percent(m.doubleValue(), a.getMaxMarks().doubleValue())));
        r.setEntered(true);
    }

    /** Number with at most one decimal place, or null. */
    private static BigDecimal parseMarks(String s) {
        if (s == null) return null;
        s = s.trim();
        if (!s.matches("\\d{1,4}(\\.\\d)?")) return null;
        return new BigDecimal(s);
    }

    private static Map<Integer, Result> snapshot(List<Result> sheet) {
        Map<Integer, Result> m = new HashMap<>();
        for (Result r : sheet) {
            if (!r.isEntered()) { m.put(r.getStudentId(), null); continue; }
            Result c = new Result();
            c.setMarks(r.getMarks());
            c.setAbsent(r.isAbsent());
            m.put(r.getStudentId(), c);
        }
        return m;
    }

    /** After publishing, tell each student whose marks changed. */
    private void notifyChanges(Assessment a, Map<Integer, Result> before, List<Result> after) throws SQLException {
        if (!a.isPublished()) return;
        for (Result r : after) {
            Result b = before.get(r.getStudentId());
            boolean changed = b == null ? r.isEntered()
                    : !r.isEntered() || b.isAbsent() != r.isAbsent()
                      || (r.getMarks() != null && (b.getMarks() == null || r.getMarks().compareTo(b.getMarks()) != 0));
            if (changed) {
                notificationDAO.create(r.getStudentId(), "Your result for " + a.getTitle() + " - " + a.getSubjectName()
                        + " has been updated.", "/results");
            }
        }
    }
}
