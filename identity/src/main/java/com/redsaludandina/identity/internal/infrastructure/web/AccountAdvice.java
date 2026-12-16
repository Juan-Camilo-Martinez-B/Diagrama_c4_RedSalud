package com.redsaludandina.identity.internal.infrastructure.web;

import com.redsaludandina.identity.internal.application.InvalidCredentialsException;
import com.redsaludandina.identity.internal.application.TooManyAttemptsException;
import com.redsaludandina.shared.infrastructure.web.ErrorHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Errores propios de las cuentas: 401 si se rechaza la sesión y 429 si hay demasiados intentos. */
@RestControllerAdvice
public class AccountAdvice {

    @ExceptionHandler(InvalidCredentialsException.class)
    ProblemDetail invalidCredentials(InvalidCredentialsException error) {
        return problem(HttpStatus.UNAUTHORIZED, error, "INVALID_CREDENTIALS");
    }

    @ExceptionHandler(TooManyAttemptsException.class)
    ProblemDetail tooManyAttempts(TooManyAttemptsException error) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, error, "TOO_MANY_ATTEMPTS");
    }

    private static ProblemDetail problem(HttpStatus status, RuntimeException error, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, error.getMessage());
        problem.setProperty(ErrorHandler.CODE, code);
        return problem;
    }
}
