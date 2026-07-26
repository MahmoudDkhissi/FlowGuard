package com.flowguard.saga.infrastructure.persistence.repository;

import com.flowguard.saga.infrastructure.persistence.entity.SagaInstanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface JpaSagaRepository extends JpaRepository<SagaInstanceEntity, UUID> {
    Optional<SagaInstanceEntity> findByTransactionId(UUID transactionId);
}