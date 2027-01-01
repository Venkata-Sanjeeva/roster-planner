package com.roster.planner.v0.controller;

import com.roster.planner.v0.dto.RosterAssignmentDTO;
import com.roster.planner.v0.request.RosterRequest;
import com.roster.planner.v0.response.GlobalResponse;
import com.roster.planner.v0.service.impl.RosterServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/roster")
@RequiredArgsConstructor
public class RosterController {

    private final RosterServiceImpl rosterService;

    @PostMapping("/lead/create")
    @PreAuthorize("hasRole('TEAM_LEAD')")
    public ResponseEntity<GlobalResponse<String>> createRoster(Principal userDetails, @RequestBody RosterRequest rosterRequest) {
        rosterService.createRoster(userDetails.getName(), rosterRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GlobalResponse.<String>builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Roster Created successfully!")
                        .data("Roster Created successfully!")
                        .build());
    }

    @GetMapping("/lead/readAssignments/{rosterUID}")
    public ResponseEntity<GlobalResponse<List<RosterAssignmentDTO>>> readRosterAssignmentsByRosterUID(@PathVariable String rosterUID) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(GlobalResponse.<List<RosterAssignmentDTO>>builder()
                        .status(HttpStatus.OK.value())
                        .message("Roster assignments retrieved successfully!")
                        .data(rosterService.readAllAssignmentsByRosterUID(rosterUID))
                        .build());
    }

    @DeleteMapping("/lead/deleteRoster/{rosterUID}")
    public ResponseEntity<GlobalResponse<String>> deleteRosterByUID(Principal userDetails, @PathVariable String rosterUID) {
        rosterService.deleteRosterByUID(userDetails.getName(), rosterUID);
        return ResponseEntity.status(HttpStatus.OK)
                .body(GlobalResponse.<String>builder()
                        .status(HttpStatus.OK.value())
                        .message("Roster Deleted successfully!")
                        .data(null)
                        .build());
    }

}