package com.virtualwallet.infrastructure.web;

import com.virtualwallet.application.auth.LoginUseCase;
import com.virtualwallet.application.auth.RegisterUserUseCase;
import com.virtualwallet.domain.shared.DomainException;
import com.virtualwallet.domain.user.Email;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * ProblemDetail: Standard for Spring 6 for errors. Returns application/problem+json
     */
    @ExceptionHandler(RegisterUserUseCase.EmailAlreadyRegisteredException.class)
    public ProblemDetail handleEmailRegistered(RegisterUserUseCase.EmailAlreadyRegisteredException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(LoginUseCase.InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(LoginUseCase.InvalidCredentialsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(Email.InvalidEmailException.class)
    public ProblemDetail handleInvalidEmail(Email.InvalidEmailException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleDomain(DomainException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, details);
    }
}
