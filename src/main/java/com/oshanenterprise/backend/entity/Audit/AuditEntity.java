package com.oshanenterprise.backend.entity.Audit;

import com.oshanenterprise.backend.entity.Auth.User;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
public class AuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long modelId;

    private String modelName;

    private String action;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String newData;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String oldData;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by")
    private User performedBy;

    @Column(name = "performed_at", nullable = false)
    private LocalDateTime performedAt = LocalDateTime.now();
}