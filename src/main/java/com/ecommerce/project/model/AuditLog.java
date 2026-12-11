package com.ecommerce.project.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Append-only trail for sensitive administrative operations (role changes,
 * account suspension, seller approval, order/product mutations, refunds …).
 * Ordinary administrators can read it; nothing in the app updates or deletes
 * rows, so the history stays trustworthy.
 */
@Entity
@Data
@NoArgsConstructor
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_created", columnList = "created_at"),
        @Index(name = "idx_audit_action", columnList = "action")
})
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long auditId;

    private Long actorId;
    private String actorUsername;
    private String actorRole;

    @Column(nullable = false, length = 80)
    private String action;

    private String targetType;
    private String targetId;

    @Column(length = 2000)
    private String details;

    private String ipAddress;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public AuditLog(Long actorId, String actorUsername, String actorRole,
                    String action, String targetType, String targetId,
                    String details, String ipAddress) {
        this.actorId = actorId;
        this.actorUsername = actorUsername;
        this.actorRole = actorRole;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.details = details;
        this.ipAddress = ipAddress;
        this.createdAt = LocalDateTime.now();
    }
}
