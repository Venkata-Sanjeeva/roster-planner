package com.roster.planner.v0.entity;

import com.roster.planner.v0.enums.AssignmentType;
import com.roster.planner.v0.util.IdentifierGenerator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "prevRosterAssignmentDetails")
@Getter
@Setter
@NoArgsConstructor
// The employee's last known assignment state before automated roster generation begins.
public class PreviousRosterAssignment {
//    employee; (many-to-one)
//    shift; (many-to-one)
//    assignmentDate;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String praUID = IdentifierGenerator.generate("PRA");

    @Column(nullable = false)
    private LocalDate assignmentDate;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private AssignmentType assignmentType;

    @ManyToOne
    private User employee;

    @ManyToOne
    private Shift shift;

    @ManyToOne
    private Roster roster;

    @Override
    public String toString() {
        return "PreviousRosterAssignment{" +
                "id=" + id +
                ", praUID='" + praUID + '\'' +
                ", assignmentDate=" + assignmentDate +
                ", assignmentType=" + assignmentType +
                ", employee=" + employee +
                ", shift=" + (assignmentType.equals(AssignmentType.WEEK_OFF) ? null : shift.getShortName()) +
                ", roster=" + roster +
                '}';
    }
}

/*
    If your generator only cares about rest between shifts, one previous assignment may be enough.

 */