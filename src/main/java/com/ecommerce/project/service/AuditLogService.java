package com.ecommerce.project.service;

import com.ecommerce.project.model.AuditLog;
import com.ecommerce.project.model.User;
import com.ecommerce.project.repository.AuditLogRepository;
import com.ecommerce.project.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Writes one audit row for the current authenticated actor. Never throws:
     * a logging failure must not roll back the real business operation.
     */
    public void record(String action, String targetType, Object targetId, String details) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || authentication.getName() == null) {
                return;
            }
            User actor = userRepository.findByUserName(authentication.getName()).orElse(null);
            if (actor == null) {
                return;
            }

            String role = actor.getRoles().stream()
                    .map(r -> r.getRoleName().name())
                    .filter(name -> "ROLE_SUPER_ADMIN".equals(name))
                    .findFirst()
                    .orElseGet(() -> actor.getRoles().stream()
                            .map(r -> r.getRoleName().name())
                            .sorted()
                            .findFirst()
                            .orElse("ROLE_USER"));

            auditLogRepository.save(new AuditLog(
                    actor.getUserId(),
                    actor.getUserName(),
                    role,
                    action,
                    targetType,
                    targetId == null ? null : String.valueOf(targetId),
                    details,
                    clientIp()));
        } catch (Exception ignored) {
            // Audit logging is best-effort and must never break the request.
        }
    }

    public Page<AuditLog> search(String query, Pageable pageable) {
        String q = query == null ? null : query.trim().toLowerCase();
        return auditLogRepository.search(q == null || q.isEmpty() ? null : "%" + q + "%", pageable);
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return null;
            }
            HttpServletRequest request = attributes.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception ignored) {
            return null;
        }
    }
}
