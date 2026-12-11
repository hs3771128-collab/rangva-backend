package com.ecommerce.project.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Platform-wide numbers for the Super Admin dashboard. Every value is
 * calculated from the database at request time — nothing is hardcoded.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsResponse {
    private String productCount;
    private String totalRevenue;
    private String totalOrders;

    private String customerCount;
    private String sellerCount;
    private String adminCount;

    private String pendingOrders;
    private String cancelledOrders;
    private String refundPendingOrders;

    private String lowStockProducts;
    private String outOfStockProducts;

    private String netRevenue;
    private String averageOrderValue;
}
