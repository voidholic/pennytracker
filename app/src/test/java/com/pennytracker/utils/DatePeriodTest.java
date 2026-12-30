package com.pennytracker.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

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
}
