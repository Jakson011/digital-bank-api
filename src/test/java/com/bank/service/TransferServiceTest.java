package com.bank.service;

import com.bank.controller.dto.TransferMoneyDto;
import com.bank.entity.Transfer;
import com.bank.entity.Wallet;
import com.bank.exception.TransferException;
import com.bank.exception.WalletNotFoundException;
import com.bank.notification.TransferCompletedEvent;
import com.bank.repository.TransferRepository;
import com.bank.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TransferService transferService;

    private Wallet sender;
    private Wallet receiver;

    @BeforeEach
    void setUp() {
        sender = wallet(new BigDecimal("100.00"));
        receiver = wallet(new BigDecimal("20.00"));

        lenient().when(walletRepository.findAllByWalletIdsForUpdate(anyCollection()))
                .thenReturn(List.of(sender, receiver));

        lenient().when(transferRepository.save(any(Transfer.class)))
                .thenAnswer(invocation -> {
                    Transfer transfer = invocation.getArgument(0);
                    transfer.setTransferId(UUID.randomUUID());
                    return transfer;
                });
    }

    @Test
    void shouldTransferMoneyWhenAccountsAndBalanceAreValid() {
        var request = new TransferMoneyDto(
                sender.getWalletId(),
                new BigDecimal("30.00"),
                receiver.getWalletId()
        );

        transferService.transferMoney(request);

        assertEquals(new BigDecimal("70.00"), sender.getBalance());
        assertEquals(new BigDecimal("50.00"), receiver.getBalance());
        verify(transferRepository).save(any(Transfer.class));
        verify(eventPublisher).publishEvent(any(TransferCompletedEvent.class));
    }

    @Test
    void shouldRejectTransferWhenBalanceIsInsufficient() {
        var request = new TransferMoneyDto(
                sender.getWalletId(),
                new BigDecimal("150.00"),
                receiver.getWalletId()
        );

        assertThrows(TransferException.class, () -> transferService.transferMoney(request));

        assertEquals(new BigDecimal("100.00"), sender.getBalance());
        assertEquals(new BigDecimal("20.00"), receiver.getBalance());
        verify(transferRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void shouldRejectTransferBetweenSameAccount() {
        var request = new TransferMoneyDto(
                sender.getWalletId(),
                new BigDecimal("10.00"),
                sender.getWalletId()
        );

        assertThrows(TransferException.class, () -> transferService.transferMoney(request));

        verify(walletRepository, never()).findAllByWalletIdsForUpdate(anyCollection());
        verify(transferRepository, never()).save(any());
    }

    @Test
    void shouldRejectTransferWhenSourceAccountDoesNotExist() {
        when(walletRepository.findAllByWalletIdsForUpdate(anyCollection()))
                .thenReturn(List.of(receiver));

        var request = new TransferMoneyDto(
                UUID.randomUUID(),
                new BigDecimal("10.00"),
                receiver.getWalletId()
        );

        assertThrows(WalletNotFoundException.class, () -> transferService.transferMoney(request));
        verify(transferRepository, never()).save(any());
    }

    private Wallet wallet(BigDecimal balance) {
        Wallet wallet = new Wallet();
        wallet.setWalletId(UUID.randomUUID());
        wallet.setBalance(balance);
        wallet.setName("Test Customer");
        return wallet;
    }
}
