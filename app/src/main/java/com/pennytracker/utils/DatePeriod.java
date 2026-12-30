package com.pennytracker.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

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

    /** The twelve months of a year, January to December. */
    public static List<DatePeriod> monthsOf(int year) {
        List<DatePeriod> months = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            YearMonth yearMonth = YearMonth.of(year, month);
            months.add(new DatePeriod(yearMonth.atDay(1), yearMonth.atEndOfMonth()));
        }
        return months;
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
