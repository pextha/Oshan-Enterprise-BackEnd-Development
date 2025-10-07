package com.oshanenterprise.backend.service.Audit;

import com.oshanenterprise.backend.entity.Audit.AuditEntity;
import com.oshanenterprise.backend.repository.Audit.AuditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditServiceImpl implements AuditService{

    private final AuditRepository auditRepository;

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public Optional<AuditEntity> getRecordById(Long id) {
        log.info("Fetching audit record by ID: {}", id);
        return auditRepository.findById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public List<AuditEntity> getRecordsByModelNameAndModelId(String modelName, Long modelId) {
        log.info("Fetching audit records for model: {}, id: {}", modelName, modelId);
        return auditRepository.getRecordsByModelNameAndModelIdOrderByIdDesc(modelName, modelId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public List<AuditEntity> getAllRecordsByModelName(String modelName) {
        log.info("Fetching all audit records for model: {}", modelName);
        return auditRepository.getAllRecodesByModelNameOrderByIdDesc(modelName);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Override
    public List<AuditEntity> getAllRecords() {
        log.info("Fetching all audit records");
        return auditRepository.findAll();
    }
}