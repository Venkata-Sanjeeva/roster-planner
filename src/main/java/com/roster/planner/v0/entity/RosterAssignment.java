package com.roster.planner.v0.entity;

import com.roster.planner.v0.enums.AssignmentType;
import com.roster.planner.v0.util.IdentifierGenerator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "roster_assignments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_roster_employee_date",
                        columnNames = {"roster_id", "employee_id", "assignment_date"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class RosterAssignment {
// Roster;          Many-to-One
// Employee;       Many-to-One
// Shift;           Many-to-One, nullable for non-shift assignments
// AssignmentType; Enum
// assignmentDate; LocalDate

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String assignmentUID = IdentifierGenerator.generate("RA");

    @Column(nullable = false)
    private LocalDate assignmentDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssignmentType assignmentType;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private boolean manuallyModified = false;

    private String generatedByRule;

    private LocalDateTime updatedAt;

    private String remarks;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private User employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "roster_id", nullable = false)
    private Roster roster;

    @Override
    public String toString() {
        return "RosterAssignment{" +
                "id=" + id +
                ", assignmentUID='" + assignmentUID + '\'' +
                ", assignmentDate=" + assignmentDate +
                ", assignmentType=" + assignmentType +
                ", createdAt=" + createdAt +
                ", manuallyModified=" + manuallyModified +
                ", generatedByRule='" + generatedByRule + '\'' +
                ", updatedAt=" + updatedAt +
                ", remarks='" + remarks + '\'' +
                ", employee=" + (employee != null ? employee.getEmpUID() : null) +
                ", shift=" + (shift != null ? shift.getShiftUID() : null) +
                ", roster=" + (roster != null ? roster.getRosterUID() : null) +
                '}';
    }

}


/*

Employee:          EMP001
Date:              Oct 10
Assignment:        Night Shift
manuallyModified:  true
generatedByRule:   "REST_CONSTRAINT"
remarks:           "Changed to Night Shift due to project coverage requirement."

 */