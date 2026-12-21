package com.budget.service;

import com.alibaba.excel.EasyExcel;
import com.budget.dto.*;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private final ReportService reportService;

    public void exportBudgetSummary(Integer year, Integer month, Long departmentId, Long subjectId, String budgetType,
            HttpServletResponse response) throws IOException {
        List<BudgetSummaryVO> tree = reportService.budgetSummary(year, month, departmentId, subjectId, budgetType);
        List<BudgetSummaryVO> list = flattenSummary(tree, 0, null);
        setExcelResponse(response, "预算汇总表");
        EasyExcel.write(response.getOutputStream(), BudgetSummaryVO.class).sheet("预算汇总").doWrite(list);
    }

    public void exportBudgetVsActual(Integer year, Integer month, Long departmentId, Long subjectId,
            HttpServletResponse response) throws IOException {
        List<BudgetVsActualVO> tree = reportService.budgetVsActual(year, month, departmentId, subjectId);
        List<BudgetVsActualVO> list = flattenVs(tree, 0, null);
        setExcelResponse(response, "预算实际对比表");
        EasyExcel.write(response.getOutputStream(), BudgetVsActualVO.class).sheet("预算vs实际").doWrite(list);
    }

    public void exportDepartmentRank(Integer year, Integer month, Long departmentId, Long subjectId,
            HttpServletResponse response) throws IOException {
        List<DepartmentRankVO> tree = reportService.departmentRank(year, month, departmentId, subjectId);
        List<DepartmentRankVO> list = flattenRank(tree, 0);
        setExcelResponse(response, "部门执行排行");
        EasyExcel.write(response.getOutputStream(), DepartmentRankVO.class).sheet("部门排行").doWrite(list);
    }

    public void exportExpenseStructure(Integer year, Integer month, Long departmentId, Long subjectId,
            HttpServletResponse response) throws IOException {
        List<ExpenseStructureVO> tree = reportService.expenseStructure(year, month, departmentId, subjectId);
        List<ExpenseStructureVO> list = flattenExpense(tree, 0);
        setExcelResponse(response, "费用结构分析");
        EasyExcel.write(response.getOutputStream(), ExpenseStructureVO.class).sheet("费用结构").doWrite(list);
    }

    public void exportBudgetVsActualPdf(Integer year, Integer month, Long departmentId, Long subjectId,
            HttpServletResponse response) throws IOException {
        int effectiveYear = year != null ? year : java.time.Year.now().getValue();
        List<BudgetVsActualVO> tree = reportService.budgetVsActual(effectiveYear, month, departmentId, subjectId);
        List<BudgetVsActualVO> list = flattenVs(tree, 0, null);
        response.setContentType("application/pdf");
        String filename = "预算实际对比_" + effectiveYear + "_" + (month != null ? month + "月" : "全年") + ".pdf";
        response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
        com.budget.util.PdfUtil.writeBudgetVsActualPdf(response.getOutputStream(), list, effectiveYear, month);
    }

    /* ---------- flatten helpers (for tree-based reports) ---------- */

    private static List<BudgetSummaryVO> flattenSummary(List<BudgetSummaryVO> nodes, int depth, String parentDeptName) {
        List<BudgetSummaryVO> out = new ArrayList<>();
        if (nodes == null) return out;
        for (BudgetSummaryVO n : nodes) {
            BudgetSummaryVO row = new BudgetSummaryVO();
            boolean isDept = "dept".equals(n.getNodeType());
            String curDeptName = isDept ? n.getName() : parentDeptName;
            row.setLevel(isDept ? "部门汇总" : indent(depth) + (n.getName() != null ? n.getName() : ""));
            row.setDepartmentName(isDept ? n.getName() : "");
            row.setSubDepartmentName(isDept && depth > 0 ? n.getName() : null);
            row.setSubjectName(isDept ? "" : n.getName());
            row.setTotalAmount(n.getTotalAmount());
            out.add(row);
            if (n.getChildren() != null) {
                out.addAll(flattenSummary(n.getChildren(), isDept ? depth : depth + 1, curDeptName));
            }
        }
        return out;
    }

    private static List<BudgetVsActualVO> flattenVs(List<BudgetVsActualVO> nodes, int depth, String parentDeptName) {
        List<BudgetVsActualVO> out = new ArrayList<>();
        if (nodes == null) return out;
        for (BudgetVsActualVO n : nodes) {
            BudgetVsActualVO row = new BudgetVsActualVO();
            boolean isDept = "dept".equals(n.getNodeType());
            String curDeptName = isDept ? n.getName() : parentDeptName;
            row.setLevel(isDept ? "部门汇总" : indent(depth) + (n.getName() != null ? n.getName() : ""));
            row.setDepartmentName(isDept ? n.getName() : "");
            row.setSubDepartmentName(isDept && depth > 0 ? n.getName() : null);
            row.setSubjectName(isDept ? "" : n.getName());
            row.setBudgetAmount(n.getBudgetAmount());
            row.setActualAmount(n.getActualAmount());
            row.setExecutionRate(n.getExecutionRate());
            row.setVarianceAmount(n.getVarianceAmount());
            row.setVarianceRate(n.getVarianceRate());
            out.add(row);
            if (n.getChildren() != null) {
                out.addAll(flattenVs(n.getChildren(), isDept ? depth : depth + 1, curDeptName));
            }
        }
        return out;
    }

    private static List<DepartmentRankVO> flattenRank(List<DepartmentRankVO> nodes, int depth) {
        List<DepartmentRankVO> out = new ArrayList<>();
        for (DepartmentRankVO n : nodes) {
            DepartmentRankVO row = new DepartmentRankVO();
            row.setDepartmentId(n.getDepartmentId());
            row.setDepartmentName(indent(depth) + (n.getDepartmentName() != null ? n.getDepartmentName() : ""));
            row.setTotalBudget(n.getTotalBudget());
            row.setTotalActual(n.getTotalActual());
            row.setExecutionRate(n.getExecutionRate());
            row.setRank(depth == 0 ? n.getRank() : null);
            out.add(row);
            if (n.getChildren() != null) out.addAll(flattenRank(n.getChildren(), depth + 1));
        }
        return out;
    }

    private static List<ExpenseStructureVO> flattenExpense(List<ExpenseStructureVO> nodes, int depth) {
        List<ExpenseStructureVO> out = new ArrayList<>();
        for (ExpenseStructureVO n : nodes) {
            ExpenseStructureVO row = new ExpenseStructureVO();
            row.setSubjectId(n.getSubjectId());
            row.setSubjectName(indent(depth) + (n.getSubjectName() != null ? n.getSubjectName() : ""));
            row.setType(n.getType());
            row.setAmount(n.getAmount());
            row.setPercentage(n.getPercentage());
            out.add(row);
            if (n.getChildren() != null) out.addAll(flattenExpense(n.getChildren(), depth + 1));
        }
        return out;
    }

    private static String indent(int depth) {
        return "  ".repeat(Math.min(depth, 40));
    }

    private void setExcelResponse(HttpServletResponse response, String name) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=" + URLEncoder.encode(name + ".xlsx", StandardCharsets.UTF_8));
    }
}
