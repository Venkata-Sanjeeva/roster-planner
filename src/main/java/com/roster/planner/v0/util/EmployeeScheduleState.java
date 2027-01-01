package com.roster.planner.v0.util;

import com.roster.planner.v0.entity.PreviousRosterAssignment;
import com.roster.planner.v0.entity.RosterAssignment;
import com.roster.planner.v0.entity.Shift;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
public class EmployeeScheduleState {
    private List<RosterAssignment> assignments = new ArrayList<>();
    private PreviousRosterAssignment previousAssignment;
    private int consecutiveWorkingDays;
    private int consecutiveWeekOffDays; // NEW: tracks 1st vs 2nd consecutive week-off
    private int empRemainingWeekOffCtn;
    private int totalAssignedShifts;    // NEW: ensures fair rotation across all team members
    private Shift currentBlockShift; // The shift they started their current work streak on
    private final Map<Long, Integer> shiftTypeCounts = new HashMap<>();

    public void incrementShiftTypeCount(Shift shift) {
        if (shift != null && shift.getId() != null) {
            shiftTypeCounts.merge(shift.getId(), 1, Integer::sum);
        }
    }

    public int getShiftTypeCount(Shift shift) {
        if (shift == null || shift.getId() == null) {
            return 0;
        }
        return shiftTypeCounts.getOrDefault(shift.getId(), 0);
    }

    // Reset currentBlockShift when a WEEK_OFF or LEAVE occurs
    public void resetWorkStreak() {
        this.consecutiveWorkingDays = 0;
        this.currentBlockShift = null;
    }

    public void resetConsecutiveWorkingDays() {
        consecutiveWorkingDays = 0;
    }

    public void incrementConsecutiveWorkingDays() {
        consecutiveWorkingDays++;
        consecutiveWeekOffDays = 0;
    }

    public void incrementConsecutiveWeekOffDays() {
        consecutiveWeekOffDays++;
    }

    public void incrementTotalAssignedShifts() {
        totalAssignedShifts++;
    }

    public void reduceEmpWeekOffCtn(int ctn) {
        empRemainingWeekOffCtn = Math.max(0, empRemainingWeekOffCtn - ctn);
    }
}