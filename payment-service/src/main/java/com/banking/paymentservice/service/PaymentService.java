package com.banking.paymentservice.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.json.JSONObject;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.banking.paymentservice.dto.CreatePaymentRequest;
import com.banking.paymentservice.dto.PaymentOrderResponse;
import com.banking.paymentservice.entity.Payment;
import com.banking.paymentservice.entity.PaymentStatus;
import com.banking.paymentservice.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
@RequiredArgsConstructor 
public class PaymentService {
    
    final PaymentRepository paymentRepository;
    private final RazorpayClient razorpayClient;
    private static final String PAYMENT_COMPLETED_TOPIC="payment.completed";
    private static final String PAYMENT_FAILED_TOPIC="payment.failed";
    private final KafkaTemplate<String,Object> kafkaTemplate;

    @Value("${razorpay.key-id}")
    private String keyId;
    @Value("${razorpay.key-secret}")
    private String keySecret;
    /*
    Create razorpay payment order

    create order in razorpay
    save payment in DB
    return order details to frontend
    Frontend shoes Razorpay checkout
    user pays
    Razorpay call webhook
    */
    public PaymentOrderResponse createPaymentOrder(CreatePaymentRequest request) throws RazorpayException{
        
        log.info("Create payment order for account :{} amount:{}",request.getAccountNumber(),request.getAmount());
        //currency conversion
        int convertedCurrency=request.getAmount().multiply(BigDecimal.valueOf(100)).intValue();

        JSONObject orderRequest=new JSONObject();
        orderRequest.put("amount",convertedCurrency);
        orderRequest.put("currency","USD");
        orderRequest.put("receipt","rcpt_"+System.currentTimeMillis()+UUID.randomUUID().toString().replace("-", "").substring(0,10));

        Order razorpayOrder=razorpayClient.orders.create(orderRequest);
        log.info("RazorPay order created :{}",razorpayOrder.get("id").toString());
       
        //save payment record
        Payment payment=new Payment();
        payment.setRazorpayOrderId(razorpayOrder.get("id").toString());
        payment.setAccountNumber(request.getAccountNumber());
        payment.setAmount(request.getAmount());
        payment.setCurrency("USD");
        payment.setStatus(PaymentStatus.CREATED);
        payment.setDescription(request.getDescription());

        Payment savedPayment=paymentRepository.save(payment);
        return mapToResponse(savedPayment, keyId);
    
    }
    public static PaymentOrderResponse mapToResponse(Payment payment, String razorpayKeyId) {
        PaymentOrderResponse response = new PaymentOrderResponse();
        response.setPaymentId(payment.getId());
        response.setRazorpayPaymentId(payment.getRazorpayPaymentId());
        response.setRazorpayOrderId(payment.getRazorpayOrderId());
        response.setCurrency(payment.getCurrency());
        response.setAmount(payment.getAmount());
        response.setRazorpayKeyId(razorpayKeyId);
        response.setStatus(payment.getStatus().toString());
        return response;
    }
    public void handleWebHook(Map<String,Object> payload) {
        log.info("Received Razorpay Webhook:{}",payload.get("event"));

        String event=(String) payload.get("event");
        if(event.equals("payment.captured")){
            handlePaymentSuccess(payload);
        }
        else if(event.equals("payment.failed")){
            handlePaymentFailure(payload);
        }
    }

    private void handlePaymentFailure(Map<String,Object> payload) {
        try{
            Map<String,Object> paymentData=extractPaymentData(payload);
            String orderId=(String) paymentData.get("order_id");
            String paymentId=(String) paymentData.get("id");

            Payment payment=paymentRepository.findByRazorpayOrderId(orderId).orElseThrow(()->new RuntimeException("Payment Not found for Order "+orderId));
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Payment failed via RazorPay");
            paymentRepository.save(payment);

            //publish payment.failed event
            Map<String,Object> completedEvent=new HashMap<>();
            completedEvent.put("paymentId",payment.getId());
            completedEvent.put("accountNumber",payment.getAccountNumber());
            completedEvent.put("amount",payment.getAmount());
            completedEvent.put("reason",payment.getFailureReason());

            kafkaTemplate.send(PAYMENT_FAILED_TOPIC,payment.getId(),completedEvent);
            log.info("Payment failed: {}",payment.getId());
        }
        catch(Exception e){
            log.error("Error handling payment failure: {}",e.getMessage());
        }
    }

    private void handlePaymentSuccess(Map<String,Object> payload) {
        try{
            Map<String,Object> paymentData=extractPaymentData(payload);
            String orderId=(String) paymentData.get("order_id");
            String paymentId=(String) paymentData.get("id");

            Payment payment=paymentRepository.findByRazorpayOrderId(orderId).orElseThrow(()->new RuntimeException("Payment Not found for Order "+orderId));
            payment.setStatus(PaymentStatus.COMPLETED);
            payment.setRazorpayOrderId(orderId);
            paymentRepository.save(payment);

            //publish payment.complete event
            Map<String,Object> completedEvent=new HashMap<>();
            completedEvent.put("paymentId",payment.getId());
            completedEvent.put("accountNumber",payment.getAccountNumber());
            completedEvent.put("amount",payment.getAmount());
            completedEvent.put("razorpayPaymentId",paymentId);

            kafkaTemplate.send(PAYMENT_COMPLETED_TOPIC,payment.getId(),completedEvent);
            log.info("Payment completed: {}",payment.getId());
        }
        catch(Exception e){
            log.error("Error handling payment Success: {}",e.getMessage());
        }
    }
    private Map<String, Object> extractPaymentData(Map<String,Object> payload) {
        Map<String,Object> entity=(Map<String,Object>)payload.get("payload");
        Map<String,Object> paymentWrapper=(Map<String,Object>)entity.get("payment");
        return (Map<String,Object>) paymentWrapper.get("entity");
    }

}
