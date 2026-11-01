package com.shatayu.clinicmgmt.service;

import com.shatayu.clinicmgmt.entity.Expense;
import com.shatayu.clinicmgmt.entity.ExpenseSettings;
import com.shatayu.clinicmgmt.repository.ExpenseRepository;
import com.shatayu.clinicmgmt.repository.ExpenseSettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExpenseService {

    private static final Long SETTINGS_ID = 1L;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseSettingsRepository expenseSettingsRepository;

    public List<Expense> getAllExpenses() {
        return expenseRepository.findAll();
    }

    public Expense saveExpense(Expense expense) {
        Expense saved = expenseRepository.save(expense);
        recalculateFixedCost();
        return saved;
    }

    public List<Expense> saveExpenses(List<Expense> expenses) {
        List<Expense> saved = expenseRepository.saveAll(expenses);
        recalculateFixedCost();
        return saved;
    }

    public void deleteExpense(Long expenseId) {
        expenseRepository.deleteById(expenseId);
        recalculateFixedCost();
    }

    public ExpenseSettings getSettings() {
        return expenseSettingsRepository.findById(SETTINGS_ID)
                .orElse(ExpenseSettings.builder()
                        .id(SETTINGS_ID)
                        .avgPatientsPerDay(0.0)
                        .workingDaysPerMonth(0.0)
                        .fixedCost(0.0)
                        .build());
    }

    public ExpenseSettings saveSettings(ExpenseSettings settings) {
        settings.setId(SETTINGS_ID);
        ExpenseSettings saved = expenseSettingsRepository.save(settings);
        return recalculateFixedCost();
    }

    /**
     * Recomputes the per-patient fixed cost (sum of expenses / (avg patients per day * working
     * days per month)) and persists it, so treatment cost calculations can read a cached value
     * instead of re-aggregating all expenses on every request.
     */
    public ExpenseSettings recalculateFixedCost() {
        ExpenseSettings settings = getSettings();
        double sum = expenseRepository.findAll().stream()
                .mapToDouble(e -> e.getAmount() != null ? e.getAmount() : 0.0)
                .sum();
        double avgPatientsPerDay = settings.getAvgPatientsPerDay() != null ? settings.getAvgPatientsPerDay() : 0.0;
        double workingDaysPerMonth = settings.getWorkingDaysPerMonth() != null ? settings.getWorkingDaysPerMonth() : 0.0;
        double denominator = avgPatientsPerDay * workingDaysPerMonth;
        settings.setFixedCost(denominator > 0 ? sum / denominator : 0.0);
        settings.setId(SETTINGS_ID);
        return expenseSettingsRepository.save(settings);
    }
}
