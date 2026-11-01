package com.shatayu.clinicmgmt.repository;

import com.shatayu.clinicmgmt.entity.Treatment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;

public interface TreatmentRepository extends JpaRepository<Treatment, Long> {

    List<Treatment> findByPatientIdOrderByTreatmentDateDesc(Long patientId);

    Page<Treatment> findByPatientIdOrderByTreatmentDateDesc(Long patientId, Pageable pageable);

    Page<Treatment> findByTreatmentDateBetweenOrderByTreatmentDateDesc(Date startDate, Date endDate, Pageable pageable);

    long countByTreatmentDateBetween(Date startDate, Date endDate);

    @Query("SELECT COALESCE(SUM(t.amountPaid), 0) FROM Treatment t WHERE t.treatmentDate BETWEEN :startDate AND :endDate")
    Double sumAmountPaidByTreatmentDateBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @Query("SELECT COUNT(DISTINCT t.patientId) FROM Treatment t WHERE t.treatmentDate BETWEEN :startDate AND :endDate")
    long countDistinctPatientsByTreatmentDateBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @Query(value = "SELECT DATE_FORMAT(TREATMENT_DATE, '%Y-%m') AS ym, COUNT(*) AS cnt, COALESCE(SUM(AMOUNT_PAID), 0) AS amt " +
            "FROM treatment WHERE TREATMENT_DATE BETWEEN :startDate AND :endDate " +
            "GROUP BY ym ORDER BY ym", nativeQuery = true)
    List<Object[]> findMonthlyCountsAndAmounts(@Param("startDate") Date startDate, @Param("endDate") Date endDate);
}
