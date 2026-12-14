package com.ecommerce.project.controller;

import com.ecommerce.project.model.AuditLog;
import com.ecommerce.project.service.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Read-only audit trail for the platform owner. Rows are never edited here,
 * and a normal ADMIN cannot read the trail at all.
 */
@RestController
@RequestMapping("/api/admin/audit-logs")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AuditLogController {

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "20", required = false) Integer pageSize) {

        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 20 : pageSize,
                Sort.by(Sort.Direction.DESC, "auditId"));

        Page<AuditLog> page = auditLogService.search(q, pageable);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("content", page.getContent());
        response.put("pageNumber", page.getNumber());
        response.put("pageSize", page.getSize());
        response.put("totalElements", page.getTotalElements());
        response.put("totalPages", page.getTotalPages());
        response.put("lastPage", page.isLast());
        return ResponseEntity.ok(response);
    }
}
