package com.roster.planner.v0.service.interfaces;

import com.roster.planner.v0.entity.Roster;
import com.roster.planner.v0.request.RosterRequest;

public interface RosterService {

    Roster createRoster(String authenticatedEmail, RosterRequest rosterRequest);

    Roster readRosterByUID(String rosterUID);

    void deleteRosterByUID(String authenticatedEmail, String rosterUID);
}
