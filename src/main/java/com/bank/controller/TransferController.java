package com.bank.controller;

import com.bank.controller.dto.TransferMoneyDto;
import com.bank.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping(path = "/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<Void> transfer(@RequestBody @Valid TransferMoneyDto transferMoneyDto) {

        transferService.transferMoney(transferMoneyDto);

        return ResponseEntity.created(URI.create("/wallets/")).build();

//        return ResponseEntity.created().build();
    }

}
