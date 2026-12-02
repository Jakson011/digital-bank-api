package com.bank.repository;

import com.bank.entity.Withdrawal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WithdrawalRepository extends JpaRepository<Withdrawal, UUID> {
    boolean existsByWallet_WalletId(UUID walletId);
}
