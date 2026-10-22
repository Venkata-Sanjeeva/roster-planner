package com.roster.planner.v0.repository;

import com.roster.planner.v0.entity.Roster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RosterRepository extends JpaRepository<Roster, Long> {
    Optional<Roster> findByRosterUID(String rosterUID);

    boolean existsByRosterUID(String rosterUID);

    void deleteByRosterUID(String rosterUID);

    List<Roster> findByTeamTeamUID(String teamUID);

    Optional<Roster> findByRosterUIDAndTeamTeamUID(
            String rosterUID,
            String teamUID
    );
}
