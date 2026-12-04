package com.bank.repository.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public interface StatementView {
    UUID getStatementId();
    String getType();
    BigDecimal getStatementValue();
    UUID getWalletReceiver();
    UUID getWalletSender();
    String getWalletReceiverName();
    String getWalletSenderName();
    LocalDateTime getStatementDateTime();


}
