package com.pharmacy.system.dto.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pharmacy.system.entity.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailySalesSummaryDTO {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate reportDate;

    private BigDecimal totalRevenue;
    private BigDecimal totalCost;
    private BigDecimal grossProfit;
    private Double profitMarginPercentage;

    private Long totalInvoicesCount;
    private Map<PaymentMethod, BigDecimal> paymentMethodBreakdown;
}