package com.flowguard.transaction.infrastructure.persistence;

import com.flowguard.transaction.domain.model.Transaction;
import com.flowguard.transaction.domain.port.TransactionRepository;
import com.flowguard.transaction.infrastructure.persistence.entity.TransactionEntity;
import com.flowguard.transaction.infrastructure.persistence.repository.JpaTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransactionRepositoryAdapter implements TransactionRepository {

    private final JpaTransactionRepository jpaRepository;

    @Override
    public Transaction save(Transaction transaction) {
        TransactionEntity entity = toEntity(transaction);
        TransactionEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public boolean existsByIdempotencyKey(String idempotencyKey) {
        return jpaRepository.existsByIdempotencyKey(idempotencyKey);
    }

    // Domain → Entity (pour la persistance)
    private TransactionEntity toEntity(Transaction t) {
        return TransactionEntity.builder()
                .id(t.getId())
                .merchantId(t.getMerchantId())
                .amount(t.getAmount())
                .currency(t.getCurrency())
                .status(t.getStatus())
                .cardToken(t.getCardToken())
                .idempotencyKey(t.getIdempotencyKey())
                .clientIp(t.getClientIp())
                .deviceFingerprint(t.getDeviceFingerprint())
                .createdAt(t.getCreatedAt())
                .build();
    }

    // Entity → Domain (pour le domain)
    private Transaction toDomain(TransactionEntity e) {
        return Transaction.builder()
                .id(e.getId())
                .merchantId(e.getMerchantId())
                .amount(e.getAmount())
                .currency(e.getCurrency())
                .status(e.getStatus())
                .cardToken(e.getCardToken())
                .idempotencyKey(e.getIdempotencyKey())
                .clientIp(e.getClientIp())
                .deviceFingerprint(e.getDeviceFingerprint())
                .createdAt(e.getCreatedAt())
                .build();
    }
}