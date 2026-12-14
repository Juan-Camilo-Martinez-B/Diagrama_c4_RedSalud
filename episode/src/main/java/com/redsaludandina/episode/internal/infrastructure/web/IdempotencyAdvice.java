package com.redsaludandina.episode.internal.infrastructure.web;

import com.redsaludandina.episode.internal.domain.sync.IdempotencyKeyReusedException;
import com.redsaludandina.shared.infrastructure.web.ErrorHandler;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduce la reutilización de una Idempotency-Key a 422. Vive dentro del servicio, fuera de la API.
 *
 * Complementa a ErrorHandler (shared): para esta excepción concreta responde 422 (ADR-003) en lugar del 409
 * genérico que ErrorHandler da a cualquier BusinessRuleException. Va primero en el orden: Spring usa el primer
 * advice que acepta la excepción, y ErrorHandler también acepta esta por ser una BusinessRuleException.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class IdempotencyAdvice {

    @ExceptionHandler(IdempotencyKeyReusedException.class)
    ProblemDetail keyReused(IdempotencyKeyReusedException error) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, error.getMessage());
        problem.setProperty(ErrorHandler.CODE, error.code());
        return problem;
    }
}
