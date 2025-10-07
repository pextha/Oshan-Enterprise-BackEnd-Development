package com.oshanenterprise.backend.repository.Auth;

import com.oshanenterprise.backend.entity.Auth.UserRole;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRoleRepository extends SoftDeleteRepository<UserRole, Long> {

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.role.id = :roleId " +
            "AND ur.isDeleted = false AND ur.isActive = true")
    Optional<UserRole> findActiveByUserIdAndRoleId(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Query("SELECT ur FROM UserRole ur JOIN FETCH ur.role r " +
            "WHERE ur.user.id = :userId AND ur.isDeleted = false AND ur.isActive = true " +
            "AND r.isDeleted = false AND r.isActive = true")
    List<UserRole> findActiveByUserId(@Param("userId") Long userId);

    @Query("SELECT ur FROM UserRole ur JOIN FETCH ur.user u " +
            "WHERE ur.role.id = :roleId AND ur.isDeleted = false AND ur.isActive = true " +
            "AND u.isDeleted = false AND u.isEnabled = true")
    List<UserRole> findActiveByRoleId(@Param("roleId") Long roleId);

    @Query("SELECT COUNT(ur) FROM UserRole ur WHERE ur.user.id = :userId " +
            "AND ur.isDeleted = false AND ur.isActive = true")
    long countActiveByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(ur) FROM UserRole ur WHERE ur.role.id = :roleId " +
            "AND ur.isDeleted = false AND ur.isActive = true")
    long countActiveByRoleId(@Param("roleId") Long roleId);

    @Query("SELECT ur FROM UserRole ur JOIN ur.role r " +
            "WHERE r.name = :roleName AND ur.isDeleted = false AND ur.isActive = true " +
            "AND r.isDeleted = false AND r.isActive = true")
    List<UserRole> findActiveByRoleName(@Param("roleName") String roleName);

    @Modifying
    @Transactional
    @Query("UPDATE UserRole ur SET ur.isDeleted = true, ur.deletedAt = CURRENT_TIMESTAMP, " +
            "ur.deletedBy = :deletedBy, ur.updatedAt = CURRENT_TIMESTAMP, ur.updatedBy = :deletedBy " +
            "WHERE ur.user.id = :userId AND ur.isDeleted = false AND ur.isActive = true")
    int softDeleteByUserId(@Param("userId") Long userId, @Param("deletedBy") String deletedBy);
}