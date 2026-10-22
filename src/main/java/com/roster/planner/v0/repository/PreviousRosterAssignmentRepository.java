package com.roster.planner.v0.repository;

import com.roster.planner.v0.entity.PreviousRosterAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PreviousRosterAssignmentRepository
        extends JpaRepository<PreviousRosterAssignment, Long> {

    Optional<PreviousRosterAssignment> findByPraUID(String praUID);

    boolean existsByPraUID(String praUID);

    void deleteByPraUID(String praUID);

    List<PreviousRosterAssignment> findByRosterRosterUID(
            String rosterUID
    );

    List<PreviousRosterAssignment> findByRosterRosterUIDAndAssignmentDate(
            String rosterUID,
            LocalDate assignmentDate
    );

    // Find all previous assignments belonging to this roster and employee.
    List<PreviousRosterAssignment> findByRosterRosterUIDAndEmployeeEmpUID(
            String rosterUID,
            String empUID
    );

    Optional<PreviousRosterAssignment>
    findByRosterRosterUIDAndEmployeeEmpUIDAndAssignmentDate(
            String rosterUID,
            String empUID,
            LocalDate assignmentDate
    );
}
