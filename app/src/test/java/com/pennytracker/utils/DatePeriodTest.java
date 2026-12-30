package com.pennytracker.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

public class DatePeriodTest {

    @Test
    public void weekOf_spansTheYearBoundary() {
        DatePeriod week = DatePeriod.weekOf(LocalDate.of(2026, 12, 29));

        assertEquals(LocalDate.of(2026, 12, 28), week.getStart());
        assertEquals(LocalDate.of(2027, 1, 3), week.getEnd());
        assertFalse(week.contains(LocalDate.of(2026, 12, 27)));
        assertTrue(week.contains(LocalDate.of(2026, 12, 28)));
        assertTrue(week.contains(LocalDate.of(2026, 12, 31)));
        assertTrue(week.contains(LocalDate.of(2027, 1, 1)));
        assertTrue(week.contains(LocalDate.of(2027, 1, 3)));
        assertFalse(week.contains(LocalDate.of(2027, 1, 4)));
    }

    @Test
    public void weekOf_january4Of2027StartsTheNextWeek() {
        DatePeriod week = DatePeriod.weekOf(LocalDate.of(2027, 1, 4));

        assertEquals(LocalDate.of(2027, 1, 4), week.getStart());
        assertEquals(LocalDate.of(2027, 1, 10), week.getEnd());
    }

    @Test
    public void weekOf_doesNotMixTheFirstAndLastWeeksOfTheSameYear() {
        DatePeriod week = DatePeriod.weekOf(LocalDate.of(2026, 12, 29));

        assertFalse(week.contains(LocalDate.of(2026, 1, 1)));
        assertFalse(week.contains(LocalDate.of(2026, 1, 2)));
    }

    @Test
    public void monthsOf_coversTheWholeYearWithoutGaps() {
        List<DatePeriod> months = DatePeriod.monthsOf(2028);

        assertEquals(12, months.size());
        assertEquals(LocalDate.of(2028, 1, 1), months.get(0).getStart());
        assertEquals(LocalDate.of(2028, 2, 29), months.get(1).getEnd());
        assertEquals(LocalDate.of(2028, 12, 31), months.get(11).getEnd());
        for (int i = 1; i < months.size(); i++) {
            assertEquals(months.get(i - 1).getEnd().plusDays(1), months.get(i).getStart());
        }
    }
}
