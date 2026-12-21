package com.budget.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("budget_plan")
public class BudgetPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer budgetYear;
    private Integer budgetMonth;
    private Long departmentId;
    private Long subjectId;
    private Long projectId;
    private String budgetType;  // INCOME, COST, EXPENSE
    private BigDecimal amount;
    private String remark;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private String departmentName;
    @TableField(exist = false)
    private String subjectName;
    @TableField(exist = false)
    private String projectName;
}
