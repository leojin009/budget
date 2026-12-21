package com.budget.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetPlanImportRow {
    @ExcelProperty("预算年度")
    private Integer budgetYear;
    @ExcelProperty("预算月份")
    private Integer budgetMonth;
    @ExcelProperty("部门路径")
    private String departmentPath;
    @ExcelProperty("科目路径")
    private String subjectPath;
    @ExcelProperty("项目名称")
    private String projectName;
    @ExcelProperty("预算类型")
    private String budgetType;
    @ExcelProperty("预算金额")
    private BigDecimal amount;
    @ExcelProperty("备注")
    private String remark;
}
