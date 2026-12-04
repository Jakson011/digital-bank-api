package com.bank.service;

import com.bank.controller.dto.*;
import com.bank.controller.enums.StatementOperation;
import com.bank.entity.Deposit;
import com.bank.entity.Wallet;
import com.bank.entity.Withdrawal;
import com.bank.exception.DeleteWalletException;
import com.bank.exception.WalletDataAlreadyExistsException;
import com.bank.exception.WalletNotFoundException;
import com.bank.exception.WithdrawalException;
import com.bank.repository.DepositRepository;
import com.bank.repository.TransferRepository;
import com.bank.repository.WalletRepository;
import com.bank.repository.WithdrawalRepository;
import com.bank.repository.dto.StatementView;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final DepositRepository depositRepository;
    private final TransferRepository transferRepository;
    private final WithdrawalRepository withdrawalRepository;

    public WalletService(WalletRepository walletRepository,
                         DepositRepository depositRepository,
                         TransferRepository transferRepository,
                         WithdrawalRepository withdrawalRepository) {
        this.walletRepository = walletRepository;
        this.depositRepository = depositRepository;
        this.transferRepository = transferRepository;
        this.withdrawalRepository = withdrawalRepository;
    }

    public Wallet createWallet(CreateWalletDto createWalletDto) {

        var walletDb = walletRepository.findByCpfOrEmail(createWalletDto.cpf(), createWalletDto.email());

        if (walletDb.isPresent()) {
            throw new WalletDataAlreadyExistsException("cpf ou email already exists");
        }

        var wallet = new Wallet();
        wallet.setBalance(createWalletDto.initialBalance() == null
                ? BigDecimal.ZERO
                : createWalletDto.initialBalance());
        wallet.setName(createWalletDto.name());
        wallet.setCpf(createWalletDto.cpf());
        wallet.setEmail(createWalletDto.email());

        return walletRepository.save(wallet);
    }

    public WalletDto getWallet(UUID walletId) {
        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));

        return new WalletDto(
                wallet.getWalletId(),
                wallet.getCpf(),
                wallet.getName(),
                wallet.getEmail(),
                wallet.getBalance()
        );
    }

    public boolean deleteWallet(UUID walletId) {

        var wallet = walletRepository.findById(walletId);
        if (wallet.isPresent()) {

            if (wallet.get().getBalance().compareTo(BigDecimal.ZERO) != 0) {
                throw new DeleteWalletException(
                        "the balance is not zero, The current amount is $" + wallet.get().getBalance()
                );
            }

            if (depositRepository.existsByWallet_WalletId(walletId)
                    || transferRepository.existsBySender_WalletIdOrReceiver_WalletId(walletId, walletId)
                    || withdrawalRepository.existsByWallet_WalletId(walletId)) {
                throw new DeleteWalletException(
                        "the account has financial history and cannot be physically deleted"
                );
            }

            walletRepository.deleteById(walletId);
        }

        return wallet.isPresent();
    }

    @Transactional
    public void depositMoney(UUID walletId,
                             DepositMoneyDto depositMoneyDto,
                             String ipAddress) {

        var wallet = walletRepository.findById(walletId).
                orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));


        var deposit = new Deposit();
        deposit.setWallet(wallet);
        deposit.setDepositValue(depositMoneyDto.value());
        deposit.setDepositDateTime(LocalDateTime.now());
        deposit.setIpAddrress(ipAddress);

        depositRepository.save(deposit);

        wallet.setBalance(wallet.getBalance().add(depositMoneyDto.value()));

        walletRepository.save(wallet);

    }

    @Transactional
    public WithdrawalResponseDto withdraw(UUID walletId, WithdrawMoneyDto request) {
        var wallet = walletRepository.findAllByWalletIdsForUpdate(List.of(walletId)).stream()
                .findFirst()
                .orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));

        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new WithdrawalException("withdrawal amount must be greater than zero");
        }
        if (wallet.getBalance().compareTo(request.amount()) < 0) {
            throw new WithdrawalException("insufficient balance. current balance is " + wallet.getBalance());
        }

        wallet.setBalance(wallet.getBalance().subtract(request.amount()));

        var withdrawal = new Withdrawal();
        withdrawal.setWallet(wallet);
        withdrawal.setWithdrawalValue(request.amount());
        withdrawal.setWithdrawalDateTime(LocalDateTime.now());
        var saved = withdrawalRepository.save(withdrawal);

        return new WithdrawalResponseDto(
                saved.getWithdrawalId(),
                wallet.getWalletId(),
                saved.getWithdrawalValue(),
                "WITHDRAWAL",
                "COMPLETED",
                saved.getWithdrawalDateTime()
        );
    }

    public StatementDto getStatements (UUID walletId, Integer page, Integer pageSize) {

        if (page == null || page < 0) {
            throw new IllegalArgumentException("page must be zero or greater");
        }
        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            throw new IllegalArgumentException("pageSize must be between 1 and 100");
        }

        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("there is no wallet with this id"));

        var pageRequest = PageRequest.of(page, pageSize);

        var statements = walletRepository.findStatement(walletId, pageRequest)
                .map(view -> mapToDto(walletId, view));

        return new StatementDto(
                new WalletDto(wallet.getWalletId(), wallet.getCpf(), wallet.getName(), wallet.getEmail(), wallet.getBalance()),
                statements.getContent(),
                new PaginationDto(statements.getNumber(), statements.getSize(), statements.getTotalElements(), statements.getTotalPages())


        );

    }

    private StatementItemDto mapToDto(UUID walletId, StatementView view) {

        return switch (view.getType().toUpperCase()) {

            case "DEPOSIT" -> mapToDeposit(view);

            case "WITHDRAWAL" -> mapToWithdrawal(view);

            case "TRANSFER" -> {
                if (walletId.equals(view.getWalletSender())) {
                    yield mapWhenTransferSent(view);
                }

                if (walletId.equals(view.getWalletReceiver())) {
                    yield mapWhenTransferReceived(view);
                }

                throw new IllegalStateException(
                        "Transfer does not belong to wallet " + walletId
                );
            }

            default -> throw new IllegalStateException(
                    "Invalid statement type: " + view.getType()
            );
        };
    }

    private StatementItemDto mapWhenTransferReceived(StatementView view) {

        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "Transferência recebida",
                view.getStatementValue(),
                view.getWalletSenderName(),
                view.getWalletReceiverName(),
                view.getStatementDateTime(),
                StatementOperation.CREDIT
        );
    }

    private StatementItemDto mapWhenTransferSent(StatementView view) {

        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "Transferência enviada",
                view.getStatementValue(),
                view.getWalletReceiverName(),
                view.getWalletSenderName(),
                view.getStatementDateTime(),
                StatementOperation.DEBIT
        );
    }

    private StatementItemDto mapToDeposit(StatementView view) {

        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "Depósito em conta",
                view.getStatementValue(),
                null,
                null,
                view.getStatementDateTime(),
                StatementOperation.CREDIT
        );
    }

    private StatementItemDto mapToWithdrawal(StatementView view) {

        return new StatementItemDto(
                view.getStatementId(),
                view.getType(),
                "Saque em conta",
                view.getStatementValue(),
                null,
                null,
                view.getStatementDateTime(),
                StatementOperation.DEBIT
        );
    }


}
