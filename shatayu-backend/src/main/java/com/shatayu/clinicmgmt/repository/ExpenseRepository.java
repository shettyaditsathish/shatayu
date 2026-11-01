package com.shatayu.clinicmgmt.repository;

import com.shatayu.clinicmgmt.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
}
