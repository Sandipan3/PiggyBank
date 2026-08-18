package com.example.accountservice.service;

import com.example.accountservice.dto.AccountRequest;
import com.example.accountservice.dto.AccountResponse;
import com.example.accountservice.dto.AccountUpdateRequest;
import com.example.accountservice.entity.Account;
import com.example.accountservice.repository.AccountRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Random;

@Service
@Slf4j
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    private AccountResponse mapToResponse(Account account){
        return AccountResponse.builder()
                .id(account.getId())
                .userId(account.getUserId())
                .accountName(account.getAccountName())
                .accountNumber(account.getAccountNumber())
                .accountType(account.getAccountType())
                .balance(account.getBalance())
                .currency(account.getCurrency())
                .active(account.isActive())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }

    private String generateAccountNumber(){
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        sb.append("ACC");

        for(int i = 0 ; i < 10 ; i++){
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    public AccountResponse createAccount(AccountRequest request){
        log.info("Creating account for user: {}", request.getUserId());

        String accountNumber = generateAccountNumber();

        // unique account number
        while (accountRepository.existsByAccountNumber(accountNumber)){
            accountNumber = generateAccountNumber();
        }

        Account account = Account.builder()
                .userId(request.getUserId())
                .accountNumber(accountNumber)
                .accountName(request.getAccountName())
                .accountType(request.getAccountType())
                .balance(request.getInitialBalance())
                .currency(request.getCurrency() != null ? request.getCurrency() : "USD")
                .active(true)
                .build();

        account = accountRepository.save(account);

        log.info("Account created successfully: {} for user: {}", accountNumber, request.getUserId());
        return mapToResponse(account);
    }

    public AccountResponse getAccountById(Long id){
        log.info("Fetching account by id: {}",id);

        Account account = accountRepository.findById(id)
                .orElseThrow(()->new RuntimeException("Account not found with id: " + id));

        return mapToResponse(account);
    }

    public AccountResponse getAccountByNumber(String accountNumber){
        log.info("Fetching account by number: {}", accountNumber);

        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new RuntimeException("Account not found with number: " + accountNumber));

        return mapToResponse(account);
    }

    public List<AccountResponse> getAccountsByUserId(Long userId) {
        log.info("Fetching all accounts for user: {}", userId);

        List<Account> accounts = accountRepository.findByUserId(userId);

        if (accounts.isEmpty()) {
            throw new RuntimeException("No accounts found for user: " + userId);
        }

        return accounts.stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<AccountResponse> getActiveAccountsByUserId(Long userId) {
        log.info("Fetching active accounts for user: {}", userId);

        List<Account> accounts = accountRepository.findByUserIdAndActiveTrue(userId);

        if (accounts.isEmpty()) {
            throw new RuntimeException("No active accounts found for user: " + userId);
        }

        return accounts.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public AccountResponse updateAccount(Long id , AccountUpdateRequest request){
        log.info("Updating account: {}", id);

        Account account = accountRepository.findById(id)
                .orElseThrow(()-> new RuntimeException("Account not found with id: " + id));

        if(request.getAccountName() != null){
            account.setAccountName(request.getAccountName());
        }

        if (request.getCurrency() != null) {
            account.setCurrency(request.getCurrency());
        }

        if (request.getActive() != null) {
            account.setActive(request.getActive());
        }

        account.setUpdatedAt(LocalDateTime.now());

        account = accountRepository.save(account);
        log.info("Account updated successfully: {}", id);

        return mapToResponse(account);
    }

    @Transactional
    public BigDecimal updateBalance(Long id , BigDecimal amount){
        log.info("Updating balance for account: {}, amount: {}", id, amount);

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found with id: " + id));

        if (!account.isActive()) {
            throw new RuntimeException("Account is not active");
        }

        BigDecimal newBalance = account.getBalance().add(amount);

        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        account.setBalance(newBalance);
        account.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(account);

        log.info("Balance updated for account: {}, new balance: {}", id, newBalance);

        return newBalance;
    }

    @Transactional
    public void deleteAccount(Long id){
        log.info("Deleting account: {}", id);

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Account not found with id: " + id));

        // Soft delete - just deactivate
        account.setActive(false);
        account.setUpdatedAt(LocalDateTime.now());
        accountRepository.save(account);

        log.info("Account deactivated successfully: {}", id);
    }
}
