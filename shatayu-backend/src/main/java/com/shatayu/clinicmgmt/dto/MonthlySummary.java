package com.shatayu.clinicmgmt.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlySummary {

    /** "yyyy-MM", e.g. "2025-01" */
    private String month;

    private long count;

    private double totalAmount;
}
