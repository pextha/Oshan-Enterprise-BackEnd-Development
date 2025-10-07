package com.oshanenterprise.backend.repository.Auth;

import com.oshanenterprise.backend.entity.Auth.Permission;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PermissionRepository extends SoftDeleteRepository<Permission, Long> {

    @Query("SELECT p FROM Permission p WHERE p.name = :name AND p.isDeleted = false AND p.isActive = true")
    Optional<Permission> findActiveByName(@Param("name") String name);

    @Query("SELECT p FROM Permission p WHERE p.isDeleted = false AND p.isActive = true ORDER BY p.resource, p.action")
    List<Permission> findAllActivePermissions();

    @Query("SELECT p FROM Permission p WHERE p.resource = :resource AND p.isDeleted = false AND p.isActive = true " +
            "ORDER BY p.name")
    List<Permission> findActiveByResource(@Param("resource") String resource);

    @Query("SELECT p FROM Permission p WHERE p.action = :action AND p.isDeleted = false AND p.isActive = true " +
            "ORDER BY p.resource, p.name")
    List<Permission> findActiveByAction(@Param("action") String action);

    @Query("SELECT p FROM Permission p WHERE p.name = :name")
    Optional<Permission> findByNameIncludingDeleted(@Param("name") String name);

    @Query("SELECT COUNT(p) FROM Permission p WHERE p.resource = :resource AND p.isDeleted = false AND p.isActive = true")
    long countActiveByResource(@Param("resource") String resource);

    @Query("SELECT p FROM Permission p WHERE p.action = 'CREATE' AND p.isDeleted = false AND p.isActive = true " +
            "ORDER BY p.resource")
    List<Permission> findAllCreatePermissions();
}