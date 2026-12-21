package com.budget.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ExpenseStructureVO {
    @ExcelIgnore
    private Long subjectId;
    @ExcelProperty("科目")
    private String subjectName;
    @ExcelIgnore
    private String type;
    @ExcelProperty("金额")
    private BigDecimal amount;
    @ExcelProperty("占比%")
    private BigDecimal percentage;
    @ExcelIgnore
    private List<ExpenseStructureVO> children;
}
