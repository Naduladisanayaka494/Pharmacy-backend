package com.pharmacy.system.dto.report;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardOverviewDTO {

    // Financial KPI Cards (Today's Metrics)
    private BigDecimal todayRevenue;
    private BigDecimal todayGrossProfit;
    private Long todayInvoicesCount;
    private Double todayProfitMarginPercentage;

    // Critical Operational & Regulatory Alert Badges
    private Long lowStockDrugsCount;       // Medicines at or below reorder threshold
    private Long nearExpiryBatchesCount;   // Batches expiring within next 30 days
    private Long pendingPrescriptionsCount; // Prescriptions awaiting pharmacist verification
    private Long totalActiveDrugsCount;    // Total sellable medicines in catalog
}