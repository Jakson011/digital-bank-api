package com.bank.controller.dto;

import com.bank.controller.enums.StatementOperation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record StatementItemDto(UUID statementId,
                               String type,
                               String literal,
                               BigDecimal value,
                               String walletReceiverName,
                               String walletSenderName,
                               LocalDateTime dateTime,
                               StatementOperation operation) {
}
