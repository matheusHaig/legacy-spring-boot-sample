package com.techbookstore.app.dto;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import org.springframework.web.bind.annotation.*;

public class AdjustStockRequest {
    private Long bookId;
    private Integer storeStock;
    private Integer warehouseStock;

    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }
    public Integer getStoreStock() { return storeStock; }
    public void setStoreStock(Integer storeStock) { this.storeStock = storeStock; }
    public Integer getWarehouseStock() { return warehouseStock; }
    public void setWarehouseStock(Integer warehouseStock) { this.warehouseStock = warehouseStock; }
}
