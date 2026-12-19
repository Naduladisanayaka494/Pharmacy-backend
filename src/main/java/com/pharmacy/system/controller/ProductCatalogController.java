package com.pharmacy.system.controller;

import com.pharmacy.system.dto.DrugRequestDTO;
import com.pharmacy.system.dto.DrugResponseDTO;
import com.pharmacy.system.entity.ScheduleType;
import com.pharmacy.system.service.ProductCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/drugs")
@RequiredArgsConstructor
@Tag(name = "Product Catalog", description = "Endpoints for managing the base drug directory, search, and classifications")
public class ProductCatalogController {

    private final ProductCatalogService productCatalogService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Register a new medicine into the catalog (ADMIN, STORE_MANAGER only)")
    public ResponseEntity<DrugResponseDTO> createDrug(@Valid @RequestBody DrugRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productCatalogService.createDrug(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER', 'PHARMACIST', 'CASHIER')")
    @Operation(summary = "Get all active medicines in the catalog")
    public ResponseEntity<List<DrugResponseDTO>> getAllActiveDrugs() {
        return ResponseEntity.ok(productCatalogService.getAllActiveDrugs());
    }

    @GetMapping("/{drugCode}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER', 'PHARMACIST', 'CASHIER')")
    @Operation(summary = "Get medicine details by drug code")
    public ResponseEntity<DrugResponseDTO> getDrugByCode(@PathVariable String drugCode) {
        return ResponseEntity.ok(productCatalogService.getDrugByCode(drugCode));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER', 'PHARMACIST', 'CASHIER')")
    @Operation(summary = "Search active medicines by brand name or generic name")
    public ResponseEntity<List<DrugResponseDTO>> searchDrugs(@RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(productCatalogService.searchDrugs(keyword));
    }

    @GetMapping("/schedule/{scheduleType}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER', 'PHARMACIST', 'CASHIER')")
    @Operation(summary = "Filter active medicines by schedule type (OTC, PRESCRIPTION_ONLY, NARCOTICS)")
    public ResponseEntity<List<DrugResponseDTO>> getDrugsBySchedule(@PathVariable ScheduleType scheduleType) {
        return ResponseEntity.ok(productCatalogService.getDrugsBySchedule(scheduleType));
    }

    @GetMapping("/category/{category}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER', 'PHARMACIST', 'CASHIER')")
    @Operation(summary = "Filter active medicines by category")
    public ResponseEntity<List<DrugResponseDTO>> getDrugsByCategory(@PathVariable String category) {
        return ResponseEntity.ok(productCatalogService.getDrugsByCategory(category));
    }

    @PutMapping("/{drugCode}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STORE_MANAGER')")
    @Operation(summary = "Update an existing medicine (ADMIN, STORE_MANAGER only)")
    public ResponseEntity<DrugResponseDTO> updateDrug(
            @PathVariable String drugCode,
            @Valid @RequestBody DrugRequestDTO request
    ) {
        return ResponseEntity.ok(productCatalogService.updateDrug(drugCode, request));
    }

    @DeleteMapping("/{drugCode}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate (soft delete) a medicine (ADMIN only)")
    public ResponseEntity<Map<String, String>> deactivateDrug(@PathVariable String drugCode) {
        productCatalogService.deactivateDrug(drugCode);
        return ResponseEntity.ok(Map.of("message", "Medicine deactivated successfully: " + drugCode));
    }
}