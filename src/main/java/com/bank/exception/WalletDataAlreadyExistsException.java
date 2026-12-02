package com.bank.exception;

import org.springframework.http.ProblemDetail;

public class WalletDataAlreadyExistsException extends DigitalBankException {

    private final String detail;

    public WalletDataAlreadyExistsException(String detail) {
        super(detail);
        this.detail = detail;
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var problemDetail = ProblemDetail.forStatus(422);

        problemDetail.setTitle("Wallet data already exists");
        problemDetail.setDetail(detail);

        return problemDetail;
    }
}
