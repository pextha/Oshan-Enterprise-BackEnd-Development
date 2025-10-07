package com.oshanenterprise.backend.service.Audit;

import com.oshanenterprise.backend.entity.Audit.AuditEntity;

import java.util.List;
import java.util.Optional;

public interface AuditService {

    Optional<AuditEntity> getRecordById(Long id);

    List<AuditEntity> getRecordsByModelNameAndModelId(String modelName, Long modelId);

    List<AuditEntity> getAllRecords();

    List<AuditEntity> getAllRecordsByModelName(String modelName);
}