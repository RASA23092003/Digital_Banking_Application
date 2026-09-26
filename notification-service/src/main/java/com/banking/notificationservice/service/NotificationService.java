package com.banking.notificationservice.service;

import java.util.Map;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Service 
@Slf4j 
public class NotificationService {

    @KafkaListener (topics = "transaction.otp.generated")
    public void consumeOtpGenerated(@Payload Map<String,Object> payload){
        try{
            String accountNumber=(String) payload.get("accountNumber");
            String transactionId=(String) payload.get("transactionId");
            String otp=(String) payload.get("otp");
            //String amount=(String) payload.get("amount");;
            String reason=(String) payload.get("reason");

            sendAlart(accountNumber,"TRANSACTION_VERIFICATION_REQUIRED",String.format("Suspicious activity detected on your account. "+"Reason : %s "+" A transaction of %s is pending verification. "+"Your OTP is %s .valid for 5 mins. "+"if it wasn't you - ignore this message.", reason,transactionId,otp));
        }
        catch(Exception e){
            log.error("Error sending Notification to User : {}",e.getMessage());
        }
    }

    @KafkaListener (topics = "transaction.completed")
    public void consumeTransactionComplted(@Payload  Map<String,Object> payload){
        try{
            String senderAccount=(String) payload.get("senderAccountNumber");
            String receiverAccount=(String) payload.get("receiverAccountNumber");
            String amount=payload.get("amount").toString();

            sendAlart(senderAccount,"DEBIT_ALERT",String.format("%s debited from account %s", amount,senderAccount));
            sendAlart(receiverAccount,"CREDIT_ALART",String.format("%s credited from account %s", amount,receiverAccount));
        }
        catch(Exception e){
            log.error("Error sending transaction complete notification:{}",e.getMessage());

        }
    }

    @KafkaListener (topics = "fraud.detected")
    public void consumeFraudDetected(@Payload  Map<String,Object> payload){
        try{
            String accountNumber=(String) payload.get("accountNumber");
            String reason=(String) payload.get("reason");
            sendAlart(accountNumber,"SUSPICIOUS_ACTIVITY_DETECTED",String.format("Your account %s has been blocked."+"Reason: %s."+"Please contact your bank immediately.", accountNumber,reason));
        }
        catch(Exception e){
            log.error("Error sending fraud detection notification:{}",e.getMessage());
            
        }
    }
    
    @KafkaListener (topics = "transaction.refunded")
    public void consumeTransactionRefunded(@Payload  Map<String,Object> payload){
        try{
            String senderAccount=(String) payload.get("senderAccountNumber");
            String amount=payload.get("amount").toString();
            String reason=(String) payload.get("reason");

            sendAlart(senderAccount,"REFUND_PROCESSED",String.format("Your transaction of %s was cancelled."+"Reason: %s"+"%s has been refunded to account %s.", amount,reason,amount,senderAccount));
        }
        catch(Exception e){
            log.error("Error sending refund notification:{}",e.getMessage());
            
        }
    }

    @KafkaListener (topics = "payment.completed")
    public void consumePaymentComplete(@Payload  Map<String,Object> payload){
        try{
            String accountNumber=(String) payload.get("accountNumber");
            String amount=(String) payload.get("amount");
            sendAlart(accountNumber,"PAYMENT_SUCCESSFUL",String.format("Payment of %s completed. "+"Razorpay Id: %s",amount,payload.get("razorpayPaymentId")));
        }
        catch(Exception e){
            log.error("Error sending payment complete notification:{}",e.getMessage());
            
        }
    }

    @KafkaListener (topics = "payment.failed")
    public void consumePaymentfailed(@Payload  Map<String,Object> payload){
        try{
            String accountNumber=(String) payload.get("accountNumber");
            String amount=(String) payload.get("amount");
            sendAlart(accountNumber,"PAYMENT_FAILED",String.format("Your payment %s could not be processed. Please try again or contact support",amount));
            
        }
        catch(Exception e){
            log.error("Error sending payment failed notification:{}",e.getMessage());
            
        }
    }

    private void sendAlart(String accountNumber, String subject, String message) {
        log.info("-----------------------------------------");
        log.info("Account: {}",accountNumber);
        log.info("Subject: {}",subject);
        log.info("Message: {}",message);
        log.info("-----------------------------------------");

    }
}
