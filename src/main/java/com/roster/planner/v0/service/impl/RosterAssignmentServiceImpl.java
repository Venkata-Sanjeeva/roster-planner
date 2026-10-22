package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.entity.RosterAssignment;
import com.roster.planner.v0.repository.RosterAssignmentRepository;
import com.roster.planner.v0.service.interfaces.RosterAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RosterAssignmentServiceImpl implements RosterAssignmentService {

    private final RosterAssignmentRepository rosterAssignmentRepo;

    @Override
    @Transactional
    public RosterAssignment createRosterAssignment(
            RosterAssignment rosterAssignment) {

        return rosterAssignmentRepo.save(rosterAssignment);
    }

    @Override
    @Transactional(readOnly = true)
    public RosterAssignment readRosterAssignment(String assignmentUID) {

        return rosterAssignmentRepo.findByAssignmentUID(assignmentUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Roster assignment not found with UID: "
                                        + assignmentUID
                        ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RosterAssignment> readRosterAssignmentsByRoster(
            String rosterUID) {

        return rosterAssignmentRepo.findByRosterRosterUID(rosterUID);
    }

    @Override
    @Transactional
    public void deleteRosterAssignment(String assignmentUID) {

        RosterAssignment rosterAssignment =
                rosterAssignmentRepo.findByAssignmentUID(assignmentUID)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Roster assignment not found with UID: "
                                                + assignmentUID
                                ));

        rosterAssignmentRepo.delete(rosterAssignment);
    }
}