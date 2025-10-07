package com.oshanenterprise.backend.repository.Auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;

@NoRepositoryBean
public interface SoftDeleteRepository<T, ID extends Serializable> extends JpaRepository<T, ID> {
    @Query("SELECT e FROM #{#entityName} e WHERE e.isDeleted = false")
    List<T> findAllActive();

    @Query("SELECT e FROM #{#entityName} e WHERE e.id = :id AND e.isDeleted = false")
    Optional<T> findByIdActive(@Param("id") ID id);

    @Query("SELECT CASE WHEN COUNT(e) > 0 THEN true ELSE false END " +
            "FROM #{#entityName} e WHERE e.id = :id AND e.isDeleted = false")
    boolean existsByIdActive(@Param("id") ID id);

    @Modifying
    @Transactional
    @Query("UPDATE #{#entityName} e SET e.isDeleted = true, e.deletedAt = CURRENT_TIMESTAMP, " +
            "e.deletedBy = :deletedBy, e.updatedAt = CURRENT_TIMESTAMP, e.updatedBy = :deletedBy " +
            "WHERE e.id = :id AND e.isDeleted = false")
    int softDeleteById(@Param("id") ID id, @Param("deletedBy") String deletedBy);

    @Modifying
    @Transactional
    @Query("DELETE FROM #{#entityName} e WHERE e.id = :id")
    int hardDeleteById(@Param("id") ID id);

    @Modifying
    @Transactional
    @Query("UPDATE #{#entityName} e SET e.isDeleted = false, e.deletedAt = null, " +
            "e.deletedBy = null, e.updatedAt = CURRENT_TIMESTAMP, e.updatedBy = :restoredBy " +
            "WHERE e.id = :id AND e.isDeleted = true")
    int restoreById(@Param("id") ID id, @Param("restoredBy") String restoredBy);

    @Query("SELECT e FROM #{#entityName} e ORDER BY e.createdAt DESC")
    List<T> findAllIncludingDeleted();

    @Query("SELECT e FROM #{#entityName} e WHERE e.isDeleted = true ORDER BY e.deletedAt DESC")
    List<T> findAllDeleted();

    @Query("SELECT COUNT(e) FROM #{#entityName} e WHERE e.isDeleted = false")
    long countActive();
}