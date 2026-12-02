package com.bank.repository;

import com.bank.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {
    boolean existsBySender_WalletIdOrReceiver_WalletId(UUID senderWalletId, UUID receiverWalletId);
}
