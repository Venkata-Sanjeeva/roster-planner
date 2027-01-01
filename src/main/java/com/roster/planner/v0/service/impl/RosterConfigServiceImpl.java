package com.roster.planner.v0.service.impl;

import com.roster.planner.v0.dto.RosterConfigDTO;
import com.roster.planner.v0.dto.ShiftConfigDTO;
import com.roster.planner.v0.entity.RosterConfiguration;
import com.roster.planner.v0.entity.ShiftConfiguration;
import com.roster.planner.v0.repository.RosterConfigurationRepository;
import com.roster.planner.v0.service.interfaces.RosterConfigService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RosterConfigServiceImpl implements RosterConfigService {
    private final RosterConfigurationRepository rosterConfigRepo;
    private final ShiftConfigServiceImpl shiftConfigService;

    @Override
    public RosterConfiguration createRosterConfigObj(RosterConfigDTO rosterConfigDto) {
        System.out.println("Called Roster Config method");
        List<ShiftConfigDTO> shiftConfigList = rosterConfigDto.getShiftConfigDTOList();
        RosterConfiguration rosterConfigObj = new RosterConfiguration();
        rosterConfigObj.setMaxConsecutiveWorkingDays(rosterConfigDto.getMaxConsecutiveWorkingDays());
        rosterConfigObj.setMinimumRestHours(rosterConfigDto.getMinimumRestHours());
        rosterConfigObj.setMaxWeekOffCtnPerEmp(rosterConfigDto.getMaxWeekOffCtnPerEmp());

        RosterConfiguration savedRosterConfigObj = rosterConfigRepo.save(rosterConfigObj);
        System.out.println("Shift Config List Size: " + shiftConfigList.size());
        List<ShiftConfiguration> shiftConfigurations = savedRosterConfigObj.getShiftConfigurations();
        shiftConfigList.forEach((shiftConfigObj) -> {
            ShiftConfiguration savedShiftConfig =
                    shiftConfigService.createShiftConfigObj(
                            savedRosterConfigObj,
                            shiftConfigObj
                    );
            shiftConfigurations.add(savedShiftConfig);
        });
        savedRosterConfigObj.setShiftConfigurations(shiftConfigurations);
        System.out.println("Saved Roster Config Obj: " + savedRosterConfigObj);
        return savedRosterConfigObj;
    }

    @Override
    @Transactional(readOnly = true)
    public RosterConfiguration readRosterConfigObj(String rosterConfigUID) {
        return rosterConfigRepo.findByRosterConfigUID(rosterConfigUID)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Roster configuration not found with UID: "
                                        + rosterConfigUID
                        )
                );
    }

    @Override
    @Transactional
    public void deleteRosterConfig(String rosterConfigUID) {
        RosterConfiguration rosterConfig =
                rosterConfigRepo.findByRosterConfigUID(rosterConfigUID)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Roster configuration not found with UID: "
                                                + rosterConfigUID
                                )
                        );
        rosterConfigRepo.delete(rosterConfig);
    }
}
