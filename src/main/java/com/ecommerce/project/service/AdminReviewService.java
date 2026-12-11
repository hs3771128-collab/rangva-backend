package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Review;
import com.ecommerce.project.payload.ReviewDTO;
import com.ecommerce.project.repository.ReviewRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private AuditLogService auditLogService;

    public Map<String, Object> list(Integer pageNumber, Integer pageSize) {
        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 20 : pageSize,
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Review> page = reviewRepository.findAll(pageable);
        List<ReviewDTO> rows = page.getContent().stream().map(this::toDto).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("content", rows);
        response.put("pageNumber", page.getNumber());
        response.put("pageSize", page.getSize());
        response.put("totalElements", page.getTotalElements());
        response.put("totalPages", page.getTotalPages());
        response.put("lastPage", page.isLast());
        return response;
    }

    @Transactional
    public void delete(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "reviewId", reviewId));
        String product = review.getProduct() == null ? "?" : review.getProduct().getProductName();
        reviewRepository.delete(review);
        auditLogService.record("REVIEW_DELETED", "REVIEW", reviewId,
                "Removed review on " + product);
    }

    private ReviewDTO toDto(Review review) {
        ReviewDTO dto = new ReviewDTO();
        dto.setReviewId(review.getReviewId());
        if (review.getProduct() != null) {
            dto.setProductId(review.getProduct().getProductId());
            dto.setProductName(review.getProduct().getProductName());
        }
        if (review.getUser() != null) {
            dto.setUserName(review.getUser().getUserName());
        }
        dto.setRating(review.getRating());
        dto.setTitle(review.getTitle());
        dto.setComment(review.getComment());
        dto.setCreatedAt(review.getCreatedAt());
        dto.setVerifiedPurchase(review.getVerifiedPurchase());
        return dto;
    }
}
