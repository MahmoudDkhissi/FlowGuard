package com.flowguard.saga.infrastructure.persistence;

import com.flowguard.saga.domain.model.SagaInstance;
import com.flowguard.saga.domain.port.SagaRepository;
import com.flowguard.saga.infrastructure.persistence.entity.SagaInstanceEntity;
import com.flowguard.saga.infrastructure.persistence.repository.JpaSagaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SagaRepositoryAdapter implements SagaRepository {

    private final JpaSagaRepository jpaRepository;

    @Override
    public SagaInstance save(SagaInstance saga) {
        SagaInstanceEntity entity = toEntity(saga);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<SagaInstance> findByTransactionId(UUID transactionId) {
        return jpaRepository.findByTransactionId(transactionId)
                .map(this::toDomain);
    }

    private SagaInstanceEntity toEntity(SagaInstance s) {
        return SagaInstanceEntity.builder()
                .id(s.getId())
                .transactionId(s.getTransactionId())
                .merchantId(s.getMerchantId())
                .amount(s.getAmount())
                .currency(s.getCurrency())
                .cardToken(s.getCardToken())
                .currentStep(s.getCurrentStep())
                .status(s.getStatus())
                .failureReason(s.getFailureReason())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private SagaInstance toDomain(SagaInstanceEntity e) {
        return SagaInstance.builder()
                .id(e.getId())
                .transactionId(e.getTransactionId())
                .merchantId(e.getMerchantId())
                .amount(e.getAmount())
                .currency(e.getCurrency())
                .cardToken(e.getCardToken())
                .currentStep(e.getCurrentStep())
                .status(e.getStatus())
                .failureReason(e.getFailureReason())
                .createdAt(e.getCreatedAt())
                .build();
    }
}