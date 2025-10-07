package com.oshanenterprise.backend.repository.Auth;

import com.oshanenterprise.backend.entity.Auth.RolePermission;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RolePermissionRepository extends SoftDeleteRepository<RolePermission, Long> {

    @Query("SELECT rp FROM RolePermission rp WHERE rp.role.id = :roleId AND rp.permission.id = :permissionId " +
            "AND rp.isDeleted = false AND rp.isActive = true")
    Optional<RolePermission> findActiveByRoleIdAndPermissionId(
            @Param("roleId") Long roleId,
            @Param("permissionId") Long permissionId
    );

    @Query("SELECT rp FROM RolePermission rp JOIN FETCH rp.permission p " +
            "WHERE rp.role.id = :roleId AND rp.isDeleted = false AND rp.isActive = true " +
            "AND p.isDeleted = false AND p.isActive = true")
    List<RolePermission> findActiveByRoleId(@Param("roleId") Long roleId);

    @Query("SELECT rp FROM RolePermission rp JOIN FETCH rp.role r " +
            "WHERE rp.permission.id = :permissionId AND rp.isDeleted = false AND rp.isActive = true " +
            "AND r.isDeleted = false AND r.isActive = true")
    List<RolePermission> findActiveByPermissionId(@Param("permissionId") Long permissionId);

    @Query("SELECT rp FROM RolePermission rp JOIN rp.permission p JOIN rp.role r " +
            "WHERE p.name = :permissionName AND rp.isDeleted = false AND rp.isActive = true " +
            "AND p.isDeleted = false AND p.isActive = true AND r.isDeleted = false AND r.isActive = true")
    List<RolePermission> findActiveByPermissionName(@Param("permissionName") String permissionName);

    @Query("SELECT COUNT(rp) FROM RolePermission rp WHERE rp.role.id = :roleId " +
            "AND rp.isDeleted = false AND rp.isActive = true")
    long countActiveByRoleId(@Param("roleId") Long roleId);

    @Query("SELECT COUNT(rp) FROM RolePermission rp WHERE rp.permission.id = :permissionId " +
            "AND rp.isDeleted = false AND rp.isActive = true")
    long countActiveByPermissionId(@Param("permissionId") Long permissionId);

    @Modifying
    @Transactional
    @Query("UPDATE RolePermission rp SET rp.isDeleted = true, rp.deletedAt = CURRENT_TIMESTAMP, " +
            "rp.deletedBy = :deletedBy, rp.updatedAt = CURRENT_TIMESTAMP, rp.updatedBy = :deletedBy " +
            "WHERE rp.role.id = :roleId AND rp.isDeleted = false AND rp.isActive = true")
    int softDeleteByRoleId(@Param("roleId") Long roleId, @Param("deletedBy") String deletedBy);

    @Modifying
    @Transactional
    @Query("UPDATE RolePermission rp SET rp.isDeleted = true, rp.deletedAt = CURRENT_TIMESTAMP, " +
            "rp.deletedBy = :deletedBy, rp.updatedAt = CURRENT_TIMESTAMP, rp.updatedBy = :deletedBy " +
            "WHERE rp.permission.id = :permissionId AND rp.isDeleted = false AND rp.isActive = true")
    int softDeleteByPermissionId(@Param("permissionId") Long permissionId, @Param("deletedBy") String deletedBy);
}