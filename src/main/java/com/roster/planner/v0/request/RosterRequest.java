package com.roster.planner.v0.request;

import com.roster.planner.v0.dto.PrevRosterAssignmentsDTO;
import com.roster.planner.v0.dto.RosterConfigDTO;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class RosterRequest {

    private String name;
    private LocalDate startDate;
    private LocalDate endDate;

    private String teamUID;

    private RosterConfigDTO rosterConfiguration;

    private boolean inclTeamLeadInRosterGen;

    private List<PrevRosterAssignmentsDTO> prevAssignDtoList;

}
