package com.roster.planner.v0.repository;

import com.roster.planner.v0.entity.RosterAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RosterAssignmentRepository
        extends JpaRepository<RosterAssignment, Long> {

    Optional<RosterAssignment> findByAssignmentUID(String assignmentUID);

    boolean existsByAssignmentUID(String assignmentUID);

    void deleteByAssignmentUID(String assignmentUID);

    List<RosterAssignment> findByRosterRosterUID(String rosterUID);
}