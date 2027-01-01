package com.roster.planner.v0.entity;

import com.roster.planner.v0.util.IdentifierGenerator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "roster_config")
@Getter
@Setter
@NoArgsConstructor
public class RosterConfiguration {

//    maxConsecutiveWorkingDays;
//    minimumRestHours;
//    shiftConfigurations;
//    previousRosterEmployeeAssignments;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String rosterConfigUID = IdentifierGenerator.generate("RC");

    @Column(nullable = false)
    private Integer maxConsecutiveWorkingDays;

    @Column(nullable = false)
    private Integer maxWeekOffCtnPerEmp;

    @Column(nullable = false)
    private Integer minimumRestHours;

    @OneToMany(mappedBy = "rosterConfiguration", orphanRemoval = true, cascade = CascadeType.ALL)
    private List<ShiftConfiguration> shiftConfigurations = new ArrayList<>();

    // Add Roster Entity if you think you'll ever require a bi-directional one-to-one mapping.
}
