package com.roster.planner.v0.service.interfaces;

import com.roster.planner.v0.dto.PrevRosterAssignmentsDTO;
import com.roster.planner.v0.entity.PreviousRosterAssignment;
import com.roster.planner.v0.entity.Roster;

public interface PrevRosterAssignmentService {

    PreviousRosterAssignment createPrevRosterAssignmentObj(Roster rosterObj, PrevRosterAssignmentsDTO prevRosterAssignDto);
    PreviousRosterAssignment readPrevRosterAssignmentObj(String praUID);
    void deletePrevRosterAssignmentObj(String praUID);
}
