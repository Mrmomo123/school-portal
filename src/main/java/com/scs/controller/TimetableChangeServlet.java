package com.scs.controller;

import com.scs.dao.UserDAO;
import com.scs.model.*;
import com.scs.service.TimetableService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.stream.Collectors;

/**
 * MODULE 3 - One-day timetable changes (teacher substitution, cancelled period, room change).
 *   GET  /timetable/change?slotId=&date=     form (shows any existing change)
 *   POST /timetable/change                   save
 *   POST /timetable/change/delete            withdraw a change
 */
@WebServlet({"/timetable/change", "/timetable/change/delete"})
public class TimetableChangeServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final TimetableService service = new TimetableService();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        Integer slotId = intParam(req, "slotId");
        LocalDate date = TimetableService.parseDate(req.getParameter("date"));
        try {
            TimetableSlot slot = slotId == null ? null : service.findSlot(slotId);
            if (slot == null) { res.sendError(404, "Period not found."); return; }
            if (!service.canChangeSlot(u, slot)) { res.sendError(403, "You cannot change this period."); return; }
            req.setAttribute("slot", slot.onDate(date, service.findChange(slotId, date)));
            req.setAttribute("teachers", userDAO.findAll(Role.TEACHER).stream()
                    .filter(t -> t.isActive() && t.getUserId() != slot.getTeacherId()).collect(Collectors.toList()));
            req.setAttribute("back", safeBack(req.getParameter("back"), slot, date));
            render(req, res, "timetable/change");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        User u = currentUser(req);
        try {
            if (req.getServletPath().endsWith("/delete")) {
                Integer id = intParam(req, "changeId");
                String err = id == null ? "Change not found." : service.deleteChange(u, id);
                flash(req, err == null ? "success" : "error", err == null ? "Change withdrawn; the regular period applies again." : err);
                redirect(req, res, safeBack(req.getParameter("back"), null, null));
                return;
            }
            Integer slotId = intParam(req, "slotId");
            LocalDate date = TimetableService.parseDate(req.getParameter("date"));
            String err = slotId == null ? "Period not found." : service.saveChange(u, slotId, date,
                    req.getParameter("changeType"), intParam(req, "substituteId"),
                    req.getParameter("newRoom"), req.getParameter("note"));
            if (err != null) {
                flash(req, "error", err);
                redirect(req, res, "/timetable/change?slotId=" + slotId + "&date=" + date
                        + "&back=" + java.net.URLEncoder.encode(safeBack(req.getParameter("back"), null, null), "UTF-8"));
                return;
            }
            flash(req, "success", "Timetable change saved. Students of the class have been notified.");
            redirect(req, res, safeBack(req.getParameter("back"), null, null));
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    /** Only allow returning to a timetable page of this application (prevents open redirects). */
    private static String safeBack(String back, TimetableSlot slot, LocalDate date) {
        if (back != null && back.startsWith("/timetable") && !back.contains("//") && !back.contains("\\")) return back;
        if (slot != null) return "/timetable?classId=" + slot.getClassId() + "&week=" + date;
        return "/timetable";
    }
}
