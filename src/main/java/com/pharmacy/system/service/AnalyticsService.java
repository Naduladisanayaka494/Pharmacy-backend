package com.pharmacy.system.service;

import com.pharmacy.system.dto.StockSummaryDTO;
import com.pharmacy.system.dto.report.DailySalesSummaryDTO;
import com.pharmacy.system.dto.report.DashboardOverviewDTO;
import com.pharmacy.system.dto.report.TopSellingDrugDTO;
import com.pharmacy.system.entity.MedicineBatch;
import com.pharmacy.system.entity.PaymentMethod;
import com.pharmacy.system.entity.PrescriptionStatus;
import com.pharmacy.system.entity.SaleStatus;
import com.pharmacy.system.repository.MedicineBatchRepository;
import com.pharmacy.system.repository.PrescriptionRepository;
import com.pharmacy.system.repository.ProductCatalogRepository;
import com.pharmacy.system.repository.SaleItemRepository;
import com.pharmacy.system.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AnalyticsService {

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final MedicineBatchRepository batchRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ProductCatalogRepository productCatalogRepository;

    private static final int DEFAULT_LOW_STOCK_THRESHOLD = 50;
    private static final int DEFAULT_NEAR_EXPIRY_DAYS = 30;

    // 1. Daily sales and profit summary
    public DailySalesSummaryDTO getDailySalesSummary(LocalDate date) {
        LocalDate targetDate = (date != null) ? date : LocalDate.now();
        LocalDateTime startOfDay = targetDate.atStartOfDay();
        LocalDateTime endOfDay = targetDate.atTime(LocalTime.MAX);

        log.info("Generating daily sales summary for date: {}", targetDate);
        return calculateSalesSummary(targetDate, startOfDay, endOfDay);
    }

    // 2. Executive dashboard overview (KPI cards & critical alerts)
    public DashboardOverviewDTO getExecutiveDashboardOverview() {
        log.info("Generating executive dashboard overview");

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);

        // Today's financial metrics
        BigDecimal todayRevenue = saleRepository.calculateTotalRevenueBetween(startOfDay, endOfDay, SaleStatus.COMPLETED);
        BigDecimal todayGrossProfit = saleItemRepository.calculateGrossProfitBetween(startOfDay, endOfDay, SaleStatus.COMPLETED);
        Long todayInvoicesCount = saleRepository.countSalesBetween(startOfDay, endOfDay, SaleStatus.COMPLETED);
        Double todayProfitMargin = calculateMarginPercentage(todayRevenue, todayGrossProfit);

        // Critical operational alerts
        List<StockSummaryDTO> stockSummaries = batchRepository.getStockSummaryOverview(today);
        long lowStockCount = stockSummaries.stream()
                .filter(s -> s.getTotalStock() <= DEFAULT_LOW_STOCK_THRESHOLD)
                .count();

        List<MedicineBatch> nearExpiryBatches = batchRepository.findNearExpiryBatches(
                today,
                today.plusDays(DEFAULT_NEAR_EXPIRY_DAYS)
        );
        long nearExpiryCount = nearExpiryBatches.size();

        long pendingPrescriptionsCount = prescriptionRepository.countByStatus(PrescriptionStatus.PENDING);
        long totalActiveDrugsCount = productCatalogRepository.findByIsActiveTrue().size();

        return DashboardOverviewDTO.builder()
                .todayRevenue(todayRevenue)
                .todayGrossProfit(todayGrossProfit)
                .todayInvoicesCount(todayInvoicesCount)
                .todayProfitMarginPercentage(todayProfitMargin)
                .lowStockDrugsCount(lowStockCount)
                .nearExpiryBatchesCount(nearExpiryCount)
                .pendingPrescriptionsCount(pendingPrescriptionsCount)
                .totalActiveDrugsCount(totalActiveDrugsCount)
                .build();
    }

    // 3. Fast-moving / Top-selling drugs
    public List<TopSellingDrugDTO> getTopSellingDrugs(int limit) {
        int pageLimit = limit <= 0 ? 5 : limit;
        log.info("Fetching top {} fast-moving drugs", pageLimit);
        return saleItemRepository.findTopSellingDrugs(SaleStatus.COMPLETED, PageRequest.of(0, pageLimit));
    }

    // 4. Sales and profit summary for a custom date range
    public DailySalesSummaryDTO getDateRangeReport(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date must not be null");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }

        log.info("Generating date range report from {} to {}", startDate, endDate);
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        return calculateSalesSummary(startDate, startDateTime, endDateTime);
    }

    // Helper: Calculate telemetry metrics for a given time window
    private DailySalesSummaryDTO calculateSalesSummary(LocalDate reportDate, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        BigDecimal totalRevenue = saleRepository.calculateTotalRevenueBetween(startDateTime, endDateTime, SaleStatus.COMPLETED);
        BigDecimal totalCost = saleItemRepository.calculateTotalCostBetween(startDateTime, endDateTime, SaleStatus.COMPLETED);
        BigDecimal grossProfit = saleItemRepository.calculateGrossProfitBetween(startDateTime, endDateTime, SaleStatus.COMPLETED);
        Long totalInvoicesCount = saleRepository.countSalesBetween(startDateTime, endDateTime, SaleStatus.COMPLETED);
        Double profitMarginPercentage = calculateMarginPercentage(totalRevenue, grossProfit);

        Map<PaymentMethod, BigDecimal> breakdown = getPaymentMethodBreakdownMap(startDateTime, endDateTime);

        return DailySalesSummaryDTO.builder()
                .reportDate(reportDate)
                .totalRevenue(totalRevenue)
                .totalCost(totalCost)
                .grossProfit(grossProfit)
                .profitMarginPercentage(profitMarginPercentage)
                .totalInvoicesCount(totalInvoicesCount)
                .paymentMethodBreakdown(breakdown)
                .build();
    }

    // Helper: Map raw DB query results into PaymentMethod breakdown map
    private Map<PaymentMethod, BigDecimal> getPaymentMethodBreakdownMap(LocalDateTime start, LocalDateTime end) {
        Map<PaymentMethod, BigDecimal> breakdown = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod method : PaymentMethod.values()) {
            breakdown.put(method, BigDecimal.ZERO);
        }

        List<Object[]> results = saleRepository.getPaymentMethodBreakdown(start, end, SaleStatus.COMPLETED);
        for (Object[] row : results) {
            PaymentMethod method = (PaymentMethod) row[0];
            BigDecimal amount = (BigDecimal) row[1];
            if (method != null && amount != null) {
                breakdown.put(method, amount);
            }
        }
        return breakdown;
    }

    // Helper: Calculate profit margin percentage safely without division by zero
    private Double calculateMarginPercentage(BigDecimal revenue, BigDecimal profit) {
        if (revenue == null || profit == null || revenue.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        return profit.divide(revenue, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}