package com.virtualwallet.infrastructure.web;

import com.virtualwallet.application.auth.LoginUseCase;
import com.virtualwallet.application.auth.RegisterUserUseCase;
import com.virtualwallet.application.idempotency.IdempotencyConflictException;
import com.virtualwallet.application.idempotency.IdempotencyPayloadMismatchException;
import com.virtualwallet.application.transfer.CreateTransferUseCase;
import com.virtualwallet.domain.idempotency.IdempotencyKey;
import com.virtualwallet.domain.shared.DomainException;
import com.virtualwallet.domain.user.Email;
import com.virtualwallet.domain.wallet.InsufficientFundsException;
import com.virtualwallet.domain.wallet.WalletNotActiveException;
import com.virtualwallet.domain.wallet.WalletNotFoundException;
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

    @ExceptionHandler(WalletNotFoundException.class)
    public ProblemDetail handleWalletNotFound(WalletNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CreateTransferUseCase.SelfTransferException.class)
    public ProblemDetail handleSelfTransfer(CreateTransferUseCase.SelfTransferException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(CreateTransferUseCase.CurrencyMismatchException.class)
    public ProblemDetail handleCurrencyMismatch(CreateTransferUseCase.CurrencyMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(InsufficientFundsException.class)
    public ProblemDetail handleInsufficientFunds(InsufficientFundsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(WalletNotActiveException.class)
    public ProblemDetail handleWalletNotActive(WalletNotActiveException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ProblemDetail handleIdempotencyConflict(IdempotencyConflictException ex) {
        var pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setProperty("retryAfterSeconds", 1);
        return pd;
    }

    @ExceptionHandler(IdempotencyPayloadMismatchException.class)
    public ProblemDetail handleIdempotencyMismatch(IdempotencyPayloadMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(IdempotencyKey.InvalidIdempotencyKeyException.class)
    public ProblemDetail handleInvalidIdempotencyKey(IdempotencyKey.InvalidIdempotencyKeyException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
