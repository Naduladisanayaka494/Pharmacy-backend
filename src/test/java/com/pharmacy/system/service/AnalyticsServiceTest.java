package com.pharmacy.system.service;

import com.pharmacy.system.dto.StockSummaryDTO;
import com.pharmacy.system.dto.report.DailySalesSummaryDTO;
import com.pharmacy.system.dto.report.DashboardOverviewDTO;
import com.pharmacy.system.dto.report.TopSellingDrugDTO;
import com.pharmacy.system.entity.MedicineBatch;
import com.pharmacy.system.entity.PaymentMethod;
import com.pharmacy.system.entity.PrescriptionStatus;
import com.pharmacy.system.entity.ProductCatalog;
import com.pharmacy.system.entity.SaleStatus;
import com.pharmacy.system.repository.MedicineBatchRepository;
import com.pharmacy.system.repository.PrescriptionRepository;
import com.pharmacy.system.repository.ProductCatalogRepository;
import com.pharmacy.system.repository.SaleItemRepository;
import com.pharmacy.system.repository.SaleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private SaleItemRepository saleItemRepository;

    @Mock
    private MedicineBatchRepository batchRepository;

    @Mock
    private PrescriptionRepository prescriptionRepository;

    @Mock
    private ProductCatalogRepository productCatalogRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    @DisplayName("Should accurately calculate daily revenue, cost, gross profit, margin %, and payment breakdown")
    void getDailySalesSummary_CalculatesProfitAndMarginAccurately() {
        LocalDate targetDate = LocalDate.of(2026, 12, 1);

        when(saleRepository.calculateTotalRevenueBetween(any(LocalDateTime.class), any(LocalDateTime.class), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("10000.00"));
        when(saleItemRepository.calculateTotalCostBetween(any(LocalDateTime.class), any(LocalDateTime.class), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("7000.00"));
        when(saleItemRepository.calculateGrossProfitBetween(any(LocalDateTime.class), any(LocalDateTime.class), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("2850.00"));
        when(saleRepository.countSalesBetween(any(LocalDateTime.class), any(LocalDateTime.class), eq(SaleStatus.COMPLETED)))
                .thenReturn(15L);
        when(saleRepository.getPaymentMethodBreakdown(any(LocalDateTime.class), any(LocalDateTime.class), eq(SaleStatus.COMPLETED)))
                .thenReturn(List.of(
                        new Object[]{PaymentMethod.CASH, new BigDecimal("6500.00")},
                        new Object[]{PaymentMethod.CARD, new BigDecimal("3500.00")}
                ));

        DailySalesSummaryDTO summary = analyticsService.getDailySalesSummary(targetDate);

        assertThat(summary.getReportDate()).isEqualTo(targetDate);
        assertThat(summary.getTotalRevenue()).isEqualByComparingTo("10000.00");
        assertThat(summary.getTotalCost()).isEqualByComparingTo("7000.00");
        assertThat(summary.getGrossProfit()).isEqualByComparingTo("2850.00");
        assertThat(summary.getProfitMarginPercentage()).isEqualTo(28.5);
        assertThat(summary.getTotalInvoicesCount()).isEqualTo(15L);
        assertThat(summary.getPaymentMethodBreakdown().get(PaymentMethod.CASH)).isEqualByComparingTo("6500.00");
        assertThat(summary.getPaymentMethodBreakdown().get(PaymentMethod.CARD)).isEqualByComparingTo("3500.00");
        assertThat(summary.getPaymentMethodBreakdown().get(PaymentMethod.INSURANCE)).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Should return 0.0% profit margin without division-by-zero when revenue is zero")
    void getDailySalesSummary_WhenZeroRevenue_ReturnsZeroMargin() {
        when(saleRepository.calculateTotalRevenueBetween(any(), any(), eq(SaleStatus.COMPLETED))).thenReturn(BigDecimal.ZERO);
        when(saleItemRepository.calculateTotalCostBetween(any(), any(), eq(SaleStatus.COMPLETED))).thenReturn(BigDecimal.ZERO);
        when(saleItemRepository.calculateGrossProfitBetween(any(), any(), eq(SaleStatus.COMPLETED))).thenReturn(BigDecimal.ZERO);
        when(saleRepository.countSalesBetween(any(), any(), eq(SaleStatus.COMPLETED))).thenReturn(0L);
        when(saleRepository.getPaymentMethodBreakdown(any(), any(), eq(SaleStatus.COMPLETED))).thenReturn(List.of());

        DailySalesSummaryDTO summary = analyticsService.getDailySalesSummary(null);

        assertThat(summary.getReportDate()).isEqualTo(LocalDate.now());
        assertThat(summary.getProfitMarginPercentage()).isEqualTo(0.0);
        assertThat(summary.getTotalInvoicesCount()).isEqualTo(0L);
    }

    @Test
    @DisplayName("Should aggregate executive dashboard KPIs and critical inventory alerts")
    void getExecutiveDashboardOverview_ReturnsCombinedMetrics() {
        when(saleRepository.calculateTotalRevenueBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("5000.00"));
        when(saleItemRepository.calculateGrossProfitBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("1500.00"));
        when(saleRepository.countSalesBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(8L);

        List<StockSummaryDTO> stockSummaries = List.of(
                StockSummaryDTO.builder().drugCode("D1").totalStock(20L).build(),  // Low stock (<= 50)
                StockSummaryDTO.builder().drugCode("D2").totalStock(50L).build(),  // Low stock (<= 50)
                StockSummaryDTO.builder().drugCode("D3").totalStock(150L).build()  // Healthy stock
        );
        when(batchRepository.getStockSummaryOverview(any(LocalDate.class))).thenReturn(stockSummaries);
        when(batchRepository.findNearExpiryBatches(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(new MedicineBatch(), new MedicineBatch()));
        when(prescriptionRepository.countByStatus(PrescriptionStatus.PENDING)).thenReturn(4L);
        when(productCatalogRepository.findByIsActiveTrue())
                .thenReturn(List.of(new ProductCatalog(), new ProductCatalog(), new ProductCatalog()));

        DashboardOverviewDTO overview = analyticsService.getExecutiveDashboardOverview();

        assertThat(overview.getTodayRevenue()).isEqualByComparingTo("5000.00");
        assertThat(overview.getTodayGrossProfit()).isEqualByComparingTo("1500.00");
        assertThat(overview.getTodayProfitMarginPercentage()).isEqualTo(30.0);
        assertThat(overview.getTodayInvoicesCount()).isEqualTo(8L);
        assertThat(overview.getLowStockDrugsCount()).isEqualTo(2L);
        assertThat(overview.getNearExpiryBatchesCount()).isEqualTo(2L);
        assertThat(overview.getPendingPrescriptionsCount()).isEqualTo(4L);
        assertThat(overview.getTotalActiveDrugsCount()).isEqualTo(3L);
    }

    @Test
    @DisplayName("Should fetch top-selling drugs and fallback to limit 5 when non-positive limit is passed")
    void getTopSellingDrugs_HandlesLimitAndFallback() {
        TopSellingDrugDTO topDrug = new TopSellingDrugDTO("DRG-001", "Panadol", "Paracetamol", 120L, new BigDecimal("1200.00"));
        when(saleItemRepository.findTopSellingDrugs(SaleStatus.COMPLETED, PageRequest.of(0, 5)))
                .thenReturn(List.of(topDrug));

        List<TopSellingDrugDTO> result = analyticsService.getTopSellingDrugs(0);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDrugCode()).isEqualTo("DRG-001");
        verify(saleItemRepository).findTopSellingDrugs(SaleStatus.COMPLETED, PageRequest.of(0, 5));
    }

    @Test
    @DisplayName("Should return aggregated report for valid date range")
    void getDateRangeReport_ValidRange_ReturnsSummary() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);

        when(saleRepository.calculateTotalRevenueBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("250000.00"));
        when(saleItemRepository.calculateTotalCostBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("175000.00"));
        when(saleItemRepository.calculateGrossProfitBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(new BigDecimal("75000.00"));
        when(saleRepository.countSalesBetween(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(320L);
        when(saleRepository.getPaymentMethodBreakdown(any(), any(), eq(SaleStatus.COMPLETED)))
                .thenReturn(List.of());

        DailySalesSummaryDTO report = analyticsService.getDateRangeReport(start, end);

        assertThat(report.getTotalRevenue()).isEqualByComparingTo("250000.00");
        assertThat(report.getGrossProfit()).isEqualByComparingTo("75000.00");
        assertThat(report.getProfitMarginPercentage()).isEqualTo(30.0);
        assertThat(report.getTotalInvoicesCount()).isEqualTo(320L);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when endDate is before startDate")
    void getDateRangeReport_InvalidRange_ThrowsException() {
        LocalDate start = LocalDate.of(2026, 12, 10);
        LocalDate end = LocalDate.of(2026, 12, 1);

        assertThatThrownBy(() -> analyticsService.getDateRangeReport(start, end))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("End date cannot be before start date");
    }
}