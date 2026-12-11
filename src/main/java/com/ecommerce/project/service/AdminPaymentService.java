package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Order;
import com.ecommerce.project.model.Payment;
import com.ecommerce.project.payload.AdminPaymentDTO;
import com.ecommerce.project.repository.PaymentRepository;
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
public class AdminPaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private AuditLogService auditLogService;

    public Map<String, Object> list(Integer pageNumber, Integer pageSize) {
        Pageable pageable = PageRequest.of(
                pageNumber == null ? 0 : pageNumber,
                pageSize == null ? 20 : pageSize,
                Sort.by(Sort.Direction.DESC, "paymentId"));

        Page<Payment> page = paymentRepository.findAll(pageable);
        List<AdminPaymentDTO> rows = page.getContent().stream().map(this::toDto).toList();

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
    public AdminPaymentDTO markRefunded(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "paymentId", paymentId));

        String previous = payment.getPgStatus();
        if ("REFUNDED".equalsIgnoreCase(previous)) {
            throw new APIException("Yeh payment pehle hi refunded hai.");
        }

        payment.setPgStatus("REFUNDED");
        payment.setPgResponseMessage("Refund processed by Super Admin");
        paymentRepository.save(payment);

        Order order = payment.getOrder();
        if (order != null) {
            order.setOrderStatus("REFUNDED");
        }

        auditLogService.record("PAYMENT_REFUNDED", "PAYMENT", paymentId,
                "Status [" + previous + "] -> [REFUNDED]");
        return toDto(payment);
    }

    private AdminPaymentDTO toDto(Payment payment) {
        Order order = payment.getOrder();
        return new AdminPaymentDTO(
                payment.getPaymentId(),
                order == null ? null : order.getOrderId(),
                order == null ? null : order.getEmail(),
                order == null ? null : order.getTotalAmount(),
                payment.getPaymentMethod(),
                payment.getPgStatus(),
                payment.getPgPaymentId(),
                payment.getPgName(),
                payment.getPgResponseMessage(),
                order == null ? null : order.getOrderStatus(),
                order == null ? null : order.getOrderDate());
    }
}
