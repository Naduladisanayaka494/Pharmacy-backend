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
public class TopSellingDrugDTO {

    private String drugCode;
    private String brandName;
    private String genericName;
    private Long totalUnitsSold;
    private BigDecimal totalRevenueGenerated;

    /**
     * Overloaded constructor for JPQL projection queries
     * when quantity sum evaluates to Number / Long.
     */
    public TopSellingDrugDTO(String drugCode, String brandName, String genericName, Number totalUnitsSold, BigDecimal totalRevenueGenerated) {
        this.drugCode = drugCode;
        this.brandName = brandName;
        this.genericName = genericName;
        this.totalUnitsSold = totalUnitsSold != null ? totalUnitsSold.longValue() : 0L;
        this.totalRevenueGenerated = totalRevenueGenerated != null ? totalRevenueGenerated : BigDecimal.ZERO;
    }
}