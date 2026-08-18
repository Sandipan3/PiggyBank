package com.example.transactionservice.service;

import com.example.transactionservice.dto.AccountBalanceResponse;
import com.example.transactionservice.dto.ApiResponse;
import com.example.transactionservice.dto.TransactionRequest;
import com.example.transactionservice.dto.TransactionResponse;
import com.example.transactionservice.entity.Transaction;
import com.example.transactionservice.entity.TransactionStatus;
import com.example.transactionservice.entity.TransactionType;
import com.example.transactionservice.repository.TransactionRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WebClient webClient;

    @Value("${account-service.url:http://account-service:8082}")
    private String accountServiceUrl;


    @Transactional
    public TransactionResponse processTransaction(TransactionRequest request, String userIdHeader) {
        log.info("Processing transaction: accountId={}, type={}, amount={}",
                request.getAccountId(), request.getType(), request.getAmount());

        // Validate request
        validateTransactionRequest(request);

        // 1. Get current account balance (Account Service will verify ownership via header)
        AccountBalanceResponse account = getAccountBalance(request.getAccountId(), userIdHeader);

        // 2. Calculate new balance
        BigDecimal newBalance = calculateNewBalance(account.getBalance(), request);

        // 3. Create transaction record
        Transaction transaction = Transaction.builder()
                .accountId(request.getAccountId())
                .type(request.getType())
                .amount(request.getAmount())
                .description(request.getDescription())
                .balanceAfter(newBalance)
                .status(TransactionStatus.PENDING)
                .referenceId(generateReferenceId())
                .targetAccountId(request.getTargetAccountId())
                .build();

        transaction = transactionRepository.save(transaction);

        try {
            // 4. Update balance in Account Service (header forwarded)
            BigDecimal updatedBalance = updateAccountBalance(request.getAccountId(), newBalance, userIdHeader);

            // 5. If transfer, update target account balance (also with header)
            if (request.getType() == TransactionType.TRANSFER && request.getTargetAccountId() != null) {
                AccountBalanceResponse targetAccount = getAccountBalance(request.getTargetAccountId(), userIdHeader);
                BigDecimal targetNewBalance = targetAccount.getBalance().add(request.getAmount());
                updateAccountBalance(request.getTargetAccountId(), targetNewBalance, userIdHeader);
            }

            // 6. Mark as COMPLETED
            transaction.setBalanceAfter(updatedBalance);
            transaction.setStatus(TransactionStatus.COMPLETED);
            transaction.setErrorMessage(null);
            transactionRepository.save(transaction);

            log.info("Transaction completed successfully: {}", transaction.getReferenceId());

            return mapToResponse(transaction);

        } catch (Exception e) {
            log.error("Transaction failed: {}", e.getMessage());
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setErrorMessage(e.getMessage());
            transactionRepository.save(transaction);
            throw new RuntimeException("Transaction failed: " + e.getMessage());
        }
    }

    public TransactionResponse getTransactionById(Long id, String userIdHeader) {
        log.info("Fetching transaction by id: {}", id);

        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Transaction not found with id: " + id));

        // Optional: Verify ownership via Account Service
        if (userIdHeader != null) {
            try {
                getAccountBalance(transaction.getAccountId(), userIdHeader);
            } catch (Exception e) {
                log.error("User {} does not own transaction {}", userIdHeader, id);
                throw new RuntimeException("Access denied to this transaction");
            }
        }

        return mapToResponse(transaction);
    }

    public List<TransactionResponse> getTransactionsByAccountId(Long accountId, String userIdHeader) {
        log.info("Fetching transactions for account: {}", accountId);

        // Verify ownership via Account Service
        getAccountBalance(accountId, userIdHeader);

        List<Transaction> transactions = transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
        if (transactions.isEmpty()) {
            throw new RuntimeException("No transactions found for account: " + accountId);
        }
        return transactions.stream().map(this::mapToResponse).toList();
    }

    public List<TransactionResponse> getTransactionsByType(TransactionType type, String userIdHeader) {
        log.info("Fetching transactions by type: {}", type);

        List<Transaction> transactions = transactionRepository.findByTypeOrderByCreatedAtDesc(type);
        if (transactions.isEmpty()) {
            throw new RuntimeException("No transactions found for type: " + type);
        }
        return transactions.stream().map(this::mapToResponse).toList();
    }

    public List<TransactionResponse> getTransactionsByAccountIdAndStatus(
            Long accountId, TransactionStatus status, String userIdHeader) {
        log.info("Fetching transactions for account: {}, status: {}", accountId, status);

        // Verify ownership via Account Service
        getAccountBalance(accountId, userIdHeader);

        List<Transaction> transactions = transactionRepository
                .findByAccountIdAndStatusOrderByCreatedAtDesc(accountId, status);
        if (transactions.isEmpty()) {
            throw new RuntimeException("No transactions found for account: " + accountId + " with status: " + status);
        }
        return transactions.stream().map(this::mapToResponse).toList();
    }

    public List<TransactionResponse> getTransactionsByAccountIdAndType(
            Long accountId, TransactionType type, String userIdHeader) {
        log.info("Fetching transactions for account: {}, type: {}", accountId, type);

        // Verify ownership via Account Service
        getAccountBalance(accountId, userIdHeader);

        List<Transaction> transactions = transactionRepository
                .findByAccountIdAndTypeOrderByCreatedAtDesc(accountId, type);
        if (transactions.isEmpty()) {
            throw new RuntimeException("No transactions found for account: " + accountId + " with type: " + type);
        }
        return transactions.stream().map(this::mapToResponse).toList();
    }

    public List<TransactionResponse> getTransactionsByAccountIdAndStatusAndType(
            Long accountId, TransactionStatus status, TransactionType type, String userIdHeader) {
        log.info("Fetching transactions for account: {}, status: {}, type: {}", accountId, status, type);

        // Verify ownership via Account Service
        getAccountBalance(accountId, userIdHeader);

        List<Transaction> transactions = transactionRepository
                .findByAccountIdAndStatusAndTypeOrderByCreatedAtDesc(accountId, status, type);
        if (transactions.isEmpty()) {
            throw new RuntimeException("No transactions found for account: " + accountId
                    + " with status: " + status + " and type: " + type);
        }
        return transactions.stream().map(this::mapToResponse).toList();
    }

    // -------------------------------------------------------------------------
    // Private Helper Methods
    // -------------------------------------------------------------------------

    private void validateTransactionRequest(TransactionRequest request) {
        if (request.getType() == TransactionType.TRANSFER) {
            if (request.getTargetAccountId() == null) {
                throw new RuntimeException("Target account ID is required for transfers");
            }
            if (request.getTargetAccountId().equals(request.getAccountId())) {
                throw new RuntimeException("Cannot transfer to the same account");
            }
        }

        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount must be greater than zero");
        }
    }

    private AccountBalanceResponse getAccountBalance(Long accountId, String userIdHeader) {
        log.info("Getting account balance from Account Service: {}", accountId);
        String url = accountServiceUrl + "/api/accounts/" + accountId;
        log.debug("Calling URL: {}", url);
        log.debug("X-User-Id header: {}", userIdHeader);

        try {
            ApiResponse<AccountBalanceResponse> response = webClient.get()
                    .uri(url)
                    .header("X-User-Id", userIdHeader != null ? userIdHeader : "")
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<ApiResponse<AccountBalanceResponse>>() {})
                    .block();

            if (response == null) {
                throw new RuntimeException("Received null response from Account Service");
            }

            if (!response.isSuccess()) {
                throw new RuntimeException("Account Service returned error: " + response.getMessage());
            }

            if (response.getData() == null) {
                throw new RuntimeException("Account not found with id: " + accountId);
            }

            return response.getData();

        } catch (Exception e) {
            log.error("Error calling Account Service: {}", e.getMessage());
            throw new RuntimeException("Account Service unavailable: " + e.getMessage());
        }
    }

    private BigDecimal updateAccountBalance(Long accountId, BigDecimal newBalance, String userIdHeader) {
        log.info("Updating account balance in Account Service: {}, new balance: {}", accountId, newBalance);

        // do this change: fix redundant  AccountBalanceResponse current = getAccountBalance(accountId, userIdHeader);

        try {
            // Get current balance to compute difference
            AccountBalanceResponse current = getAccountBalance(accountId, userIdHeader);
            BigDecimal difference = newBalance.subtract(current.getBalance());

            String url = accountServiceUrl + "/api/accounts/" + accountId + "/balance?amount=" + difference;
            log.debug("Calling URL: {}", url);
            log.debug("X-User-Id header: {}", userIdHeader);

            ApiResponse<BigDecimal> response = webClient.patch()
                    .uri(url)
                    .header("X-User-Id", userIdHeader != null ? userIdHeader : "")
                    .contentType(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<ApiResponse<BigDecimal>>() {})
                    .block();

            if (response == null) {
                throw new RuntimeException("Received null response from Account Service");
            }

            if (!response.isSuccess()) {
                throw new RuntimeException("Account Service returned error: " + response.getMessage());
            }

            if (response.getData() == null) {
                throw new RuntimeException("Failed to update balance for account: " + accountId);
            }

            log.info("Balance updated successfully. New balance: {}", response.getData());
            return response.getData();

        } catch (Exception e) {
            log.error("Error calling Account Service to update balance: {}", e.getMessage());
            throw new RuntimeException("Failed to update balance: " + e.getMessage());
        }
    }

    private BigDecimal calculateNewBalance(BigDecimal currentBalance, TransactionRequest request) {
        return switch (request.getType()) {
            case DEPOSIT -> currentBalance.add(request.getAmount());
            case WITHDRAWAL -> {
                if (currentBalance.compareTo(request.getAmount()) < 0) {
                    throw new RuntimeException("Insufficient balance. Current balance: " + currentBalance
                            + ", Requested withdrawal: " + request.getAmount());
                }
                yield currentBalance.subtract(request.getAmount());
            }
            case TRANSFER -> {
                if (currentBalance.compareTo(request.getAmount()) < 0) {
                    throw new RuntimeException("Insufficient balance for transfer. Current balance: " + currentBalance
                            + ", Requested transfer: " + request.getAmount());
                }
                yield currentBalance.subtract(request.getAmount());
            }
        };
    }

    private String generateReferenceId() {
        return "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private TransactionResponse mapToResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .accountId(transaction.getAccountId())
                .type(transaction.getType())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .balanceAfter(transaction.getBalanceAfter())
                .status(transaction.getStatus())
                .referenceId(transaction.getReferenceId())
                .createdAt(transaction.getCreatedAt())
                .errorMessage(transaction.getErrorMessage())
                .targetAccountId(transaction.getTargetAccountId())
                .build();
    }
}