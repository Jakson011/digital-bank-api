package com.bank.service;

import com.bank.controller.dto.CreateWalletDto;
import com.bank.controller.dto.DepositMoneyDto;
import com.bank.controller.dto.WithdrawMoneyDto;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private DepositRepository depositRepository;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private WithdrawalRepository withdrawalRepository;

    @InjectMocks
    private WalletService walletService;

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet();
        wallet.setWalletId(UUID.randomUUID());
        wallet.setName("Maikon");
        wallet.setCpf("12345678900");
        wallet.setEmail("maikon@email.com");
        wallet.setBalance(new BigDecimal("100.00"));
    }

    // =====================================================
    // CREATE WALLET
    // =====================================================

    @Test
    void shouldCreateWalletSuccessfully() {
        var request = new CreateWalletDto(
                "Maikon",
                "12345678900",
                "maikon@email.com",
                new BigDecimal("200.00")
        );

        when(walletRepository.findByCpfOrEmail(
                request.cpf(), request.email()
        )).thenReturn(Optional.empty());

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = walletService.createWallet(request);

        assertNotNull(response);
        assertEquals(request.name(), response.getName());
        assertEquals(request.cpf(), response.getCpf());
        assertEquals(request.email(), response.getEmail());
        assertEquals(request.initialBalance(), response.getBalance());

        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void shouldCreateWalletWithZeroBalanceWhenInitialBalanceIsNull() {
        var request = new CreateWalletDto(
                "Maikon",
                "12345678900",
                "maikon@email.com",
                null
        );

        when(walletRepository.findByCpfOrEmail(
                request.cpf(), request.email()
        )).thenReturn(Optional.empty());

        when(walletRepository.save(any(Wallet.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = walletService.createWallet(request);

        assertEquals(BigDecimal.ZERO, response.getBalance());

        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void shouldRejectWalletWhenCpfOrEmailAlreadyExists() {
        var request = new CreateWalletDto(
                "Maikon",
                "12345678900",
                "maikon@email.com",
                BigDecimal.ZERO
        );

        when(walletRepository.findByCpfOrEmail(
                request.cpf(), request.email()
        )).thenReturn(Optional.of(wallet));

        assertThrows(
                WalletDataAlreadyExistsException.class,
                () -> walletService.createWallet(request)
        );

        verify(walletRepository, never()).save(any());
    }

    // =====================================================
    // GET WALLET
    // =====================================================

    @Test
    void shouldReturnWalletSuccessfully() {
        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        var response = walletService.getWallet(wallet.getWalletId());

        assertNotNull(response);
        assertEquals(wallet.getWalletId(), response.walletId());
        assertEquals(wallet.getCpf(), response.cpf());
        assertEquals(wallet.getName(), response.name());
        assertEquals(wallet.getEmail(), response.email());
        assertEquals(wallet.getBalance(), response.balance());
    }

    @Test
    void shouldThrowExceptionWhenWalletDoesNotExist() {
        var walletId = UUID.randomUUID();

        when(walletRepository.findById(walletId))
                .thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.getWallet(walletId)
        );
    }

    // =====================================================
    // DELETE WALLET
    // =====================================================

    @Test
    void shouldDeleteWalletSuccessfully() {
        wallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(depositRepository.existsByWallet_WalletId(any()))
                .thenReturn(false);

        when(transferRepository.existsBySender_WalletIdOrReceiver_WalletId(
                any(), any()
        )).thenReturn(false);

        when(withdrawalRepository.existsByWallet_WalletId(any()))
                .thenReturn(false);

        var response = walletService.deleteWallet(wallet.getWalletId());

        assertTrue(response);

        verify(walletRepository).deleteById(wallet.getWalletId());
    }

    @Test
    void shouldReturnFalseWhenWalletDoesNotExistForDeletion() {
        var walletId = UUID.randomUUID();

        when(walletRepository.findById(walletId))
                .thenReturn(Optional.empty());

        var response = walletService.deleteWallet(walletId);

        assertFalse(response);

        verify(walletRepository, never()).deleteById(any());
    }

    @Test
    void shouldRejectDeletionWhenWalletHasBalance() {
        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        assertThrows(
                DeleteWalletException.class,
                () -> walletService.deleteWallet(wallet.getWalletId())
        );

        verify(depositRepository, never())
                .existsByWallet_WalletId(any());

        verify(walletRepository, never()).deleteById(any());
    }

    @Test
    void shouldRejectDeletionWhenWalletHasDepositHistory() {
        wallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(depositRepository.existsByWallet_WalletId(any()))
                .thenReturn(true);

        assertThrows(
                DeleteWalletException.class,
                () -> walletService.deleteWallet(wallet.getWalletId())
        );

        verify(walletRepository, never()).deleteById(any());
    }

    @Test
    void shouldRejectDeletionWhenWalletHasTransferHistory() {
        wallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(depositRepository.existsByWallet_WalletId(any()))
                .thenReturn(false);

        when(transferRepository.existsBySender_WalletIdOrReceiver_WalletId(
                any(), any()
        )).thenReturn(true);

        assertThrows(
                DeleteWalletException.class,
                () -> walletService.deleteWallet(wallet.getWalletId())
        );

        verify(walletRepository, never()).deleteById(any());
    }

    @Test
    void shouldRejectDeletionWhenWalletHasWithdrawalHistory() {
        wallet.setBalance(BigDecimal.ZERO);

        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(depositRepository.existsByWallet_WalletId(any()))
                .thenReturn(false);

        when(transferRepository.existsBySender_WalletIdOrReceiver_WalletId(
                any(), any()
        )).thenReturn(false);

        when(withdrawalRepository.existsByWallet_WalletId(any()))
                .thenReturn(true);

        assertThrows(
                DeleteWalletException.class,
                () -> walletService.deleteWallet(wallet.getWalletId())
        );

        verify(walletRepository, never()).deleteById(any());
    }

    // =====================================================
    // DEPOSIT
    // =====================================================

    @Test
    void shouldDepositMoneySuccessfully() {
        var amount = new BigDecimal("50.00");

        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        walletService.depositMoney(
                wallet.getWalletId(),
                new DepositMoneyDto(amount),
                "127.0.0.1"
        );

        assertEquals(
                new BigDecimal("150.00"),
                wallet.getBalance()
        );

        ArgumentCaptor<Deposit> captor =
                ArgumentCaptor.forClass(Deposit.class);

        verify(depositRepository).save(captor.capture());

        var savedDeposit = captor.getValue();

        assertEquals(wallet, savedDeposit.getWallet());
        assertEquals(amount, savedDeposit.getDepositValue());
        assertEquals("127.0.0.1", savedDeposit.getIpAddrress());
        assertNotNull(savedDeposit.getDepositDateTime());

        verify(walletRepository).save(wallet);
    }

    @Test
    void shouldRejectDepositWhenWalletDoesNotExist() {
        var walletId = UUID.randomUUID();

        when(walletRepository.findById(walletId))
                .thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.depositMoney(
                        walletId,
                        new DepositMoneyDto(new BigDecimal("50.00")),
                        "127.0.0.1"
                )
        );

        verify(depositRepository, never()).save(any());
        verify(walletRepository, never()).save(any());
    }

    // =====================================================
    // WITHDRAWAL
    // =====================================================

    @Test
    void shouldWithdrawWhenBalanceIsSufficient() {
        var amount = new BigDecimal("35.00");

        when(walletRepository.findAllByWalletIdsForUpdate(
                eq(List.of(wallet.getWalletId()))
        )).thenReturn(List.of(wallet));

        when(withdrawalRepository.save(any(Withdrawal.class)))
                .thenAnswer(invocation -> {
                    Withdrawal withdrawal = invocation.getArgument(0);
                    withdrawal.setWithdrawalId(UUID.randomUUID());
                    return withdrawal;
                });

        var response = walletService.withdraw(
                wallet.getWalletId(),
                new WithdrawMoneyDto(amount)
        );

        assertEquals(new BigDecimal("65.00"), wallet.getBalance());
        assertNotNull(response.id());
        assertEquals(wallet.getWalletId(), response.walletId());
        assertEquals(amount, response.amount());
        assertEquals("WITHDRAWAL", response.type());
        assertEquals("COMPLETED", response.status());
        assertNotNull(response.createdAt());

        ArgumentCaptor<Withdrawal> captor =
                ArgumentCaptor.forClass(Withdrawal.class);

        verify(withdrawalRepository).save(captor.capture());

        var savedWithdrawal = captor.getValue();

        assertEquals(wallet, savedWithdrawal.getWallet());
        assertEquals(amount, savedWithdrawal.getWithdrawalValue());
        assertNotNull(savedWithdrawal.getWithdrawalDateTime());
    }

    @Test
    void shouldRejectWithdrawalWhenBalanceIsInsufficient() {
        when(walletRepository.findAllByWalletIdsForUpdate(
                anyCollection()
        )).thenReturn(List.of(wallet));

        assertThrows(
                WithdrawalException.class,
                () -> walletService.withdraw(
                        wallet.getWalletId(),
                        new WithdrawMoneyDto(new BigDecimal("150.00"))
                )
        );

        assertEquals(new BigDecimal("100.00"), wallet.getBalance());

        verify(withdrawalRepository, never()).save(any());
    }

    @Test
    void shouldRejectWithdrawalWhenAmountIsZero() {
        assertInvalidAmount(BigDecimal.ZERO);
    }

    @Test
    void shouldRejectWithdrawalWhenAmountIsNegative() {
        assertInvalidAmount(new BigDecimal("-10.00"));
    }

    @Test
    void shouldRejectWithdrawalWhenAmountIsNull() {
        assertInvalidAmount(null);
    }

    @Test
    void shouldRejectWithdrawalWhenWalletDoesNotExist() {
        when(walletRepository.findAllByWalletIdsForUpdate(
                anyCollection()
        )).thenReturn(List.of());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.withdraw(
                        UUID.randomUUID(),
                        new WithdrawMoneyDto(new BigDecimal("10.00"))
                )
        );

        verify(withdrawalRepository, never()).save(any());
    }

    private void assertInvalidAmount(BigDecimal amount) {
        when(walletRepository.findAllByWalletIdsForUpdate(
                eq(List.of(wallet.getWalletId()))
        )).thenReturn(List.of(wallet));

        assertThrows(
                WithdrawalException.class,
                () -> walletService.withdraw(
                        wallet.getWalletId(),
                        new WithdrawMoneyDto(amount)
                )
        );

        assertEquals(new BigDecimal("100.00"), wallet.getBalance());

        verify(withdrawalRepository, never()).save(any());
    }

    // =====================================================
    // STATEMENTS
    // =====================================================

    @Test
    void shouldRejectStatementsWhenPageIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.getStatements(
                        wallet.getWalletId(), null, 10
                )
        );

        verify(walletRepository, never()).findById(any());
    }

    @Test
    void shouldRejectStatementsWhenPageIsNegative() {
        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.getStatements(
                        wallet.getWalletId(), -1, 10
                )
        );

        verify(walletRepository, never()).findById(any());
    }

    @Test
    void shouldRejectStatementsWhenPageSizeIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.getStatements(
                        wallet.getWalletId(), 0, null
                )
        );
    }

    @Test
    void shouldRejectStatementsWhenPageSizeIsZero() {
        assertInvalidPageSize(0);
    }

    @Test
    void shouldRejectStatementsWhenPageSizeIsGreaterThan100() {
        assertInvalidPageSize(101);
    }

    private void assertInvalidPageSize(Integer pageSize) {
        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.getStatements(
                        wallet.getWalletId(), 0, pageSize
                )
        );

        verify(walletRepository, never()).findById(any());
    }

    @Test
    void shouldRejectStatementsWhenWalletDoesNotExist() {
        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.empty());

        assertThrows(
                WalletNotFoundException.class,
                () -> walletService.getStatements(
                        wallet.getWalletId(), 0, 10
                )
        );

        verify(walletRepository, never())
                .findStatement(any(), any());
    }

    @Test
    void shouldReturnEmptyStatementSuccessfully() {
        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.findStatement(
                eq(wallet.getWalletId()),
                any(PageRequest.class)
        )).thenReturn(Page.empty(PageRequest.of(0, 10)));

        var response = walletService.getStatements(
                wallet.getWalletId(), 0, 10
        );

        assertNotNull(response);
        assertNotNull(response.wallet());
        assertTrue(response.statementItemDtos().isEmpty());
        assertEquals(0, response.paginationDto().page());
        assertEquals(10, response.paginationDto().pageSize());
        assertEquals(0, response.paginationDto().totalElements());
    }

    @Test
    void shouldAcceptMaximumPageSize() {
        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.findStatement(
                eq(wallet.getWalletId()),
                any(PageRequest.class)
        )).thenReturn(Page.empty(PageRequest.of(0, 100)));

        var response = walletService.getStatements(
                wallet.getWalletId(), 0, 100
        );

        assertNotNull(response);
        assertEquals(100, response.paginationDto().pageSize());
    }

    @Test
    void shouldReturnStatementsWithTransferSentType() {

        var view = createStatementView("TRANSFER");

        when(view.getWalletSender())
                .thenReturn(wallet.getWalletId());

        when(view.getWalletReceiverName())
                .thenReturn("Carteira destinatária");

        when(view.getWalletSenderName())
                .thenReturn("Carteira de origem");

        shouldReturnStatement(view, StatementOperation.DEBIT);
    }

    @Test
    void shouldReturnStatementsWithTransferReceivedType() {

        var view = createStatementView("TRANSFER");

        when(view.getWalletSender())
                .thenReturn(UUID.randomUUID());

        when(view.getWalletReceiver())
                .thenReturn(wallet.getWalletId());

        when(view.getWalletReceiverName())
                .thenReturn("Carteira destinatária");

        when(view.getWalletSenderName())
                .thenReturn("Carteira de origem");

        shouldReturnStatement(view, StatementOperation.CREDIT);
    }

    @Test
    void shouldReturnStatementsWithDepositType() {

        var view = createStatementView("DEPOSIT");

        shouldReturnStatement(view, StatementOperation.CREDIT);
    }

    @Test
    void shouldReturnStatementsWithWithdrawalType() {

        var view = createStatementView("WITHDRAWAL");

        shouldReturnStatement(view, StatementOperation.DEBIT);
    }

    private StatementView createStatementView(String type) {

        var view = mock(StatementView.class);

        when(view.getType()).thenReturn(type);
        when(view.getStatementId()).thenReturn(UUID.randomUUID());
        when(view.getStatementValue()).thenReturn(BigDecimal.valueOf(100));
        when(view.getStatementDateTime()).thenReturn(LocalDateTime.now());

        return view;
    }

    private void shouldReturnStatement(
            StatementView view,
            StatementOperation expectedOperation
    ) {

        when(walletRepository.findById(wallet.getWalletId()))
                .thenReturn(Optional.of(wallet));

        when(walletRepository.findStatement(
                eq(wallet.getWalletId()),
                any(PageRequest.class)
        )).thenReturn(new PageImpl<>(List.of(view)));

        var response = walletService.getStatements(
                wallet.getWalletId(), 0, 10
        );

        assertNotNull(response);
        assertEquals(1, response.statementItemDtos().size());

        assertEquals(
                expectedOperation,
                response.statementItemDtos().get(0).operation()
        );
    }
}
