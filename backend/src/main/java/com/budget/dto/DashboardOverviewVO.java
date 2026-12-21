package com.budget.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardOverviewVO {
    private BigDecimal totalBudget;
    private BigDecimal totalActual;
    private BigDecimal executionRate;
}
