package com.scs.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * A week (Monday-Saturday) of timetable slots arranged as a grid:
 * one row per period time, one column per day.
 */
public class TimetableGrid {

    private static final DateTimeFormatter HEAD = DateTimeFormatter.ofPattern("EEE dd MMM");
    private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("dd MMM yyyy");

    public static class Row {
        private final String timeLabel;
        private final List<List<TimetableSlot>> cells;
        Row(String timeLabel, int days) {
            this.timeLabel = timeLabel;
            this.cells = new ArrayList<>();
            for (int i = 0; i < days; i++) cells.add(new ArrayList<>());
        }
        public String getTimeLabel() { return timeLabel; }
        public List<List<TimetableSlot>> getCells() { return cells; }
    }

    private final LocalDate weekStart;               // Monday
    private final List<LocalDate> dates = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final LocalDate today;

    /** @param dayLists six lists of slots (Monday..Saturday) already resolved for their dates */
    public TimetableGrid(LocalDate weekStart, List<List<TimetableSlot>> dayLists, LocalDate today) {
        this.weekStart = weekStart;
        this.today = today;
        for (int i = 0; i < 6; i++) dates.add(weekStart.plusDays(i));

        Map<String, Row> byTime = new TreeMap<>();      // "08:00 - 08:45" sorts correctly as text
        for (int d = 0; d < dayLists.size(); d++) {
            for (TimetableSlot s : dayLists.get(d)) {
                byTime.computeIfAbsent(s.getTimeLabel(), k -> new Row(k, 6)).cells.get(d).add(s);
            }
        }
        rows.addAll(byTime.values());
    }

    public List<Row> getRows() { return rows; }
    public boolean isEmpty() { return rows.isEmpty(); }
    public List<String> getDayHeaders() {
        List<String> h = new ArrayList<>();
        for (LocalDate d : dates) h.add(d.format(HEAD));
        return h;
    }
    /** Index (0-5) of today's column in this week, or -1. */
    public int getTodayIndex() { return dates.indexOf(today); }
    public String getWeekLabel() { return weekStart.format(LONG) + " - " + weekStart.plusDays(5).format(LONG); }
    public String getPrevWeek() { return weekStart.minusWeeks(1).toString(); }
    public String getNextWeek() { return weekStart.plusWeeks(1).toString(); }
    public String getWeekStart() { return weekStart.toString(); }
    public String getTodayIso() { return today.toString(); }
    /** ISO dates of the six columns (used to build links). */
    public List<String> getDateIsos() {
        List<String> l = new ArrayList<>();
        for (LocalDate d : dates) l.add(d.toString());
        return l;
    }
}
