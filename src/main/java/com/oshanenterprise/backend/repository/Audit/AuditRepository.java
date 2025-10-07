package com.oshanenterprise.backend.repository.Audit;

import com.oshanenterprise.backend.entity.Audit.AuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditRepository extends JpaRepository<AuditEntity, Long> {

    List<AuditEntity> getRecordsByModelNameAndModelIdOrderByIdDesc(String modelName, Long modelId);;

    List<AuditEntity> getAllRecodesByModelNameOrderByIdDesc(String modelName);
}