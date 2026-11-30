package com.techbookstore.app.dto;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import org.springframework.web.bind.annotation.*;

public class ReceiveStockRequest {
    private Long bookId;
    private Integer quantity;
    private String location; // STORE or WAREHOUSE

    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}
