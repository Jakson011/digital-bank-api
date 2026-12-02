package com.bank.exception;

import org.springframework.http.ProblemDetail;

public abstract class DigitalBankException extends RuntimeException {
    public DigitalBankException(String message) {
        super(message);
    }

    public DigitalBankException(Throwable cause) {
        super(cause);
    }

    public ProblemDetail toProblemDetail() {
        var problemDetail = ProblemDetail.forStatus(500);

        problemDetail.setTitle("DigitalBank Internal Server Error");
        problemDetail.setDetail("Contact DigitalBank support");

        return problemDetail;
    }
}
