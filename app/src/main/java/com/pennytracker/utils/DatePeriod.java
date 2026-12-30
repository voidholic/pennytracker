package com.pennytracker.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/** A range of calendar days, both ends included. */
public final class DatePeriod {

    private final LocalDate start;
    private final LocalDate end;

    private DatePeriod(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    /** Monday-to-Sunday week that contains the date, even when it spans two years. */
    public static DatePeriod weekOf(LocalDate date) {
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new DatePeriod(monday, monday.plusDays(6));
    }

    public LocalDate getStart() {
        return start;
    }

    public LocalDate getEnd() {
        return end;
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(start) && !date.isAfter(end);
    }
}
