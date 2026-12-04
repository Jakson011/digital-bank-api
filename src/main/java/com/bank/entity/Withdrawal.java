package com.bank.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tb_withdrawals")
public class Withdrawal {

    @Id
    @Column(name = "withdrawal_id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID withdrawalId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Column(name = "withdrawal_value", nullable = false, precision = 19, scale = 2)
    private BigDecimal withdrawalValue;

    @Column(name = "withdrawal_date_time", nullable = false)
    private LocalDateTime withdrawalDateTime;

    public UUID getWithdrawalId() {
        return withdrawalId;
    }

    public void setWithdrawalId(UUID withdrawalId) {
        this.withdrawalId = withdrawalId;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public void setWallet(Wallet wallet) {
        this.wallet = wallet;
    }

    public BigDecimal getWithdrawalValue() {
        return withdrawalValue;
    }

    public void setWithdrawalValue(BigDecimal withdrawalValue) {
        this.withdrawalValue = withdrawalValue;
    }

    public LocalDateTime getWithdrawalDateTime() {
        return withdrawalDateTime;
    }

    public void setWithdrawalDateTime(LocalDateTime withdrawalDateTime) {
        this.withdrawalDateTime = withdrawalDateTime;
    }
}
