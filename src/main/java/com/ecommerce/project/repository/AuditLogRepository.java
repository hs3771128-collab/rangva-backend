package com.ecommerce.project.repository;

import com.ecommerce.project.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT a FROM AuditLog a WHERE "
            + "(:q IS NULL OR :q = '' "
            + "  OR LOWER(a.action) LIKE :q "
            + "  OR LOWER(a.actorUsername) LIKE :q "
            + "  OR LOWER(a.targetType) LIKE :q)")
    Page<AuditLog> search(@Param("q") String q, Pageable pageable);
}
