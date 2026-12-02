package com.bank.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record WithdrawalResponseDto(
        UUID id,
        UUID walletId,
        BigDecimal amount,
        String type,
        String status,
        LocalDateTime createdAt
) {
}
