package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.entity.Leave;
import com.roster.planner.v0.entity.Team;
import com.roster.planner.v0.entity.User;
import com.roster.planner.v0.enums.RequestStatus;
import com.roster.planner.v0.repository.LeaveRepository;
import com.roster.planner.v0.request.LeaveRequest;
import com.roster.planner.v0.response.LeaveResponse;
import com.roster.planner.v0.service.interfaces.LeaveService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService {

    private final LeaveRepository leaveRepo;
    private final UserServiceImpl userService;

    private static LeaveResponse convertor(Leave leaveObj) {
        User requestedByEmpDetails = leaveObj.getRequestedBy();
        User processedByEmpDetails = leaveObj.getProcessedBy();

        LeaveResponse response = LeaveResponse.builder()
                .leaveUID(leaveObj.getLeaveUID())
                .leaveStatus(leaveObj.getLeaveStatus())
                .startDate(leaveObj.getStartDate())
                .endDate(leaveObj.getEndDate())
                .createdAt(leaveObj.getCreatedAt())
                .requestedBy(new LeaveResponse.EmpDetails(requestedByEmpDetails.getEmpUID(), requestedByEmpDetails.getName()))
                .build();

        if (processedByEmpDetails != null) {
            response.setProcessedBy(new LeaveResponse.EmpDetails(processedByEmpDetails.getEmpUID(), processedByEmpDetails.getName()));
            response.setProcessedAt(leaveObj.getProcessedAt());
        }

        return response;
    }

    @Override
    @Transactional
    public LeaveResponse createLeaveRequest(String authenticatedEmail, LeaveRequest leaveReq) {
        User requestedEmpObj = userService.getUserByEmpUID(leaveReq.getRequestedByEmpUID());
        // Compare email's directly - avoids extra DB call and entity .equals() pitfalls
        if (!requestedEmpObj.getEmail().equalsIgnoreCase(authenticatedEmail)) {
            throw new AccessDeniedException("You can only create leave requests for yourself.");
        }

        Leave leaveObj = new Leave();
        leaveObj.setRequestedBy(requestedEmpObj);
        leaveObj.setLeaveStatus(RequestStatus.PENDING);
        leaveObj.setStartDate(leaveReq.getStartDate());
        leaveObj.setEndDate(leaveReq.getEndDate());

        return convertor(leaveRepo.save(leaveObj));
    }

    @Override
    @Transactional
    public LeaveResponse updateSingleLeaveRequestStatus(String teamLeadEmail, String leaveUID, RequestStatus leaveStatus) {
        Leave leaveObj = leaveRepo.findByLeaveUID(leaveUID)
                .orElseThrow(() -> new EntityNotFoundException("Leave with " + leaveUID + " not found!"));
        User requester = leaveObj.getRequestedBy();
        Team team = requester.getTeam();
        // Single fetch validates team lead ownership AND provides the User object for setProcessedBy
        if (team == null || team.getTeamLead() == null ||
                !team.getTeamLead().getEmail().equalsIgnoreCase(teamLeadEmail)) {
            throw new AccessDeniedException("Only the assigned Team Lead can update this leave request.");
        }
        leaveObj.setProcessedBy(team.getTeamLead());
        leaveObj.setProcessedAt(LocalDateTime.now());
        leaveObj.setLeaveStatus(leaveStatus);
        return convertor(leaveRepo.save(leaveObj));
    }

    @Override
    @Transactional
    public List<LeaveResponse> updateEmpLeaveRequestStatus(
            String teamLeadEmail, String requestedByEmpUID, LocalDate startDate, LocalDate endDate, RequestStatus leavesStatus) {

        User employee = userService.getUserByEmpUID(requestedByEmpUID);
        Team team = employee.getTeam();
        if (team == null || team.getTeamLead() == null ||
                !team.getTeamLead().getEmail().equalsIgnoreCase(teamLeadEmail)) {
            throw new AccessDeniedException("Only the assigned Team Lead can update leaves for this employee.");
        }
        List<Leave> empLeavesListInRange = leaveRepo
                .findByRequestedByAndStartDateGreaterThanEqualAndEndDateLessThanEqual(employee, startDate, endDate);
        empLeavesListInRange.forEach(leaveObj -> {
            leaveObj.setProcessedBy(team.getTeamLead());
            leaveObj.setProcessedAt(LocalDateTime.now());
            leaveObj.setLeaveStatus(leavesStatus);
        });
        return leaveRepo.saveAll(empLeavesListInRange).stream()
                .map(LeaveServiceImpl::convertor)
                .toList();
    }

    @Override
    public List<LeaveResponse> readAllLeavesOfEmp(String empEmail) {

        List<Leave> empLeavesList = leaveRepo.findByRequestedBy_Email(empEmail);

        return empLeavesList.stream().map(LeaveServiceImpl::convertor).toList();
    }

    @Override
    public LeaveResponse readLeaveOfEmp(String empEmail, String leaveUID) {
        Leave leaveObj = leaveRepo.findByLeaveUIDAndRequestedByEmail(leaveUID, empEmail).orElseThrow(() -> new RuntimeException("Leave with " + leaveUID + " not found!"));

        return convertor(leaveObj);
    }

    @Override
    @Transactional
    public void deleteLeave(String empEmail, String leaveUID) {
        // Querying by both leaveUID and email enforces ownership in a single SQL query
        Leave leave = leaveRepo.findByLeaveUIDAndRequestedByEmail(leaveUID, empEmail)
                .orElseThrow(() -> new AccessDeniedException("Leave not found or does not belong to you."));
        if (leave.getLeaveStatus() == RequestStatus.APPROVED) {
            throw new IllegalStateException("Approved leave cannot be deleted.");
        }

        leaveRepo.delete(leave);
    }
}
