package com.techbookstore.app.repository;

import com.techbookstore.app.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByBookId(Long bookId);

    @Query("""
        SELECT i FROM Inventory i JOIN FETCH i.book book LEFT JOIN FETCH book.publisher
        WHERE book.id IN :bookIds
        """)
    List<Inventory> findByBookIdIn(@Param("bookIds") Collection<Long> bookIds);

    @Query("""
        SELECT i FROM Inventory i JOIN FETCH i.book book LEFT JOIN FETCH book.publisher
        WHERE i.lastSoldDate IS NULL OR i.lastSoldDate < :cutoff
        """)
    List<Inventory> findDeadStock(@Param("cutoff") LocalDate cutoff);

    @Query("SELECT i FROM Inventory i WHERE i.reorderPoint IS NOT NULL AND (i.storeStock + i.warehouseStock) <= i.reorderPoint")
    List<Inventory> findLowStockItems();

    @Query("SELECT i FROM Inventory i WHERE (i.storeStock + i.warehouseStock) <= 0")
    List<Inventory> findOutOfStockItems();
}
