package com.atm.management.repository;

import com.atm.management.entity.BankTransaction;
import com.atm.management.entity.TransactionStatus;
import com.atm.management.entity.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface TransactionRepository extends JpaRepository<BankTransaction, Long> {

    @Query("select transaction from BankTransaction transaction "
            + "where transaction.account.id = :accountId "
            + "and (:type is null or transaction.type = :type) "
            + "and (:fromDate is null or transaction.transactionDate >= :fromDate) "
            + "and (:toDate is null or transaction.transactionDate < :toDate)")
    Page<BankTransaction> searchByAccount(
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable);

    Page<BankTransaction> findAllBy(Pageable pageable);

    @Query("select coalesce(sum(transaction.amount), 0) from BankTransaction transaction "
            + "where transaction.account.id = :accountId and transaction.type = :type "
            + "and transaction.status = :status and transaction.transactionDate >= :fromDate "
            + "and transaction.transactionDate < :toDate")
    BigDecimal sumAmountForAccountAndTypeBetween(
            @Param("accountId") Long accountId,
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);

    @Query("select coalesce(sum(transaction.amount), 0) from BankTransaction transaction "
            + "where transaction.type = :type and transaction.status = :status")
    BigDecimal sumAmountByTypeAndStatus(
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status);
}