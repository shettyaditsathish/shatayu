package com.shatayu.clinicmgmt.service;

import com.shatayu.clinicmgmt.dto.DateRangeSummary;
import com.shatayu.clinicmgmt.dto.MonthlySummary;
import com.shatayu.clinicmgmt.entity.Treatment;
import com.shatayu.clinicmgmt.repository.TreatmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TreatmentService {

    @Autowired
    private TreatmentRepository treatmentRepository;

    public Page<Treatment> getTreatmentsByPatientId(Long patientId, int offset, int limit) {
        PageRequest pageRequest = PageRequest.of(offset / limit, limit);
        return treatmentRepository.findByPatientIdOrderByTreatmentDateDesc(patientId, pageRequest);
    }

    public Page<Treatment> getTreatmentsByDateRange(Date startDate, Date endDate, int offset, int limit) {
        PageRequest pageRequest = PageRequest.of(offset / limit, limit);
        return treatmentRepository.findByTreatmentDateBetweenOrderByTreatmentDateDesc(startDate, endDate, pageRequest);
    }

    /**
     * Aggregates count/total directly in the database across the full date range, so the
     * result is accurate regardless of how many rows match (unlike summing a paginated page).
     */
    public DateRangeSummary getTreatmentSummary(Date startDate, Date endDate) {
        long count = treatmentRepository.countByTreatmentDateBetween(startDate, endDate);
        Double totalAmount = treatmentRepository.sumAmountPaidByTreatmentDateBetween(startDate, endDate);
        long distinctPatientCount = treatmentRepository.countDistinctPatientsByTreatmentDateBetween(startDate, endDate);
        return DateRangeSummary.builder()
                .count(count)
                .totalAmount(totalAmount != null ? totalAmount : 0.0)
                .distinctPatientCount(distinctPatientCount)
                .build();
    }

    /**
     * One row per calendar month spanned by the range (zero-filled where there's no data),
     * so a chart x-axis stays continuous instead of skipping quiet months.
     */
    public List<MonthlySummary> getTreatmentMonthlySummary(Date startDate, Date endDate) {
        Map<String, Object[]> byMonth = new HashMap<>();
        for (Object[] row : treatmentRepository.findMonthlyCountsAndAmounts(startDate, endDate)) {
            byMonth.put((String) row[0], row);
        }

        List<MonthlySummary> result = new ArrayList<>();
        YearMonth start = YearMonth.from(startDate.toInstant().atZone(ZoneId.systemDefault()));
        YearMonth end = YearMonth.from(endDate.toInstant().atZone(ZoneId.systemDefault()));
        for (YearMonth ym = start; !ym.isAfter(end); ym = ym.plusMonths(1)) {
            String key = ym.toString();
            Object[] row = byMonth.get(key);
            result.add(MonthlySummary.builder()
                    .month(key)
                    .count(row != null ? ((Number) row[1]).longValue() : 0)
                    .totalAmount(row != null ? ((Number) row[2]).doubleValue() : 0.0)
                    .build());
        }
        return result;
    }

    public Treatment saveTreatment(Treatment treatment) {
        if (treatment.getTreatmentDrugs() != null) {
            treatment.getTreatmentDrugs().forEach(td -> td.setTreatment(treatment));
        }
        return treatmentRepository.save(treatment);
    }
}
