package com.ecommerce.project.payload;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Payment row for the Super Admin payment/reconciliation screen. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminPaymentDTO {
    private Long paymentId;
    private Long orderId;
    private String customerEmail;
    private Double totalAmount;
    private String paymentMethod;
    private String pgStatus;
    private String pgPaymentId;
    private String pgName;
    private String pgResponseMessage;
    private String orderStatus;
    private LocalDate orderDate;
}
