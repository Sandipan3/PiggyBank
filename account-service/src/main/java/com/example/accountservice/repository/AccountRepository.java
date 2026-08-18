package com.example.accountservice.repository;

import com.example.accountservice.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account,Long> {

    Optional<Account> findByAccountNumber(String accountNumber);
    List<Account> findByUserId(Long userId);
    List<Account> findByUserIdAndActiveTrue(Long userId);
    boolean existsByAccountNumber(String accountNumber);
    boolean existsByUserIdAndAccountNumber(Long userId , String accountNumber);
}
