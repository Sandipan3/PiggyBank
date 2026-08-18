package com.example.accountservice.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountUpdateRequest {

    @Size(min = 3, max = 100, message = "Account name must be between 3 and 100 characters")
    private String accountName;

    private String currency;

    private Boolean active;
}