package com.techbookstore.app.dto;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import org.springframework.web.bind.annotation.*;

public class BarcodeScanRequest {
    private String barcode;
    private String operation;

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
}
