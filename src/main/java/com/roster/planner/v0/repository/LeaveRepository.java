package com.roster.planner.v0.repository;

import com.roster.planner.v0.entity.Leave;
import com.roster.planner.v0.entity.User;
import com.roster.planner.v0.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LeaveRepository extends JpaRepository<Leave, Long> {
    Optional<Leave> findByLeaveUID(String leaveUID);

    List<Leave> findByRequestedBy_Email(String empUID);

    Optional<Leave> findByLeaveUIDAndRequestedByEmail(
            String leaveUID,
            String email
    );

    List<Leave> findByRequestedByAndStartDateGreaterThanEqualAndEndDateLessThanEqual(
            User requestedBy,
            LocalDate startDate,
            LocalDate endDate
    );

    @Query("""
    SELECT l
    FROM Leave l
    WHERE l.requestedBy.id = :employeeId
      AND l.leaveStatus = :status
      AND l.startDate <= :targetDate
      AND l.endDate >= :targetDate
    """)
    Optional<Leave> findLeaveForEmployeeOnDate(
            @Param("employeeId") Long employeeId,
            @Param("targetDate") LocalDate targetDate,
            @Param("status") RequestStatus status
    );

    @Query("""
        SELECT l
        FROM Leave l
        WHERE l.requestedBy.id = :employeeId
          AND l.leaveStatus = :status
          AND l.startDate <= :rosterEndDate
          AND l.endDate >= :rosterStartDate
        """)
    List<Leave> findApprovedLeavesForEmployeeAndDateRange(
            @Param("employeeId") Long employeeId,
            @Param("rosterStartDate") LocalDate rosterStartDate,
            @Param("rosterEndDate") LocalDate rosterEndDate,
            @Param("status") RequestStatus status
    );
}
