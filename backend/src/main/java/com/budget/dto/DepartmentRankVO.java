package com.budget.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class DepartmentRankVO {
    @ExcelIgnore
    private Long departmentId;
    @ExcelProperty("部门")
    private String departmentName;
    @ExcelProperty("预算合计")
    private BigDecimal totalBudget;
    @ExcelProperty("实际合计")
    private BigDecimal totalActual;
    @ExcelProperty("执行率%")
    private BigDecimal executionRate;
    @ExcelProperty("排名")
    private Integer rank;
    @ExcelIgnore
    private List<DepartmentRankVO> children;
}
