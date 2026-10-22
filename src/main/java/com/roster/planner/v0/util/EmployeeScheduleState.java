package com.roster.planner.v0.util;

import com.roster.planner.v0.entity.PreviousRosterAssignment;
import com.roster.planner.v0.entity.RosterAssignment;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class EmployeeScheduleState {

    private List<RosterAssignment> assignments = new ArrayList<>();

    private PreviousRosterAssignment previousAssignment;

    private int consecutiveWorkingDays;

//    public List<RosterAssignment> getAssignments() {
//        return assignments;
//    }
//
//    public PreviousRosterAssignment getPreviousAssignment() {
//        return previousAssignment;
//    }
//
//    public void setPreviousAssignment(
//            PreviousRosterAssignment previousAssignment) {
//
//        this.previousAssignment = previousAssignment;
//    }
//
//    public int getConsecutiveWorkingDays() {
//        return consecutiveWorkingDays;
//    }

    public void incrementConsecutiveWorkingDays() {
        consecutiveWorkingDays++;
    }

    public void resetConsecutiveWorkingDays() {
        consecutiveWorkingDays = 0;
    }
}