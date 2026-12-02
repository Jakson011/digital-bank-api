package com.bank.notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record TransferCompletedEvent(
        UUID transferId,
        UUID senderWalletId,
        UUID receiverWalletId,
        BigDecimal amount,
        LocalDateTime completedAt
) {
}
