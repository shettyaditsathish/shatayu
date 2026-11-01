package com.shatayu.clinicmgmt.repository;

import com.shatayu.clinicmgmt.entity.ExpenseSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseSettingsRepository extends JpaRepository<ExpenseSettings, Long> {
}
