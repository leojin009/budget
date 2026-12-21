package com.budget.controller;

import com.budget.common.Result;
import com.budget.dto.*;
import com.budget.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/budget-summary")
    public Result<List<BudgetSummaryVO>> budgetSummary(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String budgetType) {
        return Result.ok(reportService.budgetSummary(year, month, departmentId, subjectId, budgetType));
    }

    @GetMapping("/budget-vs-actual")
    public Result<List<BudgetVsActualVO>> budgetVsActual(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId) {
        return Result.ok(reportService.budgetVsActual(year, month, departmentId, subjectId));
    }

    @GetMapping("/department-rank")
    public Result<List<DepartmentRankVO>> departmentRank(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId) {
        return Result.ok(reportService.departmentRank(year, month, departmentId, subjectId));
    }

    @GetMapping("/expense-structure")
    public Result<List<ExpenseStructureVO>> expenseStructure(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId) {
        return Result.ok(reportService.expenseStructure(year, month, departmentId, subjectId));
    }
}
