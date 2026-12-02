package com.bank.exception;

import com.bank.exception.dto.InvalidParamDto;
import org.springframework.http.ProblemDetail;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DigitalBankException.class)
    public ProblemDetail handleDigitalBankException(DigitalBankException e) {

        return e.toProblemDetail();

    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgumentException(IllegalArgumentException e) {
        var problemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problemDetail.setTitle("Invalid request");
        problemDetail.setDetail(e.getMessage());
        return problemDetail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {

        var invalidParams = e.getFieldErrors()
                .stream()
                .map(fe -> new InvalidParamDto(fe.getField(), fe.getDefaultMessage()))
                .toList();

        var problemDetail = ProblemDetail.forStatus(400);
        problemDetail.setTitle("Invalid request parameters");
        problemDetail.setDetail("There is invalid fields on  the request");
        problemDetail.setProperty("Invalid-params", invalidParams);

        return problemDetail;
    }

}
