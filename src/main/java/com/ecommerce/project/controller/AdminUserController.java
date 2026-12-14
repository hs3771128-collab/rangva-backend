package com.ecommerce.project.controller;

import com.ecommerce.project.payload.AdminUserDTO;
import com.ecommerce.project.payload.AdminUserResponse;
import com.ecommerce.project.payload.OrderResponse;
import com.ecommerce.project.payload.UserRoleUpdateRequest;
import com.ecommerce.project.payload.UserStatusUpdateRequest;
import com.ecommerce.project.security.response.MessageResponse;
import com.ecommerce.project.service.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Super Admin user directory.
 *
 * The whole directory (reads included) belongs to the platform owner. A plain
 * ADMIN cannot list accounts or their orders, let alone change roles. The
 * class-level @PreAuthorize is backed by an explicit SUPER_ADMIN request
 * matcher in WebSecurityConfig.
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminUserController {

    @Autowired
    private AdminUserService adminUserService;

    @GetMapping
    public ResponseEntity<AdminUserResponse> list(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "12", required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = "userId", required = false) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = "asc", required = false) String sortOrder) {
        return ResponseEntity.ok(adminUserService.list(q, role, pageNumber, pageSize, sortBy, sortOrder));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<AdminUserDTO> get(@PathVariable Long userId) {
        return ResponseEntity.ok(adminUserService.get(userId));
    }

    @GetMapping("/{userId}/orders")
    public ResponseEntity<OrderResponse> orders(
            @PathVariable Long userId,
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "10", required = false) Integer pageSize) {
        return ResponseEntity.ok(adminUserService.orders(userId, pageNumber, pageSize));
    }

    @PutMapping("/{userId}/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AdminUserDTO> updateRoles(
            @PathVariable Long userId,
            @Valid @RequestBody UserRoleUpdateRequest request) {
        return ResponseEntity.ok(adminUserService.updateRoles(userId, request.getRoles()));
    }

    @PutMapping("/{userId}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AdminUserDTO> updateStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UserStatusUpdateRequest request) {
        return ResponseEntity.ok(adminUserService.updateStatus(userId, request.getEnabled()));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long userId) {
        adminUserService.delete(userId);
        return ResponseEntity.ok(new MessageResponse("User deleted successfully."));
    }
}
