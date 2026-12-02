package com.bank.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class StatementException extends DigitalBankException {

    private final String detail;

    public StatementException(String message, String detail) {
        super(message);
        this.detail = detail;
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var problemDetail = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        problemDetail.setTitle("Invalid Statement scenario");
        problemDetail.setDetail(detail);

        return problemDetail;
    }

}
