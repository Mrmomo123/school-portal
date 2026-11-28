package com.scs.controller;

import com.scs.dao.DoubtDAO;
import com.scs.dao.GrievanceDAO;
import com.scs.dao.NoteDAO;
import com.scs.dao.ParentNotificationDAO;
import com.scs.dao.RemarkDAO;
import com.scs.dao.ResultDAO;
import com.scs.dao.NoticeDAO;
import com.scs.dao.UserDAO;
import com.scs.model.Student;
import com.scs.model.User;
import com.scs.service.NoticeService;
import com.scs.service.TimetableService;
import com.scs.util.AppClock;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * MODULE 1 outputs: Student Dashboard, Teacher Dashboard, Administrator Dashboard.
 * Access to each URL is restricted to its role by AuthFilter.
 */
@WebServlet({"/student/dashboard", "/teacher/dashboard", "/admin/dashboard"})
public class DashboardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO = new UserDAO();
    private final NoteDAO noteDAO = new NoteDAO();
    private final ResultDAO resultDAO = new ResultDAO();
    private final RemarkDAO remarkDAO = new RemarkDAO();
    private final ParentNotificationDAO outboxDAO = new ParentNotificationDAO();
    private final DoubtDAO doubtDAO = new DoubtDAO();
    private final GrievanceDAO grievanceDAO = new GrievanceDAO();
    private final NoticeDAO noticeDAO = new NoticeDAO();
    private final NoticeService noticeService = new NoticeService();
    private final TimetableService timetableService = new TimetableService();

    /** "Thought of the day" shown on dashboards - changes every day. */
    private static final String[][] QUOTES = {
        {"The beautiful thing about learning is that no one can take it away from you.", "B. B. King"},
        {"Dream, dream, dream. Dreams transform into thoughts and thoughts result in action.", "A. P. J. Abdul Kalam"},
        {"Arise, awake, and stop not till the goal is reached.", "Swami Vivekananda"},
        {"Live as if you were to die tomorrow. Learn as if you were to live forever.", "Mahatma Gandhi"},
        {"It always seems impossible until it is done.", "Nelson Mandela"},
        {"Success is the sum of small efforts, repeated day in and day out.", "Robert Collier"},
        {"There are no shortcuts to any place worth going.", "Beverly Sills"},
        {"You don't have to be great to start, but you have to start to be great.", "Zig Ziglar"},
        {"Asking a question is the first step to learning something new.", "Teacher's tip"},
        {"Mistakes are proof that you are trying.", "Teacher's tip"},
        {"The expert in anything was once a beginner.", "Helen Hayes"},
        {"Education is the most powerful weapon which you can use to change the world.", "Nelson Mandela"},
        {"If you want to shine like a sun, first burn like a sun.", "A. P. J. Abdul Kalam"},
        {"Small steps every day add up to big results.", "Teacher's tip"},
    };

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String path = req.getServletPath();
        User u = currentUser(req);
        try {
            req.setAttribute("latestNotices", noticeService.listFor(u, null, 5));
            req.setAttribute("todayLabel", AppClock.today().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
            int hour = java.time.LocalTime.now(AppClock.ZONE).getHour();
            req.setAttribute("greeting", hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening");
            req.setAttribute("greetIcon", hour < 12 ? "sunrise" : hour < 17 ? "sun" : "moon");
            String[] q = QUOTES[AppClock.today().getDayOfYear() % QUOTES.length];
            req.setAttribute("quote", q[0]);
            req.setAttribute("quoteBy", q[1]);
            if (path.startsWith("/admin")) {
                int[] counts = userDAO.countByRole();
                req.setAttribute("studentCount", counts[0]);
                req.setAttribute("teacherCount", counts[1]);
                req.setAttribute("adminCount", counts[2]);
                req.setAttribute("noticeCount", noticeDAO.countActive());
                req.setAttribute("openDoubts", doubtDAO.countOpen());
                req.setAttribute("openGrievances", grievanceDAO.countOpen());
                req.setAttribute("failedSms", outboxDAO.countByStatus("FAILED"));
                req.setAttribute("upcomingChanges", timetableService.upcomingChanges(null, 7));
                render(req, res, "admin/dashboard");
            } else if (path.startsWith("/teacher")) {
                req.setAttribute("todaySlots", timetableService.teacherDay(u.getUserId(), AppClock.today()));
                req.setAttribute("pendingCount", noteDAO.countPendingForTeacher(u.getUserId()));
                req.setAttribute("unansweredDoubts", doubtDAO.countUnansweredForTeacher(u.getUserId()));
                req.setAttribute("draftResults", resultDAO.countDrafts(u.getUserId()));
                render(req, res, "teacher/dashboard");
            } else {
                req.setAttribute("todaySlots", timetableService.classDay(((Student) u).getClassId(), AppClock.today()));
                req.setAttribute("newRemarks", remarkDAO.countUnseen(u.getUserId()));
                render(req, res, "student/dashboard");
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }
}
