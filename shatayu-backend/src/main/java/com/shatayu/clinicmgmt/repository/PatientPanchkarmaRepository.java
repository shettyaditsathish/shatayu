package com.shatayu.clinicmgmt.repository;

import com.shatayu.clinicmgmt.entity.PatientPanchkarma;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;

public interface PatientPanchkarmaRepository extends JpaRepository<PatientPanchkarma, Long> {

    List<PatientPanchkarma> findByPatientIdOrderByStartDateDesc(Long patientId);

    Page<PatientPanchkarma> findByPatientIdOrderByStartDateDesc(Long patientId, Pageable pageable);

    Page<PatientPanchkarma> findByStartDateBetweenOrderByStartDateDesc(Date startDate, Date endDate, Pageable pageable);

    long countByStartDateBetween(Date startDate, Date endDate);

    @Query("SELECT COALESCE(SUM(p.amountPaid), 0) FROM PatientPanchkarma p WHERE p.startDate BETWEEN :startDate AND :endDate")
    Double sumAmountPaidByStartDateBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @Query(value = "SELECT DATE_FORMAT(START_DATE, '%Y-%m') AS ym, COUNT(*) AS cnt, COALESCE(SUM(AMOUNT_PAID), 0) AS amt " +
            "FROM patientpanchkarma WHERE START_DATE BETWEEN :startDate AND :endDate " +
            "GROUP BY ym ORDER BY ym", nativeQuery = true)
    List<Object[]> findMonthlyCountsAndAmounts(@Param("startDate") Date startDate, @Param("endDate") Date endDate);
}
