package com.redsaludandina.episode.internal.infrastructure.web;

import com.redsaludandina.episode.internal.domain.sync.IdempotencyKeyReusedException;
import com.redsaludandina.shared.infrastructure.web.ErrorHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce la reutilización de una Idempotency-Key a 422. Vive dentro del servicio, fuera de la API. */
@RestControllerAdvice
public class IdempotencyAdvice {

    @ExceptionHandler(IdempotencyKeyReusedException.class)
    ProblemDetail keyReused(IdempotencyKeyReusedException error) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, error.getMessage());
        problem.setProperty(ErrorHandler.CODE, error.code());
        return problem;
    }
}
