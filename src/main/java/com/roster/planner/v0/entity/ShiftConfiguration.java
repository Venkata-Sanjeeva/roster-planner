package com.roster.planner.v0.entity;

import com.roster.planner.v0.util.IdentifierGenerator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "shiftConfiguration")
@Getter
@Setter
@NoArgsConstructor
public class ShiftConfiguration {

//    Shift_UID;
//    required_emp_in_shift;
//    roster_configuration; (many-to-one)

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String shiftConfigUID = IdentifierGenerator.generate("SC");

    @Column(nullable = false)
    private Integer requiredEmployeeCount;

    @ManyToOne
    private Shift shift;

    @ManyToOne
    private RosterConfiguration rosterConfiguration;
}
