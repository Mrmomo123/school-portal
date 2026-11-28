package com.scs.controller;

import com.scs.dao.AssignmentDAO;
import com.scs.dao.MasterDAO;
import com.scs.dao.ResultDAO;
import com.scs.model.*;
import com.scs.service.ResultService;
import com.scs.util.GradeUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * MODULE 6 - Results.
 *   GET  /results                     student: own published results (read-only)
 *   GET  /results/manage              teacher / admin: assessments list
 *   GET  /results/form[?id=]          POST /results/assessment/save     POST /results/assessment/delete
 *   GET  /results/marks?id=           POST /results/marks/save          POST /results/marks/upload (CSV)
 *   POST /results/publish             action=publish|unpublish
 */
@WebServlet({"/results", "/results/manage", "/results/form", "/results/assessment/save", "/results/assessment/delete",
             "/results/marks", "/results/marks/save", "/results/marks/upload", "/results/publish"})
@MultipartConfig(maxFileSize = 1024 * 1024, maxRequestSize = 2 * 1024 * 1024)
public class ResultServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ResultService service = new ResultService();
    private final ResultDAO dao = new ResultDAO();
    private final AssignmentDAO assignmentDAO = new AssignmentDAO();
    private final MasterDAO masterDAO = new MasterDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        String path = req.getServletPath();
        try {
            if (path.equals("/results")) {
                if (u instanceof Student) { studentView(req, res, (Student) u); return; }
                redirect(req, res, "/results/manage");
                return;
            }
            if (u.getRole() == Role.STUDENT) { res.sendError(403, "Results are read-only for students."); return; }
            switch (path) {
                case "/results/manage": {
                    Integer classId = intParam(req, "classId");
                    req.setAttribute("assessments", dao.findAssessments(classId, null,
                            u.getRole() == Role.TEACHER ? u.getUserId() : null));
                    req.setAttribute("classes", masterDAO.findClasses());
                    req.setAttribute("classFilter", classId);
                    render(req, res, "results/manage");
                    return;
                }
                case "/results/form": {
                    Integer id = intParam(req, "id");
                    Assessment a = new Assessment();
                    if (id != null) {
                        a = dao.findAssessment(id);
                        if (a == null) { res.sendError(404, "Assessment not found."); return; }
                        if (!service.canManage(u, a)) { res.sendError(403, "You cannot edit this assessment."); return; }
                    }
                    showForm(req, res, a);
                    return;
                }
                case "/results/marks": {
                    Assessment a = loadManaged(req, res, u);
                    if (a == null) return;
                    showSheet(req, res, a, dao.findMarksSheet(a));
                    return;
                }
                default: res.sendError(404);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        if (u.getRole() == Role.STUDENT) { res.sendError(403, "Results are read-only for students."); return; }
        String path = req.getServletPath();
        try {
            switch (path) {
                case "/results/assessment/save": {
                    Integer id = intParam(req, "id");
                    Assessment existing = id == null ? null : dao.findAssessment(id);
                    if (id != null && existing == null) { res.sendError(404); return; }
                    Assessment a = new Assessment();
                    a.setTitle(req.getParameter("title"));
                    a.setExamType(req.getParameter("examType"));
                    String err = service.saveAssessment(u, a, existing, req.getParameter("assignment"),
                            req.getParameter("examDate"), req.getParameter("maxMarks"));
                    if (err != null) {
                        req.setAttribute("error", err);
                        if (existing != null) { a.setClassName(existing.getClassName()); a.setSubjectName(existing.getSubjectName()); }
                        req.setAttribute("formDate", req.getParameter("examDate"));
                        req.setAttribute("formMax", req.getParameter("maxMarks"));
                        showForm(req, res, a);
                        return;
                    }
                    flash(req, "success", existing == null ? "Assessment created. Now enter the marks." : "Assessment updated.");
                    redirect(req, res, "/results/marks?id=" + a.getAssessmentId());
                    return;
                }
                case "/results/assessment/delete": {
                    Integer id = intParam(req, "id");
                    String err = id == null ? "Assessment not found." : service.delete(u, id);
                    flash(req, err == null ? "success" : "error", err == null ? "Assessment and its marks deleted." : err);
                    redirect(req, res, "/results/manage");
                    return;
                }
                case "/results/publish": {
                    Integer id = intParam(req, "id");
                    boolean publish = "publish".equals(req.getParameter("action"));
                    String err = id == null ? "Assessment not found." : service.setPublished(u, id, publish);
                    flash(req, err == null ? "success" : "error", err != null ? err
                            : publish ? "Results published. Students of the class have been notified."
                                      : "Results hidden from students (back to draft).");
                    redirect(req, res, "/results/marks?id=" + id);
                    return;
                }
                case "/results/marks/save":
                case "/results/marks/upload": {
                    Assessment a = loadManaged(req, res, u);
                    if (a == null) return;
                    ResultService.MarksResult r = path.endsWith("/save")
                            ? service.saveMarks(u, a, req)
                            : service.importCsv(u, a, req.getPart("csv"));
                    if (!r.errors.isEmpty()) {
                        req.setAttribute("errors", r.errors);
                        showSheet(req, res, a, r.sheet != null ? r.sheet : dao.findMarksSheet(a));
                        return;
                    }
                    flash(req, "success", "Marks saved for " + r.saved + " student(s)."
                            + (a.isPublished() ? " Students whose marks changed have been notified." : " Publish when ready."));
                    redirect(req, res, "/results/marks?id=" + a.getAssessmentId());
                    return;
                }
                default: res.sendError(405);
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private Assessment loadManaged(HttpServletRequest req, HttpServletResponse res, User u) throws SQLException, IOException {
        Integer id = intParam(req, "id");
        Assessment a = id == null ? null : dao.findAssessment(id);
        if (a == null) { res.sendError(404, "Assessment not found."); return null; }
        if (!service.canManage(u, a)) { res.sendError(403, "You can only manage results for subjects you teach."); return null; }
        return a;
    }

    private void showForm(HttpServletRequest req, HttpServletResponse res, Assessment a)
            throws SQLException, ServletException, IOException {
        User u = currentUser(req);
        List<TeachingAssignment> options = u.getRole() == Role.ADMIN ? assignmentDAO.findAll()
                : assignmentDAO.findByTeacher(u.getUserId());
        req.setAttribute("assessment", a);
        req.setAttribute("assignments", options);
        req.setAttribute("types", Assessment.TYPES);
        render(req, res, "results/form");
    }

    private void showSheet(HttpServletRequest req, HttpServletResponse res, Assessment a, List<Result> sheet)
            throws ServletException, IOException {
        req.setAttribute("assessment", a);
        req.setAttribute("sheet", sheet);
        render(req, res, "results/marks");
    }

    /** Student: results grouped by subject, with an overall percentage per subject. */
    private void studentView(HttpServletRequest req, HttpServletResponse res, Student s)
            throws SQLException, ServletException, IOException {
        List<Result> all = dao.findPublishedForStudent(s.getUserId());
        Map<String, List<Result>> bySubject = all.stream()
                .collect(Collectors.groupingBy(Result::getSubjectName, LinkedHashMap::new, Collectors.toList()));
        Map<String, Double> subjectPercent = new LinkedHashMap<>();
        Map<String, String> subjectGrade = new LinkedHashMap<>();
        double totalMarks = 0, totalMax = 0;
        for (Map.Entry<String, List<Result>> e : bySubject.entrySet()) {
            double m = 0, max = 0;
            for (Result r : e.getValue()) {
                if (r.isAbsent() || r.getMarks() == null) continue;
                m += r.getMarks().doubleValue();
                max += r.getMaxMarks().doubleValue();
            }
            if (max > 0) {
                double p = GradeUtil.percent(m, max);
                subjectPercent.put(e.getKey(), p);
                subjectGrade.put(e.getKey(), GradeUtil.gradeFor(p));
            }
            totalMarks += m;
            totalMax += max;
        }
        req.setAttribute("bySubject", bySubject);
        req.setAttribute("subjectPercent", subjectPercent);
        req.setAttribute("subjectGrade", subjectGrade);
        if (totalMax > 0) {
            double p = GradeUtil.percent(totalMarks, totalMax);
            req.setAttribute("overallPercent", p);
            req.setAttribute("overallGrade", GradeUtil.gradeFor(p));
        }
        render(req, res, "results/student");
    }
}
