package com.techbookstore.app.repository;

import com.techbookstore.app.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    
    Optional<Order> findByOrderNumber(String orderNumber);
    
    List<Order> findByStatus(Order.OrderStatus status);
    
    List<Order> findByType(Order.OrderType type);
    
    List<Order> findByCustomerId(Long customerId);
    
    @Query("SELECT o FROM Order o WHERE o.orderDate >= :startDate AND o.orderDate <= :endDate")
    List<Order> findByOrderDateBetween(@Param("startDate") LocalDateTime startDate, 
                                      @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT o FROM Order o WHERE " +
           "(:status IS NULL OR o.status = :status) AND " +
           "(:type IS NULL OR o.type = :type) AND " +
           "(:customerId IS NULL OR o.customerId = :customerId) AND " +
           "(:startDate IS NULL OR o.orderDate >= :startDate) AND " +
           "(:endDate IS NULL OR o.orderDate <= :endDate)")
    Page<Order> findOrdersWithFilters(@Param("status") Order.OrderStatus status,
                                     @Param("type") Order.OrderType type,
                                     @Param("customerId") Long customerId,
                                     @Param("startDate") LocalDateTime startDate,
                                     @Param("endDate") LocalDateTime endDate,
                                     Pageable pageable);
    
    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
    Long countByStatus(@Param("status") Order.OrderStatus status);
    
    @Query("SELECT o FROM Order o WHERE o.orderNumber LIKE %:keyword% OR " +
           "CAST(o.customerId AS string) LIKE %:keyword%")
    Page<Order> findByKeyword(@Param("keyword") String keyword, Pageable pageable);

    @Query("""
        SELECT DISTINCT o FROM Order o
        LEFT JOIN FETCH o.orderItems item
        LEFT JOIN FETCH item.book book
        LEFT JOIN FETCH book.publisher
        WHERE o.id IN :orderIds
        """)
    List<Order> findWithItemsAndBooksByIdIn(@Param("orderIds") Collection<Long> orderIds);

    @Query("""
        SELECT item.book.id AS bookId, SUM(item.quantity) AS quantity
        FROM OrderItem item JOIN item.order o
        WHERE item.book.id IN :bookIds AND o.orderDate BETWEEN :startDate AND :endDate
        GROUP BY item.book.id
        """)
    List<BookDemand> sumQuantityByBookIdsAndOrderDateBetween(@Param("bookIds") Collection<Long> bookIds,
                                                            @Param("startDate") LocalDateTime startDate,
                                                            @Param("endDate") LocalDateTime endDate);

    @Query("""
        SELECT AVG(item.quantity) FROM OrderItem item JOIN item.order o
        WHERE item.book.id = :bookId AND o.orderDate BETWEEN :startDate AND :endDate
        """)
    Optional<Double> averageItemQuantityByBookIdAndOrderDateBetween(@Param("bookId") Long bookId,
                                                                     @Param("startDate") LocalDateTime startDate,
                                                                     @Param("endDate") LocalDateTime endDate);

    @Query("""
        SELECT item.book.id AS bookId, YEAR(o.orderDate) AS year, MONTH(o.orderDate) AS month,
               SUM(item.quantity) AS quantity
        FROM OrderItem item JOIN item.order o
        WHERE item.book.id IN :bookIds AND o.orderDate BETWEEN :startDate AND :endDate
        GROUP BY item.book.id, YEAR(o.orderDate), MONTH(o.orderDate)
        ORDER BY item.book.id, YEAR(o.orderDate), MONTH(o.orderDate)
        """)
    List<MonthlyBookDemand> sumMonthlyQuantityByBookIdsAndOrderDateBetween(@Param("bookIds") Collection<Long> bookIds,
                                                                          @Param("startDate") LocalDateTime startDate,
                                                                          @Param("endDate") LocalDateTime endDate);

    interface BookDemand {
        Long getBookId();
        Long getQuantity();
    }

    interface MonthlyBookDemand extends BookDemand {
        Integer getYear();
        Integer getMonth();
    }

    @Query("""
        SELECT o.id AS orderId, item.quantity AS quantity
        FROM OrderItem item JOIN item.order o
        WHERE item.book.id = :bookId AND o.orderDate BETWEEN :startDate AND :endDate
        """)
    List<OrderItemDemand> findItemQuantitiesByBookIdAndOrderDateBetween(
        @Param("bookId") Long bookId, @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate);

    interface OrderItemDemand {
        Long getOrderId();
        Integer getQuantity();
    }
}
