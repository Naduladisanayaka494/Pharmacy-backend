package com.pharmacy.system.repository;

import com.pharmacy.system.dto.report.TopSellingDrugDTO;
import com.pharmacy.system.entity.SaleItem;
import com.pharmacy.system.entity.SaleStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    // Items by sale ID
    List<SaleItem> findBySale_Id(Long saleId);

    // Items by batch ID (recall audit)
    List<SaleItem> findByMedicineBatch_Id(Long batchId);

    // Total sold quantity for drug
    @Query("""
        SELECT COALESCE(SUM(si.quantity), 0)
        FROM SaleItem si
        WHERE si.productCatalog.drugCode = :drugCode
          AND si.sale.status = 'COMPLETED'
    """)
    Long calculateTotalUnitsSoldForDrug(@Param("drugCode") String drugCode);

    // Total cost of goods sold
    @Query("""
        SELECT COALESCE(SUM(si.quantity * si.unitCost), 0)
        FROM SaleItem si
        WHERE si.sale.createdAt >= :startDate AND si.sale.createdAt <= :endDate
          AND si.sale.status = :status
    """)
    BigDecimal calculateTotalCostBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") SaleStatus status
    );

    // Gross profit = SUM(quantity * (unitPrice - unitCost) - discount)
    @Query("""
        SELECT COALESCE(SUM((si.quantity * (si.unitPrice - si.unitCost)) - si.discount), 0)
        FROM SaleItem si
        WHERE si.sale.createdAt >= :startDate AND si.sale.createdAt <= :endDate
          AND si.sale.status = :status
    """)
    BigDecimal calculateGrossProfitBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") SaleStatus status
    );

    // Top selling drugs overall
    @Query("""
        SELECT new com.pharmacy.system.dto.report.TopSellingDrugDTO(
            si.productCatalog.drugCode,
            si.productCatalog.brandName,
            si.productCatalog.genericName,
            SUM(si.quantity),
            SUM(si.subtotal)
        )
        FROM SaleItem si
        WHERE si.sale.status = :status
        GROUP BY si.productCatalog.drugCode, si.productCatalog.brandName, si.productCatalog.genericName
        ORDER BY SUM(si.quantity) DESC
    """)
    List<TopSellingDrugDTO> findTopSellingDrugs(
            @Param("status") SaleStatus status,
            Pageable pageable
    );

    // Top selling drugs within date range
    @Query("""
        SELECT new com.pharmacy.system.dto.report.TopSellingDrugDTO(
            si.productCatalog.drugCode,
            si.productCatalog.brandName,
            si.productCatalog.genericName,
            SUM(si.quantity),
            SUM(si.subtotal)
        )
        FROM SaleItem si
        WHERE si.sale.createdAt >= :startDate AND si.sale.createdAt <= :endDate
          AND si.sale.status = :status
        GROUP BY si.productCatalog.drugCode, si.productCatalog.brandName, si.productCatalog.genericName
        ORDER BY SUM(si.quantity) DESC
    """)
    List<TopSellingDrugDTO> findTopSellingDrugsBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") SaleStatus status,
            Pageable pageable
    );
}
