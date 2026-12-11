package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.Order;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.OrderDTO;
import com.ecommerce.project.payload.OrderResponse;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.payload.SellerAnalyticsResponse;
import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.UserRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Platform-level seller workspace for the Super Admin.
 *
 * The normal seller endpoints stay ownership-scoped (a seller only ever sees
 * their own rows). These admin-only routes take an explicit sellerId, which is
 * the "seller selector" context: the Super Admin can inspect/manage any seller
 * without weakening the tenant boundary for real seller accounts.
 */
@Service
public class AdminSellerService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private AnalyticsServiceImpl analyticsService;

    @Autowired
    private ModelMapper modelMapper;

    public User requireSeller(Long sellerId) {
        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller", "userId", sellerId));
        boolean isSeller = seller.getRoles() != null && seller.getRoles().stream()
                .anyMatch(role -> role.getRoleName() == AppRole.ROLE_SELLER);
        if (!isSeller) {
            throw new APIException("Yeh account seller nahi hai.");
        }
        return seller;
    }

    public SellerAnalyticsResponse analytics(Long sellerId) {
        return analyticsService.sellerAnalytics(requireSeller(sellerId));
    }

    public ProductResponse products(Long sellerId, Integer pageNumber, Integer pageSize,
                                    String sortBy, String sortOrder) {
        User seller = requireSeller(sellerId);
        Sort sort = "desc".equalsIgnoreCase(sortOrder)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 12 : pageSize,
                sort);

        Page<Product> page = productRepository.findByUser(seller, pageable);

        ProductResponse response = new ProductResponse();
        response.setContent(productMapper.toDTOs(page.getContent()));
        response.setPageNumber(page.getNumber());
        response.setPageSize(page.getSize());
        response.setTotalElements(page.getTotalElements());
        response.setTotalPages(page.getTotalPages());
        response.setLastPage(page.isLast());
        return response;
    }

    public OrderResponse orders(Long sellerId, Integer pageNumber, Integer pageSize) {
        User seller = requireSeller(sellerId);
        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 12 : pageSize,
                Sort.by(Sort.Direction.DESC, "orderId"));

        Page<Order> page = orderRepository.findBySeller(seller, pageable);
        List<OrderDTO> rows = page.getContent().stream()
                .map(order -> modelMapper.map(order, OrderDTO.class))
                .toList();

        OrderResponse response = new OrderResponse();
        response.setContent(rows);
        response.setPageNumber(page.getNumber());
        response.setPageSize(page.getSize());
        response.setTotalElements(page.getTotalElements());
        response.setTotalPages(page.getTotalPages());
        response.setLastPage(page.isLast());
        return response;
    }
}
