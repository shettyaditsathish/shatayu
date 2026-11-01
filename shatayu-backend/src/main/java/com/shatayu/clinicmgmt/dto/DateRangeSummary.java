package com.shatayu.clinicmgmt.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DateRangeSummary {

    private long count;

    private double totalAmount;

    private long distinctPatientCount;
}
