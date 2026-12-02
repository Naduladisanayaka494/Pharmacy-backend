package com.pharmacy.system.scheduler;

import com.pharmacy.system.entity.MedicineBatch;
import com.pharmacy.system.entity.ProductCatalog;
import com.pharmacy.system.repository.MedicineBatchRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpiryAlertSchedulerTest {

    @Mock
    private MedicineBatchRepository batchRepository;

    @InjectMocks
    private ExpiryAlertScheduler expiryAlertScheduler;

    @Test
    @DisplayName("Should scan 30-day, 60-day, and 90-day expiry windows")
    void scanAndAlertNearExpiryDrugs_ScansAllThreeWindows() {
        ProductCatalog drug = ProductCatalog.builder()
                .drugCode("DRG-AMOX-500")
                .brandName("Amoxil 500mg")
                .build();

        MedicineBatch criticalBatch = MedicineBatch.builder()
                .batchNumber("B-2026-01")
                .productCatalog(drug)
                .stockQty(40)
                .expDate(LocalDate.now().plusDays(15))
                .build();

        when(batchRepository.findNearExpiryBatches(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(criticalBatch))
                .thenReturn(List.of())
                .thenReturn(List.of());

        expiryAlertScheduler.scanAndAlertNearExpiryDrugs();

        verify(batchRepository, times(3)).findNearExpiryBatches(any(LocalDate.class), any(LocalDate.class));
    }
}