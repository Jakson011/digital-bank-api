package com.bank.service;

import com.bank.controller.dto.TransferMoneyDto;
import com.bank.entity.Transfer;
import com.bank.entity.Wallet;
import com.bank.exception.TransferException;
import com.bank.exception.WalletNotFoundException;
import com.bank.notification.TransferCompletedEvent;
import com.bank.repository.TransferRepository;
import com.bank.repository.WalletRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final WalletRepository walletRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TransferService(TransferRepository transferRepository,
                           WalletRepository walletRepository,
                           ApplicationEventPublisher eventPublisher) {
        this.transferRepository = transferRepository;
        this.walletRepository = walletRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void transferMoney(TransferMoneyDto request) {
        if (request.sender().equals(request.receiver())) {
            throw new TransferException("source and destination accounts must be different");
        }

        // Bloqueia as duas contas em ordem deterministica para evitar
        // atualizacoes concorrentes sobre os mesmos saldos.
        List<Wallet> wallets = walletRepository.findAllByWalletIdsForUpdate(
                List.of(request.sender(), request.receiver())
        );

        Map<UUID, Wallet> walletsById = wallets.stream()
                .collect(Collectors.toMap(Wallet::getWalletId, wallet -> wallet));

        Wallet sender = walletsById.get(request.sender());
        Wallet receiver = walletsById.get(request.receiver());

        if (sender == null) {
            throw new WalletNotFoundException("source account does not exist");
        }
        if (receiver == null) {
            throw new WalletNotFoundException("destination account does not exist");
        }

        if (request.value() == null || request.value().signum() <= 0) {
            throw new TransferException("transfer amount must be greater than zero");
        }

        if (sender.getBalance().compareTo(request.value()) < 0) {
            throw new TransferException("insufficient balance. current balance is " + sender.getBalance());
        }

        sender.setBalance(sender.getBalance().subtract(request.value()));
        receiver.setBalance(receiver.getBalance().add(request.value()));

        // As entidades estao gerenciadas pelo contexto JPA; dirty checking
        // persiste os dois saldos no mesmo commit.
        Transfer transfer = new Transfer();
        transfer.setSender(sender);
        transfer.setReceiver(receiver);
        transfer.setTransferValue(request.value());
        transfer.setTransferDateTime(LocalDateTime.now());

        Transfer savedTransfer = transferRepository.save(transfer);

        eventPublisher.publishEvent(new TransferCompletedEvent(
                savedTransfer.getTransferId(),
                sender.getWalletId(),
                receiver.getWalletId(),
                request.value(),
                savedTransfer.getTransferDateTime()
        ));
    }
}
