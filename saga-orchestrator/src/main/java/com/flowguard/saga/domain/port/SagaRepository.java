package com.flowguard.saga.domain.port;

import com.flowguard.saga.domain.model.SagaInstance;

import java.util.Optional;
import java.util.UUID;

public interface SagaRepository {
    SagaInstance save(SagaInstance saga);
    Optional<SagaInstance> findByTransactionId(UUID transactionId);
}