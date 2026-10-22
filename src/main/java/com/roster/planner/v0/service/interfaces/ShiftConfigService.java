package com.roster.planner.v0.service.interfaces;

import com.roster.planner.v0.dto.ShiftConfigDTO;
import com.roster.planner.v0.entity.RosterConfiguration;
import com.roster.planner.v0.entity.ShiftConfiguration;

public interface ShiftConfigService {

    ShiftConfiguration createShiftConfigObj(RosterConfiguration rosterConfigObj, ShiftConfigDTO shiftConfigDto);
    ShiftConfiguration readShiftConfigObj(String shiftConfigUID);
    void deleteShiftConfigObj(String shiftConfigUID);
}
