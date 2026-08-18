package com.example.transactionservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountBalanceResponse {
    private Long id;
    private Long userId;
    private String accountNumber;
    private String accountName;
    private BigDecimal balance;
    private String currency;
    private boolean active;
}