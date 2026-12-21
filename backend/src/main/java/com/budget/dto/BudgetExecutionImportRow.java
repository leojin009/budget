package com.budget.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetExecutionImportRow {
    @ExcelProperty("执行年度")
    private Integer execYear;
    @ExcelProperty("执行月份")
    private Integer execMonth;
    @ExcelProperty("部门路径")
    private String departmentPath;
    @ExcelProperty("科目路径")
    private String subjectPath;
    @ExcelProperty("项目名称")
    private String projectName;
    @ExcelProperty("实际金额")
    private BigDecimal actualAmount;
    @ExcelProperty("备注")
    private String remark;
}
