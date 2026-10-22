package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.dto.PrevRosterAssignmentsDTO;
import com.roster.planner.v0.entity.PreviousRosterAssignment;
import com.roster.planner.v0.entity.Roster;
import com.roster.planner.v0.entity.Shift;
import com.roster.planner.v0.entity.User;
import com.roster.planner.v0.enums.AssignmentType;
import com.roster.planner.v0.repository.PreviousRosterAssignmentRepository;
import com.roster.planner.v0.service.interfaces.PrevRosterAssignmentService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class PrevRosterAssignmentServiceImpl implements PrevRosterAssignmentService {

    private final PreviousRosterAssignmentRepository prevRosterAssignRepo;
    private final UserServiceImpl userService;
    private final ShiftServiceImpl shiftService;

    @Override
    public PreviousRosterAssignment createPrevRosterAssignmentObj(Roster rosterObj, PrevRosterAssignmentsDTO prevRosterAssignDto) {

        String shiftUID = prevRosterAssignDto.getShiftUID();
        AssignmentType assignmentType = prevRosterAssignDto.getAssignmentType();

        User empObj = userService.getUserByEmpUID(prevRosterAssignDto.getEmpUID());
        Shift shiftObj = assignmentType == AssignmentType.SHIFT ? shiftService.fetchOriginalShiftByUID(shiftUID): null;

        PreviousRosterAssignment prevRosterAssignObj = new PreviousRosterAssignment();

        prevRosterAssignObj.setAssignmentDate(rosterObj.getStartDate().minusDays(1)); // This prevents someone accidentally submitting the wrong historical assignment.
        prevRosterAssignObj.setAssignmentType(prevRosterAssignDto.getAssignmentType());

        prevRosterAssignObj.setEmployee(empObj);
        prevRosterAssignObj.setShift(shiftObj);
        prevRosterAssignObj.setRoster(rosterObj);

        return prevRosterAssignRepo.save(prevRosterAssignObj);
    }

    @Override
    @Transactional(readOnly = true)
    public PreviousRosterAssignment readPrevRosterAssignmentObj(
            String praUID
    ) {

        return prevRosterAssignRepo.findByPraUID(praUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Previous roster assignment not found with UID: "
                                        + praUID
                        )
                );
    }

    @Override
    @Transactional
    public void deletePrevRosterAssignmentObj(String praUID) {

        PreviousRosterAssignment previousAssignment =
                prevRosterAssignRepo.findByPraUID(praUID)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Previous roster assignment not found with UID: "
                                                + praUID
                                ));

        prevRosterAssignRepo.delete(previousAssignment);
    }

    public PreviousRosterAssignment getPrevRosterAssignmentOfEmpForRosterByDate(String rosterUID, String empUID, LocalDate date) {
        return prevRosterAssignRepo.findByRosterRosterUIDAndEmployeeEmpUIDAndAssignmentDate(rosterUID, empUID, date).orElseThrow(() -> new RuntimeException("Prev Assignment Date is not found for the Roster of this employee."));
    }
}
