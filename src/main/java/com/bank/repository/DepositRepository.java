package com.bank.repository;

import com.bank.entity.Deposit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DepositRepository extends JpaRepository<Deposit, UUID> {
    boolean existsByWallet_WalletId(UUID walletId);
}
