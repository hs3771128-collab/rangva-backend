package com.ecommerce.project.controller;

import com.ecommerce.project.payload.AdminPaymentDTO;
import com.ecommerce.project.service.AdminPaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Payment / COD reconciliation for the platform owner.
 *
 * Finance is Super Admin only: a normal ADMIN does not even get read access to
 * customer payment rows.
 */
@RestController
@RequestMapping("/api/admin/payments")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminPaymentController {

    @Autowired
    private AdminPaymentService adminPaymentService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "20", required = false) Integer pageSize) {
        return ResponseEntity.ok(adminPaymentService.list(pageNumber, pageSize));
    }

    @PutMapping("/{paymentId}/refund")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AdminPaymentDTO> refund(@PathVariable Long paymentId) {
        return ResponseEntity.ok(adminPaymentService.markRefunded(paymentId));
    }
}
