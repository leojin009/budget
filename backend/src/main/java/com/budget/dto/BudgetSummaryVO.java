package com.budget.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class BudgetSummaryVO {
    @ExcelProperty("层级")
    private String level;
    @ExcelIgnore
    private Long departmentId;
    @ExcelProperty("部门")
    private String departmentName;
    @ExcelProperty("二级部门")
    private String subDepartmentName;
    @ExcelIgnore
    private Long subjectId;
    @ExcelProperty("科目")
    private String subjectName;
    @ExcelProperty("二级科目")
    private String subSubjectName;
    @ExcelIgnore
    private String budgetType;
    @ExcelIgnore
    private Integer year;
    @ExcelIgnore
    private Integer month;
    @ExcelProperty("金额")
    private BigDecimal totalAmount;

    /** "dept" = 部门汇总行, "subject" = 科目明细行 */
    @ExcelIgnore
    private String nodeType;
    /** 前端树表第一列展示名 */
    @ExcelIgnore
    private String name;
    /** 前端 row-key，如 "d_3" 或 "d_3_s_9" */
    @ExcelIgnore
    private String nodeId;
    @ExcelIgnore
    private List<BudgetSummaryVO> children;
}
