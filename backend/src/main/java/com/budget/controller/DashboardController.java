package com.budget.controller;

import com.budget.common.Result;
import com.budget.dto.DashboardOverviewVO;
import com.budget.dto.DashboardTrendVO;
import com.budget.dto.DepartmentRankVO;
import com.budget.dto.ExpenseStructureVO;
import com.budget.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final ReportService reportService;

    @GetMapping("/overview")
    public Result<DashboardOverviewVO> overview(@RequestParam(defaultValue = "2025") Integer year) {
        return Result.ok(reportService.dashboardOverview(year));
    }

    @GetMapping("/trend")
    public Result<List<DashboardTrendVO>> trend(@RequestParam(defaultValue = "2025") Integer year) {
        return Result.ok(reportService.dashboardTrend(year));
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
