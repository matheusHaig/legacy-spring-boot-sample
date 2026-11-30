package com.techbookstore.app.mapper;

import com.techbookstore.app.entity.Customer;
import com.techbookstore.app.dto.*;

public final class CustomerMapper {
    private CustomerMapper() {}

    public static CustomerDto toDto(Customer customer) {
        if (customer == null) return null;
        CustomerDto dto = new CustomerDto();

        dto.setId(customer.getId());
        dto.setCustomerType(customer.getCustomerType() != null ? customer.getCustomerType().toString() : null);
        dto.setName(customer.getName());
        dto.setNameKana(customer.getNameKana());
        dto.setEmail(customer.getEmail());
        dto.setPhone(customer.getPhone());
        dto.setBirthDate(customer.getBirthDate());
        dto.setGender(customer.getGender() != null ? customer.getGender().toString() : null);
        dto.setOccupation(customer.getOccupation());
        dto.setCompanyName(customer.getCompanyName());
        dto.setDepartment(customer.getDepartment());
        dto.setPostalCode(customer.getPostalCode());
        dto.setAddress(customer.getAddress());
        dto.setStatus(customer.getStatus() != null ? customer.getStatus().toString() : null);
        dto.setNotes(customer.getNotes());
        dto.setCreatedAt(customer.getCreatedAt());
        dto.setUpdatedAt(customer.getUpdatedAt());

        return dto;
    }
}
