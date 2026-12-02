package com.bank.controller;

import com.bank.controller.dto.CreateWalletDto;
import com.bank.controller.dto.DepositMoneyDto;
import com.bank.controller.dto.StatementDto;
import com.bank.controller.dto.WalletDto;
import com.bank.controller.dto.WithdrawMoneyDto;
import com.bank.controller.dto.WithdrawalResponseDto;
import com.bank.service.WalletService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping(path = "/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @PostMapping
    public ResponseEntity<Void> createWallet(@RequestBody @Valid CreateWalletDto  createWalletDto) {

        var wallet = walletService.createWallet(createWalletDto);
        return ResponseEntity.created(URI.create("/wallets/" + wallet.getWalletId().toString())).build();

    }

    @GetMapping(path = "/{walletId}")
    public ResponseEntity<WalletDto> getWallet(
            @PathVariable("walletId") UUID walletId) {
        return ResponseEntity.ok(walletService.getWallet(walletId));
    }

    @DeleteMapping(path = "/{walletId}")
    public ResponseEntity<Void> deleteWallet(@PathVariable("walletId") UUID walletId) {
        var deleted = walletService.deleteWallet(walletId);

        return deleted ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();

    }

    @PostMapping(path = "/{walletId}/deposits")
    public ResponseEntity<Void> depositMoney(@PathVariable("walletId") UUID walletId,
                                             @RequestBody @Valid DepositMoneyDto depositMoneyDto,
                                             HttpServletRequest servletRequest) {
        walletService.depositMoney(walletId,
                depositMoneyDto,
                servletRequest.getAttribute("x-user-ip").toString());

        return ResponseEntity.ok().build();
    }


    @PostMapping(path = "/{walletId}/withdrawals")
    public ResponseEntity<WithdrawalResponseDto> withdrawMoney(@PathVariable("walletId") UUID walletId,
                                                                 @RequestBody @Valid WithdrawMoneyDto request) {
        return ResponseEntity.ok(walletService.withdraw(walletId, request));
    }

    @GetMapping("/{walletId}/statements")
    public ResponseEntity<StatementDto> getStatements(@PathVariable("walletId") UUID walletId,
                                                     @RequestParam(name = "page", defaultValue = "0") Integer page,
                                                     @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize){

        var statement = walletService.getStatements(walletId, page, pageSize);

        return ResponseEntity.ok(statement);
    }

}

