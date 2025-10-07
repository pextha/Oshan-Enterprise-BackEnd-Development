package com.oshanenterprise.backend.controller.Audit;

import com.oshanenterprise.backend.entity.Audit.AuditEntity;
import com.oshanenterprise.backend.service.Audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Slf4j
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/{id}")
    public ResponseEntity<AuditEntity> getRecordById(@PathVariable Long id) {
        log.debug("Fetching audit record with id: {}", id);
        Optional<AuditEntity> auditEntity = auditService.getRecordById(id);
        if (auditEntity.isEmpty()) {
            log.warn("Audit record not found for id: {}", id);
            return ResponseEntity.notFound().build();
        }
        log.info("Successfully retrieved audit record with id: {}", id);
        return ResponseEntity.ok(auditEntity.get());
    }

    @GetMapping("/model/{modelName}/{modelId}")
    public ResponseEntity<List<AuditEntity>> getRecordsByModelNameAndModelId(
            @PathVariable String modelName,
            @PathVariable Long modelId) {
        log.debug("Fetching audit records for modelName: {} and modelId: {}", modelName, modelId);
        List<AuditEntity> auditEntities = auditService.getRecordsByModelNameAndModelId(modelName, modelId);
        if (auditEntities.isEmpty()) {
            log.warn("No audit records found for modelName: {} and modelId: {}", modelName, modelId);
            return ResponseEntity.noContent().build();
        }
        log.info("Retrieved {} audit records for modelName: {} and modelId: {}", auditEntities.size(), modelName, modelId);
        return ResponseEntity.ok(auditEntities);
    }

    @GetMapping
    public ResponseEntity<List<AuditEntity>> getAllRecords() {
        log.debug("Fetching all audit records");
        List<AuditEntity> auditEntities = auditService.getAllRecords();
        if (auditEntities.isEmpty()) {
            log.warn("No audit records found");
            return ResponseEntity.noContent().build();
        }
        log.info("Retrieved {} audit records", auditEntities.size());
        return ResponseEntity.ok(auditEntities);
    }

    @GetMapping("/model/{modelName}")
    public ResponseEntity<List<AuditEntity>> getAllRecordsByModelName(@PathVariable String modelName) {
        log.debug("Fetching audit records for modelName: {}", modelName);
        List<AuditEntity> auditEntities = auditService.getAllRecordsByModelName(modelName);
        if (auditEntities.isEmpty()) {
            log.warn("No audit records found for modelName: {}", modelName);
            return ResponseEntity.noContent().build();
        }
        log.info("Retrieved {} audit records for modelName: {}", auditEntities.size(), modelName);
        return ResponseEntity.ok(auditEntities);
    }
}