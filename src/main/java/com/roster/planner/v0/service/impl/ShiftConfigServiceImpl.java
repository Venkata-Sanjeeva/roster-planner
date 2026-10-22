package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.dto.ShiftConfigDTO;
import com.roster.planner.v0.entity.RosterConfiguration;
import com.roster.planner.v0.entity.Shift;
import com.roster.planner.v0.entity.ShiftConfiguration;
import com.roster.planner.v0.repository.ShiftConfigurationRepository;
import com.roster.planner.v0.service.interfaces.ShiftConfigService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ShiftConfigServiceImpl implements ShiftConfigService {

    private final ShiftConfigurationRepository shiftConfigRepo;
    private final ShiftServiceImpl shiftService;

    @Override
    public ShiftConfiguration createShiftConfigObj(RosterConfiguration rosterConfigObj, ShiftConfigDTO shiftConfigDto) {

        System.out.println("Called Shift config Method");

        Shift shiftObj = shiftService.fetchOriginalShiftByUID(shiftConfigDto.getShiftUID());

        ShiftConfiguration shiftConfigObj = new ShiftConfiguration();

        shiftConfigObj.setRequiredEmployeeCount(shiftConfigDto.getRequiredEmployeeCount());

        shiftConfigObj.setShift(shiftObj);

        shiftConfigObj.setRosterConfiguration(rosterConfigObj);

        return shiftConfigRepo.save(shiftConfigObj);
    }

    @Override
    @Transactional(readOnly = true)
    public ShiftConfiguration readShiftConfigObj(String shiftConfigUID) {

        return shiftConfigRepo.findByShiftConfigUID(shiftConfigUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Shift configuration not found with UID: "
                                        + shiftConfigUID
                        )
                );
    }

    @Override
    @Transactional
    public void deleteShiftConfigObj(String shiftConfigUID) {

        ShiftConfiguration shiftConfig =
                shiftConfigRepo.findByShiftConfigUID(shiftConfigUID)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Shift configuration not found with UID: "
                                                + shiftConfigUID
                                ));

        shiftConfigRepo.delete(shiftConfig);
    }
}
