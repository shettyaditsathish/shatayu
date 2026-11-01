package com.shatayu.clinicmgmt.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "expense_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseSettings {

    @Id
    @Column(name = "ID", nullable = false)
    private Long id;

    @Column(name = "AVG_PATIENTS_PER_DAY")
    private Double avgPatientsPerDay;

    @Column(name = "WORKING_DAYS_PER_MONTH")
    private Double workingDaysPerMonth;

    @Column(name = "FIXED_COST")
    private Double fixedCost;
}
