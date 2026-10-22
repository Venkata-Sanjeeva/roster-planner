package com.roster.planner.v0.controller;

import com.roster.planner.v0.request.RosterRequest;
import com.roster.planner.v0.response.GlobalResponse;
import com.roster.planner.v0.service.impl.RosterServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roster")
@RequiredArgsConstructor
public class RosterController {

    private final RosterServiceImpl rosterService;

    @PostMapping("/lead/create")
    public ResponseEntity<GlobalResponse<String>> createRoster(@RequestBody RosterRequest rosterRequest) {
        rosterService.createRoster(rosterRequest);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GlobalResponse.<String>builder()
                        .status(HttpStatus.CREATED.value())
                        .message("Roster Created successfully!")
                        .data("Roster Created successfully!")
                        .build());
    }

}
