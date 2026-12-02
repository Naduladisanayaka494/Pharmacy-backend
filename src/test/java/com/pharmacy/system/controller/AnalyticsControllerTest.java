package com.pharmacy.system.controller;

import com.pharmacy.system.dto.report.DailySalesSummaryDTO;
import com.pharmacy.system.dto.report.DashboardOverviewDTO;
import com.pharmacy.system.dto.report.TopSellingDrugDTO;
import com.pharmacy.system.entity.PaymentMethod;
import com.pharmacy.system.service.AnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalyticsService analyticsService;

    private DailySalesSummaryDTO sampleSummary;
    private DashboardOverviewDTO sampleOverview;
    private List<TopSellingDrugDTO> sampleTopDrugs;

    @BeforeEach
    void setUp() {
        sampleSummary = DailySalesSummaryDTO.builder()
                .reportDate(LocalDate.of(2026, 12, 1))
                .totalRevenue(new BigDecimal("10000.00"))
                .totalCost(new BigDecimal("7000.00"))
                .grossProfit(new BigDecimal("3000.00"))
                .profitMarginPercentage(30.0)
                .totalInvoicesCount(12L)
                .paymentMethodBreakdown(Map.of(PaymentMethod.CASH, new BigDecimal("10000.00")))
                .build();

        sampleOverview = DashboardOverviewDTO.builder()
                .todayRevenue(new BigDecimal("5000.00"))
                .todayGrossProfit(new BigDecimal("1500.00"))
                .todayInvoicesCount(6L)
                .todayProfitMarginPercentage(30.0)
                .lowStockDrugsCount(3L)
                .nearExpiryBatchesCount(2L)
                .pendingPrescriptionsCount(1L)
                .totalActiveDrugsCount(50L)
                .build();

        sampleTopDrugs = List.of(
                new TopSellingDrugDTO("DRG-PARA-500", "Panadol 500mg", "Paracetamol", 200L, new BigDecimal("2000.00"))
        );
    }

    // daily-summary RBAC Tests

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("GET /daily-summary - ADMIN allowed (200 OK)")
    void getDailySummary_AsAdmin_Returns200() throws Exception {
        when(analyticsService.getDailySalesSummary(any())).thenReturn(sampleSummary);

        mockMvc.perform(get("/api/v1/analytics/daily-summary").param("date", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(10000.00))
                .andExpect(jsonPath("$.grossProfit").value(3000.00))
                .andExpect(jsonPath("$.profitMarginPercentage").value(30.0));
    }

    @Test
    @WithMockUser(roles = {"STORE_MANAGER"})
    @DisplayName("GET /daily-summary - STORE_MANAGER allowed (200 OK)")
    void getDailySummary_AsStoreManager_Returns200() throws Exception {
        when(analyticsService.getDailySalesSummary(any())).thenReturn(sampleSummary);

        mockMvc.perform(get("/api/v1/analytics/daily-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInvoicesCount").value(12));
    }

    @Test
    @WithMockUser(roles = {"CASHIER"})
    @DisplayName("GET /daily-summary - CASHIER blocked (403 Forbidden)")
    void getDailySummary_AsCashier_Returns403() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/daily-summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"PHARMACIST"})
    @DisplayName("GET /daily-summary - PHARMACIST blocked (403 Forbidden)")
    void getDailySummary_AsPharmacist_Returns403() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/daily-summary"))
                .andExpect(status().isForbidden());
    }

    // dashboard-overview RBAC Tests

    @Test
    @WithMockUser(roles = {"STORE_MANAGER"})
    @DisplayName("GET /dashboard-overview - STORE_MANAGER allowed (200 OK)")
    void getDashboardOverview_AsStoreManager_Returns200() throws Exception {
        when(analyticsService.getExecutiveDashboardOverview()).thenReturn(sampleOverview);

        mockMvc.perform(get("/api/v1/analytics/dashboard-overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lowStockDrugsCount").value(3))
                .andExpect(jsonPath("$.nearExpiryBatchesCount").value(2));
    }

    @Test
    @WithMockUser(roles = {"CASHIER"})
    @DisplayName("GET /dashboard-overview - CASHIER blocked (403 Forbidden)")
    void getDashboardOverview_AsCashier_Returns403() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/dashboard-overview"))
                .andExpect(status().isForbidden());
    }

    // fast-moving RBAC Tests

    @Test
    @WithMockUser(roles = {"PHARMACIST"})
    @DisplayName("GET /fast-moving - PHARMACIST allowed (200 OK)")
    void getFastMoving_AsPharmacist_Returns200() throws Exception {
        when(analyticsService.getTopSellingDrugs(anyInt())).thenReturn(sampleTopDrugs);

        mockMvc.perform(get("/api/v1/analytics/fast-moving").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].drugCode").value("DRG-PARA-500"))
                .andExpect(jsonPath("$[0].totalUnitsSold").value(200));
    }

    @Test
    @WithMockUser(roles = {"CASHIER"})
    @DisplayName("GET /fast-moving - CASHIER blocked (403 Forbidden)")
    void getFastMoving_AsCashier_Returns403() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/fast-moving"))
                .andExpect(status().isForbidden());
    }

    // range-report RBAC Tests

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("GET /range-report - ADMIN allowed (200 OK)")
    void getRangeReport_AsAdmin_Returns200() throws Exception {
        when(analyticsService.getDateRangeReport(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(sampleSummary);

        mockMvc.perform(get("/api/v1/analytics/range-report")
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(10000.00));
    }

    @Test
    @WithMockUser(roles = {"STORE_MANAGER"})
    @DisplayName("GET /range-report - STORE_MANAGER blocked (403 Forbidden)")
    void getRangeReport_AsStoreManager_Returns403() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/range-report")
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-30"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"CASHIER"})
    @DisplayName("GET /range-report - CASHIER blocked (403 Forbidden)")
    void getRangeReport_AsCashier_Returns403() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/range-report")
                        .param("startDate", "2026-11-01")
                        .param("endDate", "2026-11-30"))
                .andExpect(status().isForbidden());
    }
}