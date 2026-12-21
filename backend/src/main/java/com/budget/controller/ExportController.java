package com.budget.controller;

import com.budget.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@RestController
@RequestMapping("/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @GetMapping("/budget-summary")
    public void exportBudgetSummary(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String budgetType,
            HttpServletResponse response) throws IOException {
        exportService.exportBudgetSummary(year, month, departmentId, subjectId, budgetType, response);
    }

    @GetMapping("/budget-vs-actual")
    public void exportBudgetVsActual(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId,
            HttpServletResponse response) throws IOException {
        exportService.exportBudgetVsActual(year, month, departmentId, subjectId, response);
    }

    @GetMapping("/budget-vs-actual/pdf")
    public void exportBudgetVsActualPdf(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId,
            HttpServletResponse response) throws IOException {
        exportService.exportBudgetVsActualPdf(year, month, departmentId, subjectId, response);
    }

    @GetMapping("/department-rank")
    public void exportDepartmentRank(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId,
            HttpServletResponse response) throws IOException {
        exportService.exportDepartmentRank(year, month, departmentId, subjectId, response);
    }

    @GetMapping("/expense-structure")
    public void exportExpenseStructure(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId,
            HttpServletResponse response) throws IOException {
        exportService.exportExpenseStructure(year, month, departmentId, subjectId, response);
    }
}
