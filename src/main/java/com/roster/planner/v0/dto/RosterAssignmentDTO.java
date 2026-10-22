package com.roster.planner.v0.dto;

import com.roster.planner.v0.enums.AssignmentType;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RosterAssignmentDTO {

    private String rosterUID;

    private String empUID;

    private LocalDate assignmentDate;

    private AssignmentType assignmentType;

    private String shiftUID;

    private String remarks;
}