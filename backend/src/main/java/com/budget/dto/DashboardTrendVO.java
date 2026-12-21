package com.budget.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardTrendVO {
    private Integer year;
    private Integer month;
    private BigDecimal executionRate;
}
