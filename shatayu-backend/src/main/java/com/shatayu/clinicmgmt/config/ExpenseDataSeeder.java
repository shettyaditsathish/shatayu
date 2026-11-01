package com.shatayu.clinicmgmt.config;

import com.shatayu.clinicmgmt.entity.Expense;
import com.shatayu.clinicmgmt.entity.ExpenseSettings;
import com.shatayu.clinicmgmt.repository.ExpenseRepository;
import com.shatayu.clinicmgmt.repository.ExpenseSettingsRepository;
import com.shatayu.clinicmgmt.service.ExpenseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ExpenseDataSeeder implements CommandLineRunner {

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseSettingsRepository expenseSettingsRepository;

    @Autowired
    private ExpenseService expenseService;

    @Override
    public void run(String... args) {
        if (expenseRepository.count() == 0) {
            expenseRepository.saveAll(List.of(
                    Expense.builder().category("Consultation").amount(100000.0).build(),
                    Expense.builder().category("Compounder").amount(17500.0).build(),
                    Expense.builder().category("Travelling").amount(3500.0).build(),
                    Expense.builder().category("Electric Bill").amount(1200.0).build(),
                    Expense.builder().category("Maintainance").amount(3700.0).build(),
                    Expense.builder().category("Cleaning").amount(2500.0).build(),
                    Expense.builder().category("Miscellaneous").amount(1000.0).build(),
                    Expense.builder().category("Stickers/Bags").amount(1000.0).build(),
                    Expense.builder().category("Gitai").amount(17000.0).build(),
                    Expense.builder().category("Losses").amount(2000.0).build()
            ));
        }

        if (expenseSettingsRepository.count() == 0) {
            expenseSettingsRepository.save(ExpenseSettings.builder()
                    .id(1L)
                    .avgPatientsPerDay(12.0)
                    .workingDaysPerMonth(25.0)
                    .build());
        }

        // Cache the per-patient fixed cost on startup so treatment cost calculations
        // can read it without re-aggregating every expense row on each request.
        expenseService.recalculateFixedCost();
    }
}
