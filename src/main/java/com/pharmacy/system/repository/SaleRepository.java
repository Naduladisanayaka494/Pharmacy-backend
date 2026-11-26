package com.pharmacy.system.repository;

import com.pharmacy.system.entity.PaymentMethod;
import com.pharmacy.system.entity.Sale;
import com.pharmacy.system.entity.SaleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    // Find sale by invoice number
    Optional<Sale> findByInvoiceNumber(String invoiceNumber);

    // Check if invoice number exists
    boolean existsByInvoiceNumber(String invoiceNumber);

    // Fetch sale with itemized lines and details (anti N+1)
    @Query("""
        SELECT DISTINCT s FROM Sale s
        LEFT JOIN FETCH s.items i
        LEFT JOIN FETCH i.productCatalog
        LEFT JOIN FETCH i.medicineBatch
        LEFT JOIN FETCH s.cashier
        LEFT JOIN FETCH s.prescription
        WHERE s.invoiceNumber = :invoiceNumber
    """)
    Optional<Sale> findByInvoiceNumberWithDetails(@Param("invoiceNumber") String invoiceNumber);

    // Sales by date range
    List<Sale> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime startDate, LocalDateTime endDate);

    // Sales by cashier username
    List<Sale> findByCashier_UsernameOrderByCreatedAtDesc(String cashierUsername);

    // Sales by status
    List<Sale> findByStatusOrderByCreatedAtDesc(SaleStatus status);

    // Total revenue (SUM netTotal)
    @Query("""
        SELECT COALESCE(SUM(s.netTotal), 0)
        FROM Sale s
        WHERE s.createdAt >= :startDate AND s.createdAt <= :endDate
          AND s.status = :status
    """)
    BigDecimal calculateTotalRevenueBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") SaleStatus status
    );

    // Total invoice count
    @Query("""
        SELECT COUNT(s.id)
        FROM Sale s
        WHERE s.createdAt >= :startDate AND s.createdAt <= :endDate
          AND s.status = :status
    """)
    Long countSalesBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") SaleStatus status
    );

    // Revenue breakdown by payment method
    @Query("""
        SELECT s.paymentMethod, COALESCE(SUM(s.netTotal), 0)
        FROM Sale s
        WHERE s.createdAt >= :startDate AND s.createdAt <= :endDate
          AND s.status = :status
        GROUP BY s.paymentMethod
    """)
    List<Object[]> getPaymentMethodBreakdown(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") SaleStatus status
    );
}
