package com.ecommerce.project.service;

import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.User;
import com.ecommerce.project.payload.AnalyticsResponse;
import com.ecommerce.project.payload.SellerAnalyticsResponse;
import com.ecommerce.project.repository.OrderRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.UserRepository;
import com.ecommerce.project.util.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    /** Orders that still need attention from the operations team. */
    private static final List<String> PENDING_STATUSES = List.of(
            "PLACED", "PENDING", "PENDING_PAYMENT", "CONFIRMED", "ACCEPTED", "PROCESSING", "PACKED");

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthUtil authUtil;

    @Override
    public AnalyticsResponse getAnalyticsData() {
        long productCount = productRepository.count();
        long totalOrders = orderRepository.count();
        Double totalRevenue = orderRepository.getTotalRevenue();
        Double netRevenue = orderRepository.getNetRevenue();

        long pendingOrders = orderRepository.countByStatusIn(PENDING_STATUSES);
        long cancelledOrders = orderRepository.countByStatusIn(List.of("CANCELLED", "CANCELED"));
        long refundPending = orderRepository.countByStatusIn(List.of("REFUND_PENDING", "RETURN_REQUESTED"));

        long lowStock = productRepository.countByQuantityLessThanEqual(20);
        long outOfStock = productRepository.countByQuantityLessThanEqual(0);

        double revenue = netRevenue != null ? netRevenue : 0;
        double aov = totalOrders > 0 ? (totalRevenue != null ? totalRevenue : 0) / totalOrders : 0;

        AnalyticsResponse response = new AnalyticsResponse();
        response.setProductCount(String.valueOf(productCount));
        response.setTotalOrders(String.valueOf(totalOrders));
        response.setTotalRevenue(String.valueOf(totalRevenue != null ? totalRevenue : 0));

        response.setCustomerCount(String.valueOf(userRepository.countByRole(AppRole.ROLE_USER)));
        response.setSellerCount(String.valueOf(userRepository.countByRole(AppRole.ROLE_SELLER)));
        response.setAdminCount(String.valueOf(
                userRepository.countByRole(AppRole.ROLE_ADMIN)
                        + userRepository.countByRole(AppRole.ROLE_SUPER_ADMIN)));

        response.setPendingOrders(String.valueOf(pendingOrders));
        response.setCancelledOrders(String.valueOf(cancelledOrders));
        response.setRefundPendingOrders(String.valueOf(refundPending));

        response.setLowStockProducts(String.valueOf(lowStock));
        response.setOutOfStockProducts(String.valueOf(outOfStock));

        response.setNetRevenue(String.valueOf(revenue));
        response.setAverageOrderValue(String.valueOf(aov));

        return response;
    }

    /**
     * Seller dashboard: counts and revenue limited to the logged-in seller's own
     * products, so one seller never sees another seller's numbers.
     */
    @Override
    public SellerAnalyticsResponse getSellerAnalyticsData() {
        User seller = authUtil.loggedInUser();
        return sellerAnalytics(seller);
    }

    /** Reused by the Super Admin "view as seller" endpoints. */
    public SellerAnalyticsResponse sellerAnalytics(User seller) {
        long productCount = productRepository.findByUser(seller, PageRequest.of(0, 1))
                .getTotalElements();
        long totalOrders = orderRepository.countBySeller(seller);
        Double revenue = orderRepository.getRevenueBySeller(seller);

        return new SellerAnalyticsResponse(
                String.valueOf(productCount),
                String.valueOf(revenue != null ? revenue : 0),
                String.valueOf(totalOrders));
    }
}
