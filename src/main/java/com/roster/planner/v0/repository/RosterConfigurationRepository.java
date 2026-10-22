package com.roster.planner.v0.repository;

import com.roster.planner.v0.entity.RosterConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RosterConfigurationRepository extends JpaRepository<RosterConfiguration, Long> {
    Optional<RosterConfiguration> findByRosterConfigUID(
            String rosterConfigUID
    );

    boolean existsByRosterConfigUID(String rosterConfigUID);

    void deleteByRosterConfigUID(String rosterConfigUID);
}
