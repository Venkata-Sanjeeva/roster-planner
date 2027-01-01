package com.roster.planner.v0.dto;

import com.roster.planner.v0.enums.AssignmentType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;

@Data
@Builder
public class RosterAssignmentDTO {

    private String rosterUID;

    private String assignmentUID;

    private LocalDate assignmentDate;

    private AssignmentType assignmentType;

    private String employeeName;

    private String empUID;

    private String shiftShortName;

    private String remarks;
}