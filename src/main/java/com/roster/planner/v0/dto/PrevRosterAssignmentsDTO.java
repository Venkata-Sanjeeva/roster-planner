package com.roster.planner.v0.dto;

import com.roster.planner.v0.enums.AssignmentType;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PrevRosterAssignmentsDTO {
    private AssignmentType assignmentType;
    private String empUID;
    private String shiftUID;
}
