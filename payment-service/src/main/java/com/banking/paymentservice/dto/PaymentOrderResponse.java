package com.banking.paymentservice.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data 
@AllArgsConstructor 
@NoArgsConstructor 
public class PaymentOrderResponse {
    private String paymentId;
    private String razorpayPaymentId;
    private String razorpayOrderId;

    private String currency;
    private BigDecimal amount;

    private String status;
    private String razorpayKeyId;
}
