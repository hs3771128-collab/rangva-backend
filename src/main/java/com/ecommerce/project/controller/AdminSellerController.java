package com.ecommerce.project.controller;

import com.ecommerce.project.config.AppConstants;
import com.ecommerce.project.payload.OrderResponse;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.payload.SellerAnalyticsResponse;
import com.ecommerce.project.security.request.SignupRequest;
import com.ecommerce.project.security.response.MessageResponse;
import com.ecommerce.project.service.AdminSellerService;
import com.ecommerce.project.service.AuditLogService;
import com.ecommerce.project.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Seller management for the admin dashboard.
 *
 * These routes live under /api/admin/**, which WebSecurityConfig restricts to
 * ROLE_ADMIN / ROLE_SUPER_ADMIN. Public signup can no longer create sellers or
 * admins. The /{sellerId}/… routes are the Super Admin seller selector: they
 * read a specific seller's workspace without changing the ownership rules that
 * protect real seller accounts.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminSellerController {

    @Autowired
    private AuthService authService;

    @Autowired
    private AdminSellerService adminSellerService;

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping("/sellers")
    public ResponseEntity<?> getAllSellers(
            @RequestParam(name = "pageNumber", defaultValue = AppConstants.PAGE_NUMBER, required = false) Integer pageNumber) {

        Sort sortByAndOrder = Sort.by(AppConstants.SORT_USERS_BY).descending();
        Pageable pageDetails = PageRequest.of(pageNumber,
                Integer.parseInt(AppConstants.PAGE_SIZE), sortByAndOrder);

        return ResponseEntity.ok(authService.getAllSellers(pageDetails));
    }

    @PostMapping("/sellers")
    public ResponseEntity<MessageResponse> createSeller(@Valid @RequestBody SignupRequest signUpRequest) {
        ResponseEntity<MessageResponse> result = authService.registerSeller(signUpRequest);
        auditLogService.record("SELLER_CREATED", "USER", signUpRequest.getUsername(),
                "Seller account created for " + signUpRequest.getEmail());
        return result;
    }

    @GetMapping("/sellers/{sellerId}/analytics")
    public ResponseEntity<SellerAnalyticsResponse> sellerAnalytics(@PathVariable Long sellerId) {
        return ResponseEntity.ok(adminSellerService.analytics(sellerId));
    }

    @GetMapping("/sellers/{sellerId}/products")
    public ResponseEntity<ProductResponse> sellerProducts(
            @PathVariable Long sellerId,
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "12", required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = "productId", required = false) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = "desc", required = false) String sortOrder) {
        return ResponseEntity.ok(adminSellerService.products(sellerId, pageNumber, pageSize, sortBy, sortOrder));
    }

    @GetMapping("/sellers/{sellerId}/orders")
    public ResponseEntity<OrderResponse> sellerOrders(
            @PathVariable Long sellerId,
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "12", required = false) Integer pageSize) {
        return ResponseEntity.ok(adminSellerService.orders(sellerId, pageNumber, pageSize));
    }
}
