package com.roster.planner.v0.entity;

import com.roster.planner.v0.enums.RosterStatus;
import com.roster.planner.v0.util.IdentifierGenerator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "roster")
@Getter
@Setter
@NoArgsConstructor
public class Roster {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String rosterUID = IdentifierGenerator.generate("ROS");

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private RosterStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    private User generatedBy;

    private LocalDateTime generatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    private Team team;

    @OneToMany(mappedBy = "roster", orphanRemoval = true, cascade = CascadeType.ALL)
    private List<RosterAssignment> rosterAssignments = new ArrayList<>();

    @OneToOne(orphanRemoval = true)
    private RosterConfiguration rosterConfiguration;

    @OneToMany(mappedBy = "roster", orphanRemoval = true, cascade = CascadeType.ALL)
    private List<PreviousRosterAssignment> previousRosterAssignments = new ArrayList<>();
}

/*

Roster
   |
   +── RosterConfiguration
   |       |
   |       +── generation rules
   |
   +── PreviousRosterAssignments
   |       |
   |       +── boundary input
   |
   +── RosterAssignments
           |
           +── generated output

Configuration -> What rules should I use?

Previous assignments -> What state am I starting from?

Roster assignments -> What did I generate?

Roster → Team                    Many-to-One
Roster → RosterConfiguration     One-to-One
Roster → PreviousAssignment      One-to-Many
Roster → RosterAssignment        One-to-Many
RosterConfiguration → ShiftConfig One-to-Many
ShiftConfiguration → Shift       Many-to-One
PreviousAssignment → User        Many-to-One
PreviousAssignment → Shift       Many-to-One
PreviousAssignment → Roster      Many-to-One

 */