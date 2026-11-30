package com.pharmacy.system.scheduler;

import com.pharmacy.system.entity.MedicineBatch;
import com.pharmacy.system.repository.MedicineBatchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExpiryAlertScheduler {

    private final MedicineBatchRepository batchRepository;

    // Daily Cron Job at 08:00 AM
    @Scheduled(cron = "${pharmacy.scheduler.expiry-cron:0 0 8 * * *}")
    public void scanAndAlertNearExpiryDrugs() {
        log.info("====== [CRON] Starting Daily Near-Expiry Drug Audit Job ======");
        LocalDate today = LocalDate.now();

        // 1. Scan 30-Day Critical Window (Imminent Expiry)
        List<MedicineBatch> criticalBatches = batchRepository.findNearExpiryBatches(today, today.plusDays(30));
        processExpiryAlerts(criticalBatches, "CRITICAL (<= 30 Days)", today);

        // 2. Scan 31 - 60 Days Window (Medium Risk)
        List<MedicineBatch> mediumRiskBatches = batchRepository.findNearExpiryBatches(today.plusDays(31), today.plusDays(60));
        processExpiryAlerts(mediumRiskBatches, "HIGH RISK (31 - 60 Days)", today);

        // 3. Scan 61 - 90 Days Window (Advisory / Reorder Watchlist)
        List<MedicineBatch> advisoryBatches = batchRepository.findNearExpiryBatches(today.plusDays(61), today.plusDays(90));
        processExpiryAlerts(advisoryBatches, "WATCHLIST (61 - 90 Days)", today);

        log.info("====== [CRON] Completed Daily Near-Expiry Audit. Critical: {}, High: {}, Watchlist: {} ======",
                criticalBatches.size(), mediumRiskBatches.size(), advisoryBatches.size());
    }

    // Helper: Log alerts and trigger notification dispatch stubs
    private void processExpiryAlerts(List<MedicineBatch> batches, String severity, LocalDate today) {
        if (batches.isEmpty()) {
            log.info("No batches found under category: {}", severity);
            return;
        }

        log.warn("Found {} batch(es) categorized under: {}", batches.size(), severity);
        for (MedicineBatch batch : batches) {
            long daysRemaining = ChronoUnit.DAYS.between(today, batch.getExpDate());
            String drugName = batch.getProductCatalog() != null ? batch.getProductCatalog().getBrandName() : "UNKNOWN";
            String drugCode = batch.getProductCatalog() != null ? batch.getProductCatalog().getDrugCode() : "N/A";

            log.warn("[EXPIRY ALERT - {}] Drug: {} ({}), Batch: #{}, Stock: {} units, Expiry Date: {} ({} days left)",
                    severity, drugName, drugCode, batch.getBatchNumber(), batch.getStockQty(), batch.getExpDate(), daysRemaining);

            // Notification Gateway Stub (SMS / Email to Store Manager)
            dispatchAlertNotification(batch, severity, daysRemaining);
        }
    }

    // Notification integration stub (e.g., Dialog/Mobitel SMS Gateway or Admin Email)
    private void dispatchAlertNotification(MedicineBatch batch, String severity, long daysRemaining) {
        // Ready for SMS/Email gateway integration in Production
        log.debug("Dispatched alert event for batch #{} ({})", batch.getBatchNumber(), severity);
    }
}