package com.flowguard.transaction.api.controller;

import com.flowguard.transaction.api.dto.SubmitTransactionRequest;
import com.flowguard.transaction.api.dto.TransactionResponse;
import com.flowguard.transaction.application.usecase.SubmitTransactionUseCase;
import com.flowguard.transaction.domain.model.Transaction;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final SubmitTransactionUseCase submitTransactionUseCase;

    @PostMapping
    public ResponseEntity<TransactionResponse> submitTransaction(
            @Valid @RequestBody SubmitTransactionRequest request
    ) {
        log.info("Nouvelle transaction reçue pour merchant: {}", request.getMerchantId());

        Transaction transaction = submitTransactionUseCase.execute(
                request.getMerchantId(),
                request.getAmount(),
                request.getCurrency(),
                request.getCardToken(),
                request.getIdempotencyKey(),
                request.getClientIp(),
                request.getDeviceFingerprint()
        );

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)  // 202 : reçu, traitement en cours
                .body(TransactionResponse.builder()
                        .transactionId(transaction.getId())
                        .status(transaction.getStatus())
                        .amount(transaction.getAmount())
                        .currency(transaction.getCurrency())
                        .submittedAt(transaction.getCreatedAt())
                        .message("Transaction soumise avec succès — traitement en cours")
                        .build());
    }
}