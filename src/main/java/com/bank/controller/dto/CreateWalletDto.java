package com.bank.controller.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.br.CPF;

import java.math.BigDecimal;

public record CreateWalletDto(
        @CPF @NotBlank String cpf,
        @Email @NotBlank String email,
        @NotBlank String name,
        @DecimalMin(value = "0.00") @Digits(integer = 15, fraction = 2) BigDecimal initialBalance
) {
}
