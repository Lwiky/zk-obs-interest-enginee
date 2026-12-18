package com.hsbc.obs.interest.engine;

import com.hsbc.obs.interest.domain.DayOption;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

@Component
public class DayCountService {

    public int denominator(DayOption option, LocalDate date) {
        return switch (option) {
            case A, B -> 360;
            case C -> date.isLeapYear() ? 366 : 365;
            case E -> 365;
        };
    }

    public int elapsedDays(DayOption option, LocalDate startInclusive, LocalDate endExclusive) {
        if (!endExclusive.isAfter(startInclusive)) {
            return 0;
        }
        if (option == DayOption.A) {
            return thirtyThreeSixtyDays(startInclusive, endExclusive);
        }
        return Math.toIntExact(ChronoUnit.DAYS.between(startInclusive, endExclusive));
    }

    private int thirtyThreeSixtyDays(LocalDate start, LocalDate end) {
        int startDay = Math.min(start.getDayOfMonth(), 30);
        int endDay = Math.min(end.getDayOfMonth(), 30);
        return (end.getYear() - start.getYear()) * 360
                + (end.getMonthValue() - start.getMonthValue()) * 30
                + (endDay - startDay);
    }
}
