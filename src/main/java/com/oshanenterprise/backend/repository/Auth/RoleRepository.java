package com.oshanenterprise.backend.repository.Auth;

import com.oshanenterprise.backend.entity.Auth.Role;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends SoftDeleteRepository<Role, Long> {

    @Query("SELECT r FROM Role r WHERE r.name = :name AND r.isDeleted = false AND r.isActive = true")
    Optional<Role> findActiveByName(@Param("name") String name);

    @Query("SELECT r FROM Role r WHERE r.isDeleted = false AND r.isActive = true ORDER BY r.name")
    List<Role> findAllActiveRoles();

    @Query("SELECT COUNT(r) FROM Role r WHERE r.isDeleted = false AND r.isActive = true")
    long countActiveRoles();

    @Query("SELECT DISTINCT r FROM Role r JOIN r.userRoles ur " +
            "WHERE r.isDeleted = false AND r.isActive = true AND ur.isDeleted = false AND ur.isActive = true " +
            "ORDER BY r.name")
    List<Role> findRolesWithActiveAssignments();

    @Query("SELECT r FROM Role r WHERE r.name = :name")
    Optional<Role> findByNameIncludingDeleted(@Param("name") String name);
}