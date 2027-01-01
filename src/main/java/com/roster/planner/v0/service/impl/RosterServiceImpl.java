package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.dto.PrevRosterAssignmentsDTO;
import com.roster.planner.v0.dto.RosterAssignmentDTO;
import com.roster.planner.v0.dto.RosterConfigDTO;
import com.roster.planner.v0.dto.ShiftConfigDTO;
import com.roster.planner.v0.entity.*;
import com.roster.planner.v0.enums.AssignmentType;
import com.roster.planner.v0.enums.RequestStatus;
import com.roster.planner.v0.enums.RosterStatus;
import com.roster.planner.v0.repository.LeaveRepository;
import com.roster.planner.v0.repository.RosterAssignmentRepository;
import com.roster.planner.v0.repository.RosterRepository;
import com.roster.planner.v0.request.RosterRequest;
import com.roster.planner.v0.service.interfaces.RosterService;
import com.roster.planner.v0.util.EmployeeScheduleState;
import com.roster.planner.v0.util.ShiftTimeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RosterServiceImpl implements RosterService {
    private final RosterRepository rosterRepo;
    private final RosterConfigServiceImpl rosterConfigService;
    private final PrevRosterAssignmentServiceImpl prevRosterAssignService;
    private final LeaveRepository leaveRepo;
    private final RosterAssignmentRepository rosterAssignmentRepo;
    private final TeamServiceImpl teamService;

    private static RosterAssignmentDTO converter(RosterAssignment rosterAssignment) {
        Roster roster = rosterAssignment.getRoster();

        User emp = rosterAssignment.getEmployee();

        Shift shift = rosterAssignment.getShift();

        return RosterAssignmentDTO.builder()
                .rosterUID(roster.getRosterUID())
                .assignmentUID(rosterAssignment.getAssignmentUID())
                .assignmentDate(rosterAssignment.getAssignmentDate())
                .assignmentType(rosterAssignment.getAssignmentType())
                .employeeName(emp.getName())
                .empUID(rosterAssignment.getEmployee().getEmpUID())
                .shiftShortName(shift == null ? null : shift.getShortName())
                .remarks(rosterAssignment.getRemarks())
                .build();
    }

    @Override
    @Transactional
    public Roster createRoster(String authenticatedEmail, RosterRequest rosterRequest) {

        Team teamObj = teamService.getOriginalTeamDetails(rosterRequest.getTeamUID());

        User teamLeadObj = teamObj.getTeamLead();

        if (teamLeadObj == null || !teamLeadObj.getEmail().equals(authenticatedEmail)) {
            throw new AccessDeniedException("You can only create a roster for your own team.");
        }
        RosterConfigDTO rosterConfigDTO = rosterRequest.getRosterConfiguration();
        List<PrevRosterAssignmentsDTO> prevRosterAssignmentsDTOList = rosterRequest.getPrevAssignDtoList();
        RosterConfiguration savedRosterConfigObj = rosterConfigService.createRosterConfigObj(rosterConfigDTO);
        Roster roster = new Roster();
        roster.setName(rosterRequest.getName());
        roster.setStartDate(rosterRequest.getStartDate());
        roster.setEndDate(rosterRequest.getEndDate());
        roster.setStatus(RosterStatus.DRAFT);
        roster.setTeam(teamObj);
        roster.setRosterConfiguration(savedRosterConfigObj);
        Roster savedRoster = rosterRepo.save(roster);
//        System.out.println("Saved Roster Config Obj: " + savedRoster);
        prevRosterAssignmentsDTOList.forEach(prevRosterAssigDTO -> prevRosterAssignService.
                createPrevRosterAssignmentObj(savedRoster, prevRosterAssigDTO));
        if (validateRosterFeasibility(teamObj, rosterRequest))
            generator(teamObj, savedRoster, rosterRequest.isInclTeamLeadInRosterGen());
        return savedRoster;
    }

    @Override
    @Transactional
    public Roster readRosterByUID(String rosterUID) {
        return rosterRepo.findByRosterUID(rosterUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Roster not found with UID: " + rosterUID
                        )
                );
    }

    @Override
    @Transactional
    public void deleteRosterByUID(String authenticatedEmail, String rosterUID) {
        Roster roster = rosterRepo.findByRosterUID(rosterUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Roster not found with UID: " + rosterUID
                        )
                );

        User teamLeadObj = roster.getGeneratedBy();

        if (teamLeadObj == null || !teamLeadObj.getEmail().equals(authenticatedEmail)) {
            throw new AccessDeniedException("You can only delete your team roster.");
        }
        rosterRepo.delete(roster);
    }

    /*
    1. Calculate how many SHIFTS are required for total days of the ROSTER. -> This will give you the Minimum Shift assignments required for overall duration of the roster days.
        (Multiply the no.of shifts per day with total no.of days a roster contains.)
        3 Shifts X 5 Days = 15 Shift assignments are required for a roster.
    2. Then estimate how many employees we need,
        Take no.of working days and the weeks off per week. -> This will give you the result for an employee how many days can work within the roster duration
        5 Days per week 11 DAYS & 4 OFFs for 15 days. => Then 1 employee can work for 11 days on the given roster duration.
        Let's say we've 3 employee's in a team, then 3 X 11 = 33. => With help of 3 employees we can generate 33 shifts. But requires shift assignments are 15.
        So, shift validation passed.
    3.
     */
    private boolean validateRosterFeasibility(Team teamObj, RosterRequest rosterRequest) {

        LocalDate startDate = rosterRequest.getStartDate();
        LocalDate endDate = rosterRequest.getEndDate();

        // 1. Validate roaster date range
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Roster start date and end date are required.");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Roster end date cannot be before the start date.");
        }

        // 2. Validate roaster configuration & shift requirements
        RosterConfigDTO rosterConfigDTO = rosterRequest.getRosterConfiguration();
        if (rosterConfigDTO == null) {
            throw new IllegalArgumentException("Roster configuration is required.");
        }

        List<ShiftConfigDTO> shiftConfigDTOList = rosterConfigDTO.getShiftConfigDTOList();
        if (shiftConfigDTOList == null || shiftConfigDTOList.isEmpty()) {
            throw new IllegalArgumentException("At least one shift configuration is required.");
        }

        int maxConsecutiveWorkingDays = rosterConfigDTO.getMaxConsecutiveWorkingDays();
        if (maxConsecutiveWorkingDays <= 0) {
            throw new IllegalArgumentException("Maximum consecutive working days must be greater than zero.");
        }

        int configuredWeekOffsPerEmp = Math.max(0, rosterConfigDTO.getMaxWeekOffCtnPerEmp());

        // 3. Total days & daily/total shift requirements across ALL configured shifts
        long totalRosterDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        int requiredEmployeesPerDay = 0;

        for (ShiftConfigDTO shiftConfigDTO : shiftConfigDTOList) {
            int count = shiftConfigDTO.getRequiredEmployeeCount();
            if (count <= 0) {
                throw new IllegalArgumentException(
                        "Required employee count must be greater than zero for every configured shift.");
            }
            requiredEmployeesPerDay = Math.addExact(requiredEmployeesPerDay, count);
        }

        long totalRequiredAssignments = Math.multiplyExact(totalRosterDays, (long) requiredEmployeesPerDay);

        // 4. Safely copy team members (DO NOT mutate JPA-managed Set)
        Set<User> teamMembers = new HashSet<>(
                teamObj.getTeamMembers() != null ? teamObj.getTeamMembers() : Collections.emptySet()
        );
        if (rosterRequest.isInclTeamLeadInRosterGen() && teamObj.getTeamLead() != null) {
            teamMembers.add(teamObj.getTeamLead());
        }

        int availableEmployeeCount = teamMembers.size();
        if (availableEmployeeCount == 0) {
            throw new IllegalStateException("Roster cannot be generated because the team has no employees.");
        }

        if (requiredEmployeesPerDay > availableEmployeeCount) {
            throw new IllegalStateException(
                    "Insufficient team size. Minimum employees required per day across all shifts: "
                            + requiredEmployeesPerDay + ", available employees: " + availableEmployeeCount
            );
        }

        // 5. Fetch approved leaves per employee using the date-range query (handles multiple/overlapping leaves safely)
        Map<LocalDate, Integer> dailyLeaveCountMap = new HashMap<>();
        long totalTeamNetCapacity = 0L;
        long totalApprovedLeaveDays = 0L;
        for (User emp : teamMembers) {
            long empApprovedLeaveDays = 0;
            // Loop through every day in the roaster date range
            for (LocalDate currentDate = startDate; !currentDate.isAfter(endDate); currentDate = currentDate.plusDays(1)) {
                Optional<Leave> leaveOnDate = leaveRepo.findLeaveForEmployeeOnDate(
                        emp.getId(), currentDate, RequestStatus.APPROVED
                );
                if (leaveOnDate.isPresent()) {
                    empApprovedLeaveDays++;
                    dailyLeaveCountMap.merge(currentDate, 1, Integer::sum);
                }
            }
            totalApprovedLeaveDays += empApprovedLeaveDays;
            // Remaining days employee is physically present (not on leave)
            long presentDays = totalRosterDays - empApprovedLeaveDays;
            // Week-offs required: stricter of streak rule vs. configured week-off quota
            long forcedOffDaysFromStreakRule = presentDays / (maxConsecutiveWorkingDays + 1L);
            long requiredWeekOffs = Math.max(forcedOffDaysFromStreakRule, Math.min(presentDays, configuredWeekOffsPerEmp));
            long empMaxWorkableDays = Math.max(0L, presentDays - requiredWeekOffs);
            totalTeamNetCapacity = Math.addExact(totalTeamNetCapacity, empMaxWorkableDays);
        }

        // 6. Day-by-Day Bottleneck Check (Leaves + Daily Shift Demand)
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            int employeesOnLeaveToday = dailyLeaveCountMap.getOrDefault(date, 0);
            int activeEmployeesToday = availableEmployeeCount - employeesOnLeaveToday;

            if (activeEmployeesToday < requiredEmployeesPerDay) {
                throw new IllegalStateException(
                        "Roster cannot be generated due to approved leaves on " + date + ". "
                                + "Required employees for all shifts: " + requiredEmployeesPerDay
                                + ", total team: " + availableEmployeeCount
                                + ", on approved leave: " + employeesOnLeaveToday
                                + ", available to work: " + activeEmployeesToday + "."
                );
            }
        }

        // 7. Overall Capacity Check (Total Shifts vs. Net Capacity after Leaves & Week-Offs)
        if (totalRequiredAssignments > totalTeamNetCapacity) {
            // Estimate minimum employees needed given average leave/week-off impact
            double avgWorkableDaysPerEmp = (double) totalTeamNetCapacity / availableEmployeeCount;
            int estimatedMinEmployeesNeeded = avgWorkableDaysPerEmp > 0
                    ? (int) Math.ceil(totalRequiredAssignments / avgWorkableDaysPerEmp)
                    : availableEmployeeCount + 1;

            throw new IllegalStateException(
                    "Roster cannot be generated because team working capacity is insufficient after accounting for leaves and week-offs. "
                            + "Total shifts required: " + totalRequiredAssignments
                            + " (" + requiredEmployeesPerDay + "/day × " + totalRosterDays + " days), "
                            + "net team shift capacity: " + totalTeamNetCapacity
                            + " (total approved leave days: " + totalApprovedLeaveDays
                            + ", week-offs per employee: " + configuredWeekOffsPerEmp + "). "
                            + "Available employees: " + availableEmployeeCount
                            + ", estimated minimum employees needed: " + estimatedMinEmployeesNeeded + "."
            );
        }

        System.out.println("Roster feasibility validation passed.");
        System.out.println("Total roster days: " + totalRosterDays);
        System.out.println("Available employees: " + availableEmployeeCount);
        System.out.println("Required employees per day: " + requiredEmployeesPerDay);
        System.out.println("Total shift assignments required: " + totalRequiredAssignments);
        System.out.println("Total approved leave days: " + totalApprovedLeaveDays);
        System.out.println("Net team shift capacity (after leaves & week-offs): " + totalTeamNetCapacity);

        return true;
    }


    public List<RosterAssignmentDTO> readAllAssignmentsByRosterUID(String rosterUID) {
        return rosterAssignmentRepo.findByRosterRosterUID(rosterUID)
                .stream()
                .map(RosterServiceImpl::converter)
                .toList();
    }

    void generator(Team teamObj, Roster savedRoster, boolean inclTeamLeadInRosterGen) {
        System.out.println("Generator Called!!!");
        // Roster Configuration Details
        RosterConfiguration rosterConfigObj = savedRoster.getRosterConfiguration();
        LocalDate rosterStartDate = savedRoster.getStartDate();
        LocalDate rosterEndDate = savedRoster.getEndDate();
        Set<User> teamMembers = new HashSet<>(teamObj.getTeamMembers());

        // Copy into a new HashSet so we don't mutate the JPA-managed teamObj collection in the DB
        if (inclTeamLeadInRosterGen && teamObj.getTeamLead() != null) {
            teamMembers.add(teamObj.getTeamLead());
        }
        // Assign EmployeeScheduleState Objects for each team member in a MAP, to keep track of the shift status of an EMP
        Map<String, EmployeeScheduleState> empScheduleStateMap = new HashMap<>();
        // List<ShiftConfiguration> teamAssignedShifts = rosterConfigObj.getShiftConfigurations();
        // Before the date loop in generator():
        List<ShiftConfiguration> baseShiftConfigs = new ArrayList<>(rosterConfigObj.getShiftConfigurations());
        int dayIndex = 0;

        // Total shifts needed per day (e.g., 1 + 2 + 2 = 5)
        int totalShiftsPerDay = baseShiftConfigs.stream()
                .mapToInt(ShiftConfiguration::getRequiredEmployeeCount)
                .sum();
        List<User> memberList = new ArrayList<>(teamMembers);
        int starterIndex = 0;
        for (User emp : memberList) {
            EmployeeScheduleState state = new EmployeeScheduleState();
            PreviousRosterAssignment prevAssign =
                    prevRosterAssignService.getPrevRosterAssignmentOfEmpForRosterByDate(
                            savedRoster.getRosterUID(),
                            emp.getEmpUID(),
                            rosterStartDate.minusDays(1)
                    );
            state.setPreviousAssignment(prevAssign);
            state.setEmpRemainingWeekOffCtn(rosterConfigObj.getMaxWeekOffCtnPerEmp());
            if (prevAssign != null) {
                if (prevAssign.getAssignmentType() == AssignmentType.SHIFT) {
                    state.incrementConsecutiveWorkingDays();
                    state.setCurrentBlockShift(prevAssign.getShift());
                } else if (prevAssign.getAssignmentType() == AssignmentType.WEEK_OFF) {
                    // Already took WEEK_OFF on Nov 30 -> ready to start a new shift block on Dec 1
                    state.setConsecutiveWeekOffDays(2);
                } else if (prevAssign.getAssignmentType() == AssignmentType.LEAVE) {
                    // Coming off LEAVE -> eligible to start a shift block on Dec 1
                    state.setConsecutiveWeekOffDays(0);
                }
            } else {
                // Only stagger initial streaks when NO previous assignment history exists
                if (starterIndex < totalShiftsPerDay) {
                    int initialOffset = (starterIndex % 3);
                    for (int k = 0; k < initialOffset; k++) {
                        state.incrementConsecutiveWorkingDays();
                    }
                } else {
                    state.setConsecutiveWeekOffDays(2);
                }
                starterIndex++;
            }
            empScheduleStateMap.put(emp.getEmpUID(), state);
        }
        // Use Date centric logic
        for (LocalDate currDate = rosterStartDate; !currDate.isAfter(rosterEndDate); currDate = currDate.plusDays(1)) { // need to reassign the modified LocalDate, cause LocalDate object is immutable.
            LocalDate xDate = currDate;
            // STEP A: Pre-assign APPROVED LEAVES
            for (User emp : teamMembers) {
                EmployeeScheduleState state = empScheduleStateMap.get(emp.getEmpUID());
//                List<Leave> approvedLeaves = leaveRepo.findApprovedLeavesForEmployeeAndDateRange(
//                        emp.getId(), currDate, currDate, RequestStatus.APPROVED
//                );

                Optional<Leave> leaveObj = leaveRepo.findLeaveForEmployeeOnDate(emp.getId(), currDate, RequestStatus.APPROVED);
                if (leaveObj.isPresent()) {
                    saveAssignment(savedRoster, emp, currDate, null, AssignmentType.LEAVE, state);
                    // state.resetConsecutiveWorkingDays();
                    state.resetWorkStreak(); // If EMP was on APPROVED LEAVE, then the consecutive work day rule will rest back to 0.
                    continue;
                }
            }

            // Create a daily copy of shift configurations and rotate ties based on dayIndex
            // Order shifts dynamically by fewest eligible candidates first (Most Constrained Shift First)
            List<ShiftConfiguration> remainingShifts = new ArrayList<>(baseShiftConfigs);
            // Rotate first so ties break fairly across days
            if (!remainingShifts.isEmpty()) {
                Collections.rotate(remainingShifts, dayIndex % remainingShifts.size());
            }

            // STEP B: Assign Shifts using Fair Rotation (Least-Worked Employees First)
            for (; !remainingShifts.isEmpty(); ) {
                // Pick the shift that currently has the fewest eligible employees
                ShiftConfiguration nextShiftConfig = remainingShifts.stream()
                        .min(Comparator
                                .comparingInt((ShiftConfiguration sc) -> getAvailableEmpOnParticularDateByGemini(
                                        xDate, sc.getShift(), teamMembers, empScheduleStateMap, rosterConfigObj).size())
                                .thenComparing(Comparator.comparingInt(ShiftConfiguration::getRequiredEmployeeCount).reversed()))
                        .orElseThrow();
                remainingShifts.remove(nextShiftConfig);
                int requiredEmpCount = nextShiftConfig.getRequiredEmployeeCount();
                Shift currShift = nextShiftConfig.getShift();
                List<User> availableEmployees = getAvailableEmpOnParticularDateByGemini(
                        currDate, currShift, teamMembers, empScheduleStateMap, rosterConfigObj
                );
                if (availableEmployees.size() < requiredEmpCount) {
                    throw new IllegalStateException(
                            "Insufficient eligible employees for shift " + currShift.getName()
                                    + " on " + currDate + ". Required: " + requiredEmpCount
                                    + ", available: " + availableEmployees.size()
                    );
                }
                for (int i = 0; i < requiredEmpCount; i++) {
                    User employee = availableEmployees.get(i);
                    EmployeeScheduleState state = empScheduleStateMap.get(employee.getEmpUID());
                    saveAssignment(savedRoster, employee, currDate, currShift, AssignmentType.SHIFT, state);
                    state.incrementConsecutiveWorkingDays();
                    state.setConsecutiveWeekOffDays(0);
                    state.setCurrentBlockShift(currShift);
                    state.incrementTotalAssignedShifts();
                    state.incrementShiftTypeCount(currShift);
                }
            }

            // STEP C: Assign remaining unassigned employees on currDate as WEEK_OFF (if quota remains)
            for (User emp : teamMembers) {
                EmployeeScheduleState state = empScheduleStateMap.get(emp.getEmpUID());

                RosterAssignment currRosterAssign = getRosterAssignmentForGivenDate(currDate, state.getAssignments());

                if (currRosterAssign == null) {
                    saveAssignment(savedRoster, emp, currDate, null, AssignmentType.WEEK_OFF, state);
                    state.incrementConsecutiveWeekOffDays();
                    state.resetWorkStreak(); // Sets consecutiveWorkingDays = 0 and currentBlockShift = null
                    state.reduceEmpWeekOffCtn(1);
                }
            }
            dayIndex++;
        }
    }

    private void saveAssignment(Roster roster, User emp, LocalDate date, Shift shift, AssignmentType type, EmployeeScheduleState state) {
        RosterAssignment assignment = new RosterAssignment();
        assignment.setRoster(roster);
        assignment.setAssignmentDate(date);
        assignment.setEmployee(emp);
        assignment.setShift(shift);
        assignment.setAssignmentType(type);

        state.getAssignments().add(assignment);

        PreviousRosterAssignment prev = new PreviousRosterAssignment();
        prev.setAssignmentDate(date);
        prev.setAssignmentType(type);
        prev.setEmployee(emp);
        prev.setRoster(roster);
        prev.setShift(shift);
        state.setPreviousAssignment(prev);

        System.out.println(assignment);

        rosterAssignmentRepo.save(assignment);
    }

    private List<User> getAvailableEmpOnParticularDateByGemini(
            LocalDate currDate,
            Shift currShift,
            Set<User> teamMembers,
            Map<String, EmployeeScheduleState> empScheduleStateMap,
            RosterConfiguration rosterConfigObj) {
        List<User> availableEmployees = new ArrayList<>();
        long rosterConfigRestHours = rosterConfigObj.getMinimumRestHours();
        int maxConsecDays = rosterConfigObj.getMaxConsecutiveWorkingDays();
        int totalDailyShiftSlots = rosterConfigObj.getShiftConfigurations().stream()
                .mapToInt(ShiftConfiguration::getRequiredEmployeeCount)
                .sum();
        // Count how many employees are NOT on LEAVE today and have NOT hit maxConsecDays
        long freshAvailableCount = teamMembers.stream()
                .filter(e -> {
                    EmployeeScheduleState st = empScheduleStateMap.get(e.getEmpUID());
                    RosterAssignment todayAssign = getRosterAssignmentForGivenDate(currDate, st.getAssignments());
                    boolean notOnLeave = (todayAssign == null || todayAssign.getAssignmentType() != AssignmentType.LEAVE);
                    return notOnLeave && st.getConsecutiveWorkingDays() < maxConsecDays;
                })
                .count();
        // Only enforce maxConsecDays as a hard block if we have enough non-maxed employees to cover today's shifts
        boolean canStrictlyEnforceMaxDays = freshAvailableCount >= totalDailyShiftSlots;

        for (User employee : teamMembers) {
            EmployeeScheduleState state = empScheduleStateMap.get(employee.getEmpUID());
            List<RosterAssignment> rosterAssignments = state.getAssignments();
            // 1. Skip if already assigned a SHIFT, LEAVE, or WEEK_OFF today
            if (getRosterAssignmentForGivenDate(currDate, rosterAssignments) != null) {
                continue;
            }
            // 2. HARD CONSTRAINT: Enforce maxConsecutiveWorkingDays AND Enforce maxConsecutiveWorkingDays whenever staffing capacity permits
            if (canStrictlyEnforceMaxDays && state.getConsecutiveWorkingDays() >= maxConsecDays) {
                continue; // Must take a WEEK_OFF today
            }
            PreviousRosterAssignment prevAssign = state.getPreviousAssignment();
            AssignmentType prevType = prevAssign.getAssignmentType();
            Shift prevShift = (prevType == AssignmentType.WEEK_OFF || prevType == AssignmentType.LEAVE) ? null : prevAssign.getShift(); // If prev shift is LEAVE or WEEK_OFF, to escape NullPointerException we can assign shift as NULL directly.
            // 3. Check minimum rest hours
            long restHours;
            if (prevType == AssignmentType.WEEK_OFF || prevType == AssignmentType.LEAVE) {
                restHours = rosterConfigRestHours;
            } else {
                restHours = ShiftTimeUtil.calculateRestHours(
                        currDate.minusDays(1), prevShift, currDate, currShift);
            }
            if (restHours >= rosterConfigRestHours) {
                availableEmployees.add(employee);
            }
        }
        // 4. MULTI-TIER SORTING FOR SHIFT CONSISTENCY & 2-DAY WEEKENDS
        // Precompute how many shifts from rosterConfigObj each employee is eligible for today
        Map<String, Long> empFlexibilityMap = new HashMap<>();
        for (User emp : availableEmployees) {
            EmployeeScheduleState st = empScheduleStateMap.get(emp.getEmpUID());
            long eligibleCount = rosterConfigObj.getShiftConfigurations().stream()
                    .filter(sc -> isRestCompliant(currDate, st, sc.getShift(), rosterConfigRestHours))
                    .count();
            empFlexibilityMap.put(emp.getEmpUID(), eligibleCount);
        }
        availableEmployees.sort((emp1, emp2) -> {
            EmployeeScheduleState s1 = empScheduleStateMap.get(emp1.getEmpUID());
            EmployeeScheduleState s2 = empScheduleStateMap.get(emp2.getEmpUID());
            int p1 = getCandidatePriority(s1, currShift, maxConsecDays);
            int p2 = getCandidatePriority(s2, currShift, maxConsecDays);
            if (p1 != p2) {
                return Integer.compare(p1, p2);
            }
            // Protect flexible ("universal") workers: assign workers with FEWER shift options today first
            int flexCompare = Long.compare(
                    empFlexibilityMap.getOrDefault(emp1.getEmpUID(), 99L),
                    empFlexibilityMap.getOrDefault(emp2.getEmpUID(), 99L)
            );
            if (flexCompare != 0) {
                return flexCompare;
            }
            // Tie-breakers for starting a block from OFF/LEAVE
            if (p1 == 1 || p1 == 3) {
                int remOffCompare = Integer.compare(s1.getEmpRemainingWeekOffCtn(), s2.getEmpRemainingWeekOffCtn());
                if (remOffCompare != 0) return remOffCompare;
                int offCompare = Integer.compare(s2.getConsecutiveWeekOffDays(), s1.getConsecutiveWeekOffDays());
                if (offCompare != 0) return offCompare;
            }
            // Tie-breaker for continuing an active shift block
            if (p1 == 2) {
                int streakCompare = Integer.compare(s1.getConsecutiveWorkingDays(), s2.getConsecutiveWorkingDays());
                if (streakCompare != 0) return streakCompare;
            }
            // Balance specific shift types (MS / AS / NS)
            int shiftTypeCompare = Integer.compare(
                    s1.getShiftTypeCount(currShift),
                    s2.getShiftTypeCount(currShift)
            );
            if (shiftTypeCompare != 0) {
                return shiftTypeCompare;
            }
            return Integer.compare(s1.getTotalAssignedShifts(), s2.getTotalAssignedShifts());
        });

        return availableEmployees;
    }

    private int getCandidatePriority(EmployeeScheduleState state, Shift targetShift, int maxConsecDays) {
        int consecWork = state.getConsecutiveWorkingDays();
        int consecOff = state.getConsecutiveWeekOffDays();
        int remWeekOffs = state.getEmpRemainingWeekOffCtn();
        Shift activeShift = state.getCurrentBlockShift();
        boolean isComingOffLeave = state.getPreviousAssignment() != null
                && state.getPreviousAssignment().getAssignmentType() == AssignmentType.LEAVE;
        // Priority 5: Emergency fallback when leaves reduce team below daily shift count
        if (consecWork >= maxConsecDays) {
            return 5;
        }
        // Priority 1 (Ready Block Start from OFF/LEAVE):
        // Employee has 0 consecutive working days and is ready to start a new block
        // (exhausted week-off quota, 2+ consecutive offs, returning from LEAVE, or fresh start).
        if (consecWork == 0 && (remWeekOffs <= 0 || consecOff >= 2 || isComingOffLeave || consecOff == 0)) {
            return 1;
        }
        // Priority 2 (Normal Shift Continuity):
        // Employee is mid-streak (< maxConsecDays) on the EXACT SAME shift
        if (consecWork > 0 && activeShift != null && activeShift.equals(targetShift)) {
            return 2;
        }
        // Priority 3 (1-Day Off Protection):
        // Employee had only 1 WEEK_OFF (hold back so they get a 2nd consecutive OFF if staffing allows)
        if (consecWork == 0 && consecOff == 1) {
            return 3;
        }
        // Priority 4 (Last Resort):
        // Employee is mid-streak on a DIFFERENT shift
        return 4;
    }

    private boolean isRestCompliant(LocalDate currDate, EmployeeScheduleState state, Shift targetShift, long minRestHours) {
        PreviousRosterAssignment prevAssign = state.getPreviousAssignment();
        if (prevAssign == null) return true;
        AssignmentType prevType = prevAssign.getAssignmentType();
        if (prevType == AssignmentType.WEEK_OFF || prevType == AssignmentType.LEAVE) {
            return true;
        }
        return ShiftTimeUtil.calculateRestHours(currDate.minusDays(1), prevAssign.getShift(), currDate, targetShift) >= minRestHours;
    }

    private RosterAssignment getRosterAssignmentForGivenDate(LocalDate currDate, List<RosterAssignment> rosterAssignmentList) {
        return rosterAssignmentList.stream()
                .filter(assignment -> assignment.getAssignmentDate().equals(currDate))
                .findFirst()
                .orElse(null); // Returns null if no matching assignment is found for the date
    }

    boolean validateAssignmentDateAndEmpApprovedLeaveDate(
            LocalDate assignmentDate,
            Leave empApprovedLeave) {
        if (assignmentDate == null || empApprovedLeave == null) {
            return false;
        }
        LocalDate empLeaveStartDate = empApprovedLeave.getStartDate();
        LocalDate empLeaveEndDate = empApprovedLeave.getEndDate();
        if (empLeaveStartDate == null || empLeaveEndDate == null) {
            return false;
        }
        return !assignmentDate.isBefore(empLeaveStartDate)
                && !assignmentDate.isAfter(empLeaveEndDate);
    }
}