package com.pharmacy.system.controller;

import com.pharmacy.system.dto.report.DailySalesSummaryDTO;
import com.pharmacy.system.dto.report.DashboardOverviewDTO;
import com.pharmacy.system.dto.report.TopSellingDrugDTO;
import com.pharmacy.system.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics & Reports", description = "Executive dashboard metrics, daily/range financial reports, and fast-moving drug analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    // Daily financial summary (defaults to today if date is omitted)
    @GetMapping("/daily-summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Get daily sales and profit summary (ADMIN, STORE_MANAGER only)")
    public ResponseEntity<DailySalesSummaryDTO> getDailySalesSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(analyticsService.getDailySalesSummary(date));
    }

    // Executive dashboard KPI cards and operational alert counts
    @GetMapping("/dashboard-overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Get executive dashboard overview with KPIs and alerts (ADMIN, STORE_MANAGER only)")
    public ResponseEntity<DashboardOverviewDTO> getDashboardOverview() {
        return ResponseEntity.ok(analyticsService.getExecutiveDashboardOverview());
    }

    // Top-selling / fast-moving medicines list
    @GetMapping("/fast-moving")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER', 'PHARMACIST')")
    @Operation(summary = "Get top-selling fast-moving drugs (ADMIN, STORE_MANAGER, PHARMACIST)")
    public ResponseEntity<List<TopSellingDrugDTO>> getFastMovingDrugs(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(analyticsService.getTopSellingDrugs(limit));
    }

    // Custom date range financial report
    @GetMapping("/range-report")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get sales and profit report for a date range (ADMIN only)")
    public ResponseEntity<DailySalesSummaryDTO> getDateRangeReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(analyticsService.getDateRangeReport(startDate, endDate));
    }
}