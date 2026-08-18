package com.example.transactionservice.controller;

import com.example.transactionservice.dto.ApiResponse;
import com.example.transactionservice.dto.TransactionRequest;
import com.example.transactionservice.dto.TransactionResponse;
import com.example.transactionservice.entity.TransactionStatus;
import com.example.transactionservice.entity.TransactionType;
import com.example.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<ApiResponse<TransactionResponse>> processTransaction(
            @Valid @RequestBody TransactionRequest request,
            @RequestHeader(value = "X-User-Id" , required = false) String userIdHeader){

        log.info("Received transaction request: type={}, amount={}, accountId={}",
                request.getType(), request.getAmount(), request.getAccountId());

        TransactionResponse response = transactionService.processTransaction(request,userIdHeader);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Transaction processed successfully",response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TransactionResponse>> getTransactionById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching transaction with id: {}", id);

        TransactionResponse transaction = transactionService.getTransactionById(id, userIdHeader);
        return ResponseEntity.ok(ApiResponse.success("Transaction found", transaction));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByAccountId(
            @PathVariable Long accountId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching all transactions for account: {}", accountId);

        List<TransactionResponse> transactions = transactionService
                .getTransactionsByAccountId(accountId, userIdHeader);
        return ResponseEntity.ok(ApiResponse.success("Transactions found", transactions));
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByType(
            @PathVariable TransactionType type,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching transactions by type: {}", type);

        List<TransactionResponse> transactions = transactionService
                .getTransactionsByType(type, userIdHeader);
        return ResponseEntity.ok(ApiResponse.success("Transactions found", transactions));
    }

    @GetMapping("/account/{accountId}/status/{status}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByAccountIdAndStatus(
            @PathVariable Long accountId,
            @PathVariable TransactionStatus status,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching transactions for account: {}, status: {}", accountId, status);

        List<TransactionResponse> transactions = transactionService
                .getTransactionsByAccountIdAndStatus(accountId, status, userIdHeader);
        return ResponseEntity.ok(ApiResponse.success("Transactions found", transactions));
    }

    @GetMapping("/account/{accountId}/type/{type}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByAccountIdAndType(
            @PathVariable Long accountId,
            @PathVariable TransactionType type,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching transactions for account: {}, type: {}", accountId, type);

        List<TransactionResponse> transactions = transactionService
                .getTransactionsByAccountIdAndType(accountId, type, userIdHeader);
        return ResponseEntity.ok(ApiResponse.success("Transactions found", transactions));
    }

    @GetMapping("/account/{accountId}/status/{status}/type/{type}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByAccountIdAndStatusAndType(
            @PathVariable Long accountId,
            @PathVariable TransactionStatus status,
            @PathVariable TransactionType type,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching transactions for account: {}, status: {}, type: {}",
                accountId, status, type);

        List<TransactionResponse> transactions = transactionService
                .getTransactionsByAccountIdAndStatusAndType(accountId, status, type, userIdHeader);
        return ResponseEntity.ok(ApiResponse.success("Transactions found", transactions));
    }

}
