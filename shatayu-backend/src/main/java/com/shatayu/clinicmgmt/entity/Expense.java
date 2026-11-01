package com.shatayu.clinicmgmt.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "expense")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EXPENSE_ID", nullable = false)
    private Long expenseId;

    @Column(name = "CATEGORY", nullable = false)
    private String category;

    @Column(name = "AMOUNT")
    private Double amount;
}
