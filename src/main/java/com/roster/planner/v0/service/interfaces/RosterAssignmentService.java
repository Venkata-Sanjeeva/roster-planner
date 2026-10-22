package com.roster.planner.v0.service.interfaces;

import com.roster.planner.v0.entity.RosterAssignment;

import java.util.List;

public interface RosterAssignmentService {

    RosterAssignment createRosterAssignment(RosterAssignment rosterAssignment);

    RosterAssignment readRosterAssignment(String assignmentUID);

    List<RosterAssignment> readRosterAssignmentsByRoster(String rosterUID);

    void deleteRosterAssignment(String assignmentUID);
}