package com.shatayu.clinicmgmt.controller;

import com.shatayu.clinicmgmt.entity.Expense;
import com.shatayu.clinicmgmt.entity.ExpenseSettings;
import com.shatayu.clinicmgmt.service.ExpenseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class ExpenseController {

    Logger logger = LoggerFactory.getLogger(ExpenseController.class);

    @Autowired
    private ExpenseService expenseService;

    @GetMapping("/expenses")
    public List<Expense> getAllExpenses() {
        logger.info("Fetching all expenses");
        return expenseService.getAllExpenses();
    }

    @PostMapping("/expense")
    public Expense saveExpense(@RequestBody Expense expense) {
        logger.info("Saving expense: {}", expense);
        return expenseService.saveExpense(expense);
    }

    @PostMapping("/expenses/bulk")
    public List<Expense> saveExpenses(@RequestBody List<Expense> expenses) {
        logger.info("Saving {} expenses", expenses.size());
        return expenseService.saveExpenses(expenses);
    }

    @DeleteMapping("/expense/{expenseId}")
    public void deleteExpense(@PathVariable Long expenseId) {
        logger.info("Deleting expense with id: {}", expenseId);
        expenseService.deleteExpense(expenseId);
    }

    @GetMapping("/expense-settings")
    public ExpenseSettings getSettings() {
        logger.info("Fetching expense settings");
        return expenseService.getSettings();
    }

    @PostMapping("/expense-settings")
    public ExpenseSettings saveSettings(@RequestBody ExpenseSettings settings) {
        logger.info("Saving expense settings: {}", settings);
        return expenseService.saveSettings(settings);
    }
}
