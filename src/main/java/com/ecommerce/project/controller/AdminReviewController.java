package com.ecommerce.project.controller;

import com.ecommerce.project.security.response.MessageResponse;
import com.ecommerce.project.service.AdminReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Review moderation for the admin console. */
@RestController
@RequestMapping("/api/admin/reviews")
public class AdminReviewController {

    @Autowired
    private AdminReviewService adminReviewService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(name = "pageNumber", defaultValue = "0", required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = "20", required = false) Integer pageSize) {
        return ResponseEntity.ok(adminReviewService.list(pageNumber, pageSize));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long reviewId) {
        adminReviewService.delete(reviewId);
        return ResponseEntity.ok(new MessageResponse("Review deleted successfully."));
    }
}
