package com.roster.planner.v0.util;

import com.roster.planner.v0.entity.Shift;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class ShiftTimeUtil {
    private ShiftTimeUtil() {
        // Utility class
    }

    public static LocalDateTime getStartDateTime(
            LocalDate assignmentDate,
            Shift shift) {
        validateShiftTiming(shift);
        return LocalDateTime.of(
                assignmentDate,
                shift.getStartTime()
        );
    }

    public static LocalDateTime getEndDateTime(
            LocalDate assignmentDate,
            Shift shift) {
        validateShiftTiming(shift);
        LocalDate endDate = assignmentDate;
        /*
         * If endTime is before startTime,
         * the shift continues into the next day.
         *
         * Example:
         * 22:00 -> 08:00
         *
         * Start: Oct 1 22:00
         * End:   Oct 2 08:00
         */
        if (shift.getEndTime().isBefore(shift.getStartTime())) {
            endDate = assignmentDate.plusDays(1);
        }
        return LocalDateTime.of(
                endDate,
                shift.getEndTime()
        );
    }

    /*
     LocalTime previousEnd = LocalTime.of(8, 0);   // 8:00 AM
     LocalTime currentStart = LocalTime.of(6, 0);  // 6:00 AM
     */
    public static long calculateRestHours(
            LocalDate previousAssignmentDate,
            Shift previousShift,
            LocalDate currentAssignmentDate,
            Shift currentShift) {
        LocalDateTime previousEnd =
                getEndDateTime(
                        previousAssignmentDate,
                        previousShift
                );
        LocalDateTime currentStart =
                getStartDateTime(
                        currentAssignmentDate,
                        currentShift
                );
        return java.time.Duration.between(
                previousEnd,
                currentStart
        ).toHours();
    }

    private static void validateShiftTiming(Shift shift) {
        if (shift == null) {
            throw new IllegalArgumentException(
                    "Shift cannot be null when calculating shift timings."
            );
        }
        LocalTime startTime = shift.getStartTime();
        LocalTime endTime = shift.getEndTime();
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException(
                    "Shift start time and end time are required "
                            + "for working shifts."
            );
        }
    }
}