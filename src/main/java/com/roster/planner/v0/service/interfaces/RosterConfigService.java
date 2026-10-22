package com.roster.planner.v0.service.interfaces;

import com.roster.planner.v0.dto.RosterConfigDTO;
import com.roster.planner.v0.entity.RosterConfiguration;

public interface RosterConfigService {
    RosterConfiguration createRosterConfigObj(RosterConfigDTO rosterConfigDto);
    RosterConfiguration readRosterConfigObj(String rosterConfigUID);
    void deleteRosterConfig(String rosterConfigUID);
}
