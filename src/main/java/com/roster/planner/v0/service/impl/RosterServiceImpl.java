package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.dto.PrevRosterAssignmentsDTO;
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

    @Override
    @Transactional
    public Roster createRoster(RosterRequest rosterRequest) {

        Team teamObj = teamService.getOriginalTeamDetails(rosterRequest.getTeamUID());

        RosterConfigDTO rosterConfigDTO = rosterRequest.getRosterConfiguration();

        List<PrevRosterAssignmentsDTO> prevRosterAssignmentsDTOList = rosterRequest.getPrevAssignDtoList();

        RosterConfiguration savedRosterConfigObj  = rosterConfigService.createRosterConfigObj(rosterConfigDTO);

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

        if(validateRosterFeasibility(teamObj, rosterRequest)) generator(teamObj, savedRoster);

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
    public void deleteRosterByUID(String rosterUID) {

        Roster roster = rosterRepo.findByRosterUID(rosterUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Roster not found with UID: " + rosterUID
                        )
                );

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

        // 1. Validate the roster date range
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Roster start date and end date are required."
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "Roster end date cannot be before the start date."
            );
        }

        // 2. Get roster configuration
        RosterConfigDTO rosterConfigDTO =
                rosterRequest.getRosterConfiguration();

        if (rosterConfigDTO == null) {
            throw new IllegalArgumentException(
                    "Roster configuration is required."
            );
        }

        List<ShiftConfigDTO> shiftConfigDTOList =
                rosterConfigDTO.getShiftConfigDTOList();

        if (shiftConfigDTOList == null || shiftConfigDTOList.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one shift configuration is required."
            );
        }

        int maxConsecutiveWorkingDays =
                rosterConfigDTO.getMaxConsecutiveWorkingDays();

        if (maxConsecutiveWorkingDays <= 0) {
            throw new IllegalArgumentException(
                    "Maximum consecutive working days must be greater than zero."
            );
        }

        // 3. Calculate the total number of roster days
        long totalRosterDays =
                ChronoUnit.DAYS.between(startDate, endDate) + 1;

        // 4. Calculate minimum employees required per day
        int requiredEmployeesPerDay = 0;

        for (ShiftConfigDTO shiftConfigDTO : shiftConfigDTOList) {

            int requiredEmployeeCount =
                    shiftConfigDTO.getRequiredEmployeeCount();

            if (requiredEmployeeCount <= 0) {
                throw new IllegalArgumentException(
                        "Required employee count must be greater than zero "
                                + "for every configured shift."
                );
            }

            requiredEmployeesPerDay = Math.addExact(
                    requiredEmployeesPerDay,
                    requiredEmployeeCount
            );
        }

        // 5. Count the available team members
        Set<User> teamMembers = teamObj.getTeamMembers();

        int availableEmployeeCount =
                teamMembers == null ? 0 : teamMembers.size();

        if (availableEmployeeCount == 0) {
            throw new IllegalStateException(
                    "Roster cannot be generated because the team has no employees."
            );
        }

        // 6. Check whether daily shift requirements can be met
        if (requiredEmployeesPerDay > availableEmployeeCount) {
            throw new IllegalStateException(
                    "Roster cannot be generated. Minimum employees required per day: "
                            + requiredEmployeesPerDay
                            + ", but the team has only "
                            + availableEmployeeCount
                            + " employees."
            );
        }

        // 7. Calculate total employee assignments required
        long totalRequiredAssignments = Math.multiplyExact(
                totalRosterDays,
                (long) requiredEmployeesPerDay
        );

        /*
         * With a maximum of 5 consecutive working days, for example,
         * an employee can work at most 5 days and must take a day off
         * before working the next day.
         *
         * This matches the consecutive-day rule in your current generator.
         */
        long forcedOffDaysPerEmployee =
                totalRosterDays / (maxConsecutiveWorkingDays + 1L);

        long maxWorkingDaysPerEmployee =
                totalRosterDays - forcedOffDaysPerEmployee;

        // 8. Calculate the team's theoretical assignment capacity
        long totalTeamCapacity = Math.multiplyExact(
                (long) availableEmployeeCount,
                maxWorkingDaysPerEmployee
        );

        // 9. Reject obvious shortages before generating the roster
        if (totalRequiredAssignments > totalTeamCapacity) {
            throw new IllegalStateException(
                    "Roster cannot be generated because the team does not have "
                            + "enough working capacity for the requested period. "
                            + "Roster days: " + totalRosterDays
                            + ", employees available: " + availableEmployeeCount
                            + ", employees required per day: "
                            + requiredEmployeesPerDay
                            + ", total assignments required: "
                            + totalRequiredAssignments
                            + ", estimated maximum team capacity: "
                            + totalTeamCapacity
                            + ". Please increase the team size or revise the "
                            + "shift requirements or roster period."
            );
        }



        System.out.println("Roster feasibility validation passed.");
        System.out.println("Total roster days: " + totalRosterDays);
        System.out.println("Available employees: " + availableEmployeeCount);
        System.out.println("Required employees per day: "
                + requiredEmployeesPerDay);
        System.out.println("Total assignments required: "
                + totalRequiredAssignments);
        System.out.println("Estimated team capacity: " + totalTeamCapacity);

        return true;
    }


    void generator(Team teamObj, Roster savedRoster) {

        System.out.println("Generator Called!!!");

        // Roster Configuration Details
        RosterConfiguration rosterConfigObj = savedRoster.getRosterConfiguration();

        LocalDate rosterStartDate = savedRoster.getStartDate();
        LocalDate rosterEndDate = savedRoster.getEndDate();

        int minRestHours = rosterConfigObj.getMinimumRestHours();
        int maxConsecWorkingDays = rosterConfigObj.getMaxConsecutiveWorkingDays();

        Set<User> teamMembers = teamObj.getTeamMembers();

        // Assign EmployeeScheduleState Objects for each team member in a MAP, to keep track of the shift status of an EMP
        Map<String, EmployeeScheduleState> empScheduleStateMap = new HashMap<>();

        teamMembers.forEach((emp) -> {

            EmployeeScheduleState employeeScheduleState = new EmployeeScheduleState();

            PreviousRosterAssignment prevAssignmentObj =
                    prevRosterAssignService.getPrevRosterAssignmentOfEmpForRosterByDate(
                            savedRoster.getRosterUID(),
                            emp.getEmpUID(),
                            rosterStartDate.minusDays(1)
                    );

            employeeScheduleState.setPreviousAssignment(prevAssignmentObj); // set employee prev assignment which is manually entered by team_lead

            if (employeeScheduleState.getPreviousAssignment().getAssignmentType().equals(AssignmentType.SHIFT)) {
                employeeScheduleState.incrementConsecutiveWorkingDays();
            }

            empScheduleStateMap.put(emp.getEmpUID(), employeeScheduleState);
        });


//        List<Shift> teamAssignedShifts = teamObj.getShiftList();
        List<ShiftConfiguration> teamAssignedShifts = rosterConfigObj.getShiftConfigurations(); // THIS IS NOT GETTING ANY SHIFTS FROM THE GIVEN INPUT

//        System.out.println("Team Assignments: " + teamAssignedShifts);

        // Use Date centric logic
        for(LocalDate currDate = rosterStartDate; !currDate.isAfter(rosterEndDate); currDate = currDate.plusDays(1)) { // need to reassign the modified LocalDate, cause LocalDate object is immutable.
            // FOR EMPLOYEES WHOEVER IN APPROVED PLAENNED_LEAVES, NEED TO ADD ROSTER ASSIGNMENT EXCLUSIVELY.
            for(ShiftConfiguration xShift : teamAssignedShifts) {

                int requiredEmpCtnForCurrShift = xShift.getRequiredEmployeeCount();
                Shift currShift = xShift.getShift();

                // Loop through only the available employees, exclude the employees who is already assigned to the shift or employee who is on Approved_Leave on that day.
                List<User> availableEmployees = getAvailableEmpOnParticularDate(
                        currDate,
                        currShift,
                        teamObj,
                        empScheduleStateMap,
                        rosterConfigObj
                );

                int availableEmpCtn = availableEmployees.size();

                if (availableEmpCtn < requiredEmpCtnForCurrShift) {
                    throw new IllegalStateException(
                            "Insufficient eligible employees for shift "
                                    + currShift.getName()
                                    + " on " + currDate
                                    + ". Required: " + requiredEmpCtnForCurrShift
                                    + ", available: " + availableEmployees.size()
                    );
                }

                // assign min required employees for 1 shift
                // If you have 5 required employees and 3 available employees, the loop runs and attempts to access indexes 0, 1, and 2, then fails when the list runs out.
                for (int i = 0; i < requiredEmpCtnForCurrShift; i++) {
                    User employee = availableEmployees.get(i);

                    RosterAssignment empAssignment = new RosterAssignment();
                    empAssignment.setRoster(savedRoster);
                    empAssignment.setAssignmentDate(currDate);
                    empAssignment.setEmployee(employee);

                    EmployeeScheduleState employeeScheduleState  = empScheduleStateMap.get(employee.getEmpUID());

                    int empConsecutiveWorkDaysCtn = employeeScheduleState.getConsecutiveWorkingDays();

                    if(empConsecutiveWorkDaysCtn < maxConsecWorkingDays) {
                        empAssignment.setShift(currShift);
                        empAssignment.setAssignmentType(AssignmentType.SHIFT);

                        employeeScheduleState.incrementConsecutiveWorkingDays();
                    } else {
                        empAssignment.setShift(null);
                        empAssignment.setAssignmentType(AssignmentType.WEEK_OFF);

                        employeeScheduleState.resetConsecutiveWorkingDays();
                    }

                    List<RosterAssignment> empAssignmentsList = employeeScheduleState.getAssignments();

                    empAssignmentsList.add(empAssignment);

                    employeeScheduleState.setAssignments(empAssignmentsList);

                    System.out.println(empAssignment);
                }

                // if employee is not eligible for a shift due to minRestHours rule, give employee a week_off
            }
        }

        /*

        for(ShiftConfiguration xShift : teamAssignedShifts) {

            Shift currShift = xShift.getShift();

            for (User userObj : teamMembers) {
                EmployeeScheduleState empScheduleStateObj = new EmployeeScheduleState();

                List<Leave> empLeaves = leaveRepo.findApprovedLeavesForEmployeeAndDateRange(userObj.getId(), rosterStartDate, rosterEndDate, RequestStatus.APPROVED);

                PreviousRosterAssignment prevAssignmentObj =
                        prevRosterAssignService.getPrevRosterAssignmentOfEmpForRosterByDate(
                                savedRoster.getRosterUID(),
                                userObj.getEmpUID(),
                                rosterStartDate.minusDays(1)
                        );

                empScheduleStateObj.setPreviousAssignment(prevAssignmentObj);

                LocalDate prevAssignmentDate = prevAssignmentObj.getAssignmentDate();

                for (LocalDate currentAssignmentDate = rosterStartDate; !currentAssignmentDate.isAfter(rosterEndDate); ) {

                    RosterAssignment empAssignment = new RosterAssignment();

                    empAssignment.setRoster(savedRoster);
                    empAssignment.setAssignmentDate(currentAssignmentDate);
                    empAssignment.setEmployee(userObj);

                    long restHours = ShiftTimeUtil.calculateRestHours(
                            prevAssignmentDate,
                            prevAssignmentObj.getShift(),
                            currentAssignmentDate,
                            currShift);

                    int empConsecWorkDays = empScheduleStateObj.getConsecutiveWorkingDays();

                    if(empConsecWorkDays <= maxConsecWorkingDays && restHours > minRestHours) {
                        empAssignment.setShift(currShift);
                        empAssignment.setAssignmentType(AssignmentType.SHIFT);

                        empScheduleStateObj.incrementConsecutiveWorkingDays();
                    } else {
                        empAssignment.setShift(null);
                        empAssignment.setAssignmentType(AssignmentType.WEEK_OFF);

                        empScheduleStateObj.resetConsecutiveWorkingDays();
                    }
                    // if employee is not eligible for a shift due to minRestHours rule, give employee a week_off
//                    if(restHours < minRestHours) {
//
//                        empAssignment.setShift(null);
//                        empAssignment.setAssignmentType(AssignmentType.WEEK_OFF);
//
//                    }

                    System.out.println(empAssignment);


                    prevAssignmentDate = currentAssignmentDate;
                    currentAssignmentDate = currentAssignmentDate.plusDays(1);
                }
            }
        }

       */

    }

    private List<User> getAvailableEmpOnParticularDate(LocalDate currDate, Shift currShift, Team teamObj, Map<String, EmployeeScheduleState> empScheduleStateMap, RosterConfiguration rosterConfigObj) {

        Set<User> teamMembers = teamObj.getTeamMembers();

        List<User> availableEmployees = new ArrayList<>();

        long rosterConfigRestHours = rosterConfigObj.getMinimumRestHours();

        for (User employee : teamMembers) {

             Leave leaveObj = leaveRepo.findLeaveForEmployeeOnDate(employee.getId(), currDate, RequestStatus.APPROVED).orElse(null);

            EmployeeScheduleState empScheduleState = empScheduleStateMap.get(employee.getEmpUID());
            List<RosterAssignment> rosterAssignments = empScheduleState.getAssignments();

            RosterAssignment rosterAssignmentObjForCurrDate = getRosterAssignmentForGivenDate(currDate, rosterAssignments);
            // Need to check this logic for even the empschedulestate is empty, like have to check for prevAssignment from the manually entered prevAssignments
            // Added the prev assignment which is prev date to very first date of the roster at the generator method itself
            RosterAssignment rosterAssignmentObjForPrevDate = getRosterAssignmentForGivenDate(currDate.minusDays(1), rosterAssignments);

//            System.out.println("From getAvailableEmpOnParticularDate() Method rosterAssignmentObjForPrevDate: " + rosterAssignmentObjForPrevDate);

            // what if rosterAssignForPrevDate is null which we got result from list of roster assignments, like we need to take the manually entered prevRosterAssignment.
            Shift prevShift = rosterAssignmentObjForPrevDate == null ?
                    empScheduleState.getPreviousAssignment().getShift():
                    rosterAssignmentObjForPrevDate.getShift();

//            System.out.println("From getAvailableEmpOnParticularDate() Method prevShift: " + prevShift);

            long restHours = ShiftTimeUtil.calculateRestHours(
                    currDate.minusDays(1),
                    prevShift,
                    currDate,
                    currShift);

            if(leaveObj == null && rosterAssignmentObjForCurrDate == null && restHours >= rosterConfigRestHours) {
                availableEmployees.add(employee);
            }

        }

        return availableEmployees;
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