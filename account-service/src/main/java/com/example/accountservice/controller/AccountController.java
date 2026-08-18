package com.example.accountservice.controller;

import com.example.accountservice.dto.AccountRequest;
import com.example.accountservice.dto.AccountResponse;
import com.example.accountservice.dto.AccountUpdateRequest;
import com.example.accountservice.dto.ApiResponse;
import com.example.accountservice.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Slf4j
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<ApiResponse<AccountResponse>> createAccount(
            @Valid @RequestBody AccountRequest request,
            @RequestHeader(value = "X-User-Id" , required = false) String userIdHeader){

        log.info("Received create account request");

        if(userIdHeader != null && !userIdHeader.equals(request.getUserId().toString())){
            log.warn("User ID mismatch: header={}, request={}", userIdHeader, request.getUserId());
            throw new RuntimeException("User ID mismatch");
        }

        AccountResponse response = accountService.createAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account created successfully" , response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccountById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id" , required = false) String userIdHeader){

        log.info("Fetching account with id: {}", id);

        AccountResponse account = accountService.getAccountById(id);

        if (userIdHeader != null && !userIdHeader.equals(account.getUserId().toString())) {
            log.warn("User {} tried to access account {} belonging to user {}",
                    userIdHeader, id, account.getUserId());
            throw new RuntimeException("Access denied");
        }

        return ResponseEntity.ok(ApiResponse.success("Account found" , account));
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccountByNumber(
            @PathVariable String accountNumber,
            @RequestHeader(value = "X-User-Id" , required = false) String userIdHeader){

        log.info("Fetching account with number: {}", accountNumber);

        AccountResponse account = accountService.getAccountByNumber(accountNumber);

        // Check if the user has access to this account
        if (userIdHeader != null && !userIdHeader.equals(account.getUserId().toString())) {
            log.warn("User {} tried to access account {} belonging to user {}",
                    userIdHeader, accountNumber, account.getUserId());
            throw new RuntimeException("Access denied");
        }
        return ResponseEntity.ok(ApiResponse.success("Account found", account));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getAccountsByUserId(
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {

        log.info("Fetching all accounts for user: {}", userId);

        if (userIdHeader != null && !userIdHeader.equals(userId.toString())) {
            log.warn("User {} tried to access accounts of user {}", userIdHeader, userId);
            throw new RuntimeException("Access denied");
        }

        List<AccountResponse> accounts = accountService.getAccountsByUserId(userId);
        return ResponseEntity.ok(ApiResponse.success("Accounts found", accounts));
    }

    @GetMapping("/user/{userId}/active")
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getActiveAccountsByUserId(
            @PathVariable Long userId,
            @RequestHeader(value = "X-User-Id" , required = false) String userIdHeader){

        log.info("Fetching active accounts for user: {}", userId);

        // Check if the user is accessing their own accounts
        if (userIdHeader != null && !userIdHeader.equals(userId.toString())) {
            log.warn("User {} tried to access active accounts of user {}", userIdHeader, userId);
            throw new RuntimeException("Access denied");
        }

        List<AccountResponse> accounts = accountService.getActiveAccountsByUserId(userId);
        return ResponseEntity.ok(ApiResponse.success("Active accounts found", accounts));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountResponse>> updateAccount(
            @PathVariable Long id,
            @Valid @RequestBody AccountUpdateRequest request,
            @RequestHeader(value = "X-User-Id",required = false) String userIdHeader){

        log.info("Updating account: {}", id);

        AccountResponse existingAccount = accountService.getAccountById(id);

        if(userIdHeader != null && !userIdHeader.equals(existingAccount.getUserId().toString())){
            log.warn("User {} tried to update account {} belonging to user {}",
                    userIdHeader, id, existingAccount.getUserId());
            throw new RuntimeException("Access denied");
        }

        AccountResponse response = accountService.updateAccount(id , request);
        return ResponseEntity.ok(ApiResponse.success("Account updated successfully", response));
    }

    @PatchMapping("/{id}/balance")
    public ResponseEntity<ApiResponse<BigDecimal>> updateBalance(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestHeader(value = "X-User-Id",required = false) String userIdHeader){

        log.info("Updating balance for account: {}, amount: {}", id, amount);

        AccountResponse existingAccount = accountService.getAccountById(id);
        if (userIdHeader != null && !userIdHeader.equals(existingAccount.getUserId().toString())) {
            log.warn("User {} tried to update balance of account {} belonging to user {}",
                    userIdHeader, id, existingAccount.getUserId());
            throw new RuntimeException("Access denied");
        }

        BigDecimal newBalance = accountService.updateBalance(id,amount);
        return ResponseEntity.ok(ApiResponse.success("Balance updated successfully", newBalance));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader){

        log.info("Deleting account: {}", id);
        // Verify the user owns this account
        AccountResponse existingAccount = accountService.getAccountById(id);
        if (userIdHeader != null && !userIdHeader.equals(existingAccount.getUserId().toString())) {
            log.warn("User {} tried to delete account {} belonging to user {}",
                    userIdHeader, id, existingAccount.getUserId());
            throw new RuntimeException("Access denied");
        }
        accountService.deleteAccount(id);
        return ResponseEntity.ok(ApiResponse.success("Account deleted successfully", null));
    }
}
