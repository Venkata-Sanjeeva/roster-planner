package com.roster.planner.v0.dto;

import lombok.Data;

import java.util.List;

@Data
public class RosterConfigDTO {
    private Integer maxConsecutiveWorkingDays;
    private Integer minimumRestHours;
    private List<ShiftConfigDTO> shiftConfigDTOList;
    private Integer maxWeekOffCtnPerEmp;
}
