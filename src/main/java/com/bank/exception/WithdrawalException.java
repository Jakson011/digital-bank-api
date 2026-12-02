package com.bank.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class WithdrawalException extends DigitalBankException {
    private final String detail;

    public WithdrawalException(String detail) {
        super(detail);
        this.detail = detail;
    }

    @Override
    public ProblemDetail toProblemDetail() {
        var problem = ProblemDetail.forStatus(HttpStatus.UNPROCESSABLE_ENTITY);
        problem.setTitle("Withdrawal not allowed");
        problem.setDetail(detail);
        return problem;
    }
}
