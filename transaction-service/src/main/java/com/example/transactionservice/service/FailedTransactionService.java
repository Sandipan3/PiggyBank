package com.example.transactionservice.service;

import com.example.transactionservice.entity.Transaction;
import com.example.transactionservice.entity.TransactionStatus;
import com.example.transactionservice.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FailedTransactionService {

    private final TransactionRepository transactionRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveFailedTransaction(
            Long transactionId,
            String errorMessage
    ) {

        try {

            Transaction transaction =
                    transactionRepository.findById(transactionId)
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Transaction not found: "
                                                    + transactionId
                                    )
                            );

            transaction.setStatus(
                    TransactionStatus.FAILED
            );

            transaction.setErrorMessage(
                    errorMessage
            );

            transactionRepository.save(transaction);

            log.info(
                    "Failed transaction {} saved with error: {}",
                    transactionId,
                    errorMessage
            );

        } catch (Exception e) {

            /*
             * We don't want an exception while recording the failure
             * to hide the original transaction failure.
             */

            log.error(
                    "Could not save failed transaction {}: {}",
                    transactionId,
                    e.getMessage(),
                    e
            );
        }
    }
}