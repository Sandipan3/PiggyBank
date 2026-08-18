package com.example.transactionservice.repository;

import com.example.transactionservice.entity.Transaction;
import com.example.transactionservice.entity.TransactionStatus;
import com.example.transactionservice.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction,Long> {

    List<Transaction> findByAccountIdOrderByCreatedAtDesc(Long accountId);
    List<Transaction> findByTypeOrderByCreatedAtDesc(TransactionType type);

    List<Transaction> findByAccountIdAndStatusAndTypeOrderByCreatedAtDesc(Long accountId,TransactionStatus status,TransactionType type);
    List<Transaction> findByAccountIdAndStatusOrderByCreatedAtDesc(Long accountId, TransactionStatus status);
    List<Transaction> findByAccountIdAndTypeOrderByCreatedAtDesc(Long accountId, TransactionType type);
}
