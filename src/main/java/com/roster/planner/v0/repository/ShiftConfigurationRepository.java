package com.roster.planner.v0.repository;

import com.roster.planner.v0.entity.ShiftConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShiftConfigurationRepository extends JpaRepository<ShiftConfiguration, Long> {
    Optional<ShiftConfiguration> findByShiftConfigUID(
            String shiftConfigUID
    );

    boolean existsByShiftConfigUID(String shiftConfigUID);

    void deleteByShiftConfigUID(String shiftConfigUID);

    List<ShiftConfiguration> findByRosterConfigurationRosterConfigUID(
            String rosterConfigUID
    );

    Optional<ShiftConfiguration> findByRosterConfigurationRosterConfigUIDAndShiftShiftUID(
            String rosterConfigUID,
            String shiftUID
    );
}
